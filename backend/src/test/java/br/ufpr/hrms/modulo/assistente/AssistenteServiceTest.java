package br.ufpr.hrms.modulo.assistente;

import static br.ufpr.hrms.modulo.assistente.AssistenteDtos.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

class AssistenteServiceTest {
    static Catalogo catalogo(String alvo) {
        return new Catalogo(alvo, false, List.of(
                new VariavelCatalogo("SALARIO_BASE", "CONTRATUAL", null, null, null, null),
                new VariavelCatalogo("FATOR", "ENTRADA", null, null, null, null),
                new VariavelCatalogo("ADICIONAL", "CALCULO", "PROVENTO", "#SALARIO_BASE * #FATOR", null, null),
                new VariavelCatalogo("BASE_INSS", "CALCULO", null, "#SALARIO_BASE + #ADICIONAL", null, null)));
    }
    static String resposta(String expressao, String... variaveis) {
        return AssistenteJson.MAPPER.writeValueAsString(Map.of("tipo", "EXPRESSAO", "mensagem", "Sugestão para revisão.",
                "expressao", expressao, "variaveis", List.of(variaveis), "avisos", List.of(), "pendencias", List.of()));
    }
    static JsonNode envelope(String content, String finish) {
        return AssistenteJson.MAPPER.valueToTree(Map.of("choices", List.of(Map.of("finish_reason", finish,
                "message", Map.of("content", content)))));
    }
    static Mensagem pedido(String texto, String alvo) {
        return new Mensagem(texto, List.of(), new Contexto(null, alvo));
    }

    @Test void falhaAoLerOCatalogoGera503SemDetalheInternoESemChamarOProvedor() {
        var gateway = mock(CloudflareAssistenteGateway.class);
        var contextos = mock(ContextoAssistenteService.class);
        when(contextos.resolver(any())).thenThrow(new org.springframework.dao.DataAccessResourceFailureException("detalhe-interno-ficticio"));
        var service = new AssistenteService(CloudflareAssistenteGatewayTest.properties(), contextos, gateway, new LimiteAssistente());
        assertThatThrownBy(() -> service.responder("ficticio", pedido("Pergunta fictícia", null))).hasMessageContaining("503")
                .hasMessageNotContaining("detalhe-interno-ficticio");
        verifyNoInteractions(gateway);
    }
    @Test void expressaoAceitaPeloMotorVoltaComAsReferenciasDoGrafo() {
        var r = AssistenteService.validarResposta(envelope(resposta("  #SALARIO_BASE * #FATOR * 2 ", "SALARIO_BASE", "FATOR"), "stop"),
                catalogo("ADICIONAL"));
        assertThat(r.tipo()).isEqualTo(TipoResposta.EXPRESSAO);
        assertThat(r.expressao()).isEqualTo("#SALARIO_BASE * #FATOR * 2");
        assertThat(r.variaveis()).containsExactly("SALARIO_BASE", "FATOR");
        assertThat(r.avisos()).containsExactly(AssistenteService.AVISO_VALIDACAO);
    }
    @Test void listaDeVariaveisDeclaradaPeloModeloNaoPrevalece() {
        var r = AssistenteService.validarResposta(envelope(resposta("#FATOR * 3", "SALARIO_BASE", "INVENTADA"), "stop"), catalogo(null));
        assertThat(r.variaveis()).containsExactly("FATOR");
    }
    @Test void semVariavelAlvoValidaComoUmCalculoNovo() {
        var r = AssistenteService.validarResposta(envelope(resposta("#BASE_INSS * 0.075 > 100 ? 100 : #BASE_INSS * 0.075"), "stop"),
                catalogo(null));
        assertThat(r.tipo()).isEqualTo(TipoResposta.EXPRESSAO);
        assertThat(r.variaveis()).containsExactly("BASE_INSS");
    }
    @Test void expressaoRecusadaPeloMotorViraPendenciaSemExpressao() {
        var casos = Map.of(
                "#INEXISTENTE + 1", "não existe no motor",
                "#ADICIONAL + 1", "dependência circular",
                "#BASE_INSS * 2", "dependência circular",
                "T(java.lang.Runtime).getRuntime()", "sintaxe permitida",
                "'texto'", "sintaxe permitida",
                "#SALARIO_BASE > 1", "sintaxe permitida");
        casos.forEach((expressao, motivo) -> {
            var r = AssistenteService.validarResposta(envelope(resposta(expressao), "stop"), catalogo("ADICIONAL"));
            assertThat(r.tipo()).as(expressao).isEqualTo(TipoResposta.PENDENCIA);
            assertThat(r.expressao()).as(expressao).isNull();
            assertThat(r.variaveis()).as(expressao).isEmpty();
            assertThat(r.pendencias()).as(expressao).singleElement().asString().contains(motivo);
        });
    }
    @Test void rejeitaTruncamentoJsonInvalidoPropriedadesExtrasECamposIncoerentes() {
        var ctx = catalogo(null);
        for (var node : List.of(envelope(resposta("#FATOR"), "length"), envelope("não é JSON", "stop"),
                envelope(resposta("#FATOR").replace("\"EXPRESSAO\"", "42"), "stop"),
                envelope(resposta("#FATOR").replace("\"tipo\":", "\"extra\":true,\"tipo\":"), "stop"),
                envelope("{\"tipo\":\"RECUSA\"}", "stop"),
                envelope("""
                    {"tipo":"EXPRESSAO","mensagem":"Sem fórmula.","expressao":null,"variaveis":[],"avisos":[],"pendencias":[]}
                    """, "stop"),
                envelope("""
                    {"tipo":"EXPLICACAO","mensagem":"Texto.","expressao":"#FATOR","variaveis":[],"avisos":[],"pendencias":[]}
                    """, "stop"))) {
            assertThatThrownBy(() -> AssistenteService.validarResposta(node, ctx))
                    .isInstanceOf(ResponseStatusException.class).hasMessageContaining("502");
        }
    }
    @Test void recusaNativaGeraRespostaSeguraSemPropagarTextoInterno() {
        var envelope = AssistenteJson.MAPPER.readTree("{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"refusal\":\"texto-interno\",\"content\":null}}]}");
        var r = AssistenteService.validarResposta(envelope, catalogo(null));
        assertThat(r.tipo()).isEqualTo(TipoResposta.RECUSA);
        assertThat(r.expressao()).isNull();
        assertThat(r.mensagem()).doesNotContain("texto-interno");
    }
    @Test void aceitaPendenciaSemExpressao() {
        var r = AssistenteService.validarResposta(envelope("""
            {"tipo":"PENDENCIA","mensagem":"Falta informar a CCT.","expressao":null,"variaveis":[],"avisos":[],"pendencias":["CCT aplicável"]}
            """, "stop"), catalogo(null));
        assertThat(r.expressao()).isNull();
        assertThat(r.pendencias()).containsExactly("CCT aplicável");
    }
    @Test void privacidadeBloqueiaIdentificadoresComunsSemEcoarDados() {
        for (var texto : List.of("000.000.000-00", "teste@example.test", "(00) 90000-0000"))
            assertThatThrownBy(() -> AssistenteService.validarPrivacidade(texto)).isInstanceOf(ResponseStatusException.class)
                    .hasMessageNotContaining(texto);
    }
    @Test void desabilitadoNaoConsultaProvedor() {
        var gateway = mock(CloudflareAssistenteGateway.class);
        var service = new AssistenteService(new AssistenteProperties(false, null, null, null, null, null, 0),
                mock(ContextoAssistenteService.class), gateway, new LimiteAssistente());
        assertThatThrownBy(() -> service.responder("ficticio", null)).isInstanceOf(ResponseStatusException.class).hasMessageContaining("503");
        verifyNoInteractions(gateway);
    }
    @Test void liberaOLimiteDepoisDeUmaFalhaENaoRepeteAChamada() {
        var gateway = mock(CloudflareAssistenteGateway.class);
        var contextos = mock(ContextoAssistenteService.class);
        var ctx = catalogo(null);
        var pedido = pedido("Explique as variáveis", null);
        when(contextos.resolver(pedido.contexto())).thenReturn(ctx);
        when(gateway.consultar(any(), any())).thenThrow(CloudflareAssistenteGateway.invalida());
        var service = new AssistenteService(CloudflareAssistenteGatewayTest.properties(), contextos, gateway, new LimiteAssistente());
        for (int i = 0; i < 2; i++) assertThatThrownBy(() -> service.responder("ficticio", pedido)).hasMessageContaining("502");
        verify(gateway, times(2)).consultar(pedido, ctx);
    }
}
