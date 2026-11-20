package br.ufpr.hrms.modulo.assistente;

import static br.ufpr.hrms.modulo.assistente.AssistenteDtos.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

class AssistenteServiceTest {
    @Test void falhaDeConsultaOficialGeraProblemDetailSeguroSemChamarProvedor() {
        var gateway = mock(CloudflareAssistenteGateway.class);
        var contextos = mock(ContextoAssistenteService.class);
        when(contextos.resolver(any())).thenThrow(new org.springframework.dao.DataAccessResourceFailureException("detalhe-interno-ficticio"));
        var service = new AssistenteService(CloudflareAssistenteGatewayTest.properties(), contextos, gateway, new LimiteAssistente());
        var pedido = new Mensagem("Pergunta fictícia", List.of(), contexto(null));
        assertThatThrownBy(() -> service.responder("ficticio", pedido)).hasMessageContaining("503")
                .hasMessageNotContaining("detalhe-interno-ficticio");
        verifyNoInteractions(gateway);
    }
    static Contexto contexto(String alvo) {
        return new Contexto(Origem.DEMONSTRACAO, null, alvo, List.of(
                new Variavel("salario_base", TipoVariavel.CONTRATUAL, "", null),
                new Variavel("fator", TipoVariavel.ENTRADA, "", null),
                new Variavel("adicional", TipoVariavel.CALCULO, "salario_base * fator", null)), List.of());
    }
    static String resposta(String expressao) {
        return AssistenteJson.MAPPER.writeValueAsString(Map.of("tipo", "EXPRESSAO", "mensagem", "Sugestão para revisão.",
                "expressao", expressao, "variaveis", List.of("salario_base", "fator"), "avisos", List.of(), "pendencias", List.of()));
    }
    static JsonNode envelope(String content, String finish) {
        return AssistenteJson.MAPPER.valueToTree(Map.of("choices", List.of(Map.of("finish_reason", finish,
                "message", Map.of("content", content)))));
    }
    @Test void devolveDtoValidadoComSpelDerivado() {
        var ctx = contexto("adicional");
        var r = AssistenteService.validarResposta(envelope(resposta("salario_base * fator"), "stop"), ctx, AssistenteService.grafo(ctx));
        assertThat(r.spel()).isEqualTo("(#salario_base * #fator)");
        assertThat(r.avisos()).hasSize(2);
    }
    @Test void rejeitaTruncamentoRecusaJsonInvalidoEPropriedadesExtras() {
        var ctx = contexto(null);
        for (var node : List.of(envelope(resposta("salario_base * fator"), "length"), envelope("não é JSON", "stop"),
                envelope(resposta("salario_base * fator").replace("\"EXPRESSAO\"", "42"), "stop"),
                envelope(resposta("salario_base * fator").replace("\"tipo\":", "\"extra\":true,\"tipo\":"), "stop"),
                envelope("{\"tipo\":\"RECUSA\"}", "stop"))) {
            assertThatThrownBy(() -> AssistenteService.validarResposta(node, ctx, AssistenteService.grafo(ctx)))
                    .isInstanceOf(ResponseStatusException.class).hasMessageContaining("502");
        }
    }
    @Test void recusaNativaGeraDtoSeguroSemPropagarTextoInterno() {
        var ctx = contexto(null);
        var envelope = AssistenteJson.MAPPER.readTree("{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"refusal\":\"texto-interno\",\"content\":null}}]}");
        var r = AssistenteService.validarResposta(envelope, ctx, AssistenteService.grafo(ctx));
        assertThat(r.tipo()).isEqualTo(TipoResposta.RECUSA);
        assertThat(r.expressao()).isNull();
        assertThat(r.mensagem()).doesNotContain("texto-interno");
    }
    @Test void rejeitaSpelReferenciasFalsasEDependenciasIncoerentes() {
        var ctx = contexto(null);
        for (var expr : List.of("#salario_base * #fator", "T(java.lang.Runtime)", "salario_base + inexistente", "salario_base"))
            assertThatThrownBy(() -> AssistenteService.validarResposta(envelope(resposta(expr), "stop"), ctx, AssistenteService.grafo(ctx)))
                    .isInstanceOf(ResponseStatusException.class);
    }
    @Test void rejeitaCicloIntroduzidoPelaSugestao() {
        var ctx = contexto("fator");
        assertThatThrownBy(() -> AssistenteService.validarResposta(envelope(resposta("salario_base * fator"), "stop"), ctx, AssistenteService.grafo(ctx)))
                .isInstanceOf(ResponseStatusException.class);
    }
    @Test void aceitaPendenciaSemExpressao() {
        var ctx = contexto(null);
        var r = AssistenteService.validarResposta(envelope("""
            {"tipo":"PENDENCIA","mensagem":"Falta informar a CCT.","expressao":null,"variaveis":[],"avisos":[],"pendencias":["CCT aplicável"]}
            """, "stop"), ctx, AssistenteService.grafo(ctx));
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
    @Test void liberaLimiteAposFalhaSemRetryLocal() {
        var gateway = mock(CloudflareAssistenteGateway.class);
        var contextos = mock(ContextoAssistenteService.class);
        var ctx = contexto(null);
        when(contextos.resolver(ctx)).thenReturn(ctx);
        when(gateway.consultar(any(), any())).thenThrow(CloudflareAssistenteGateway.invalida());
        var service = new AssistenteService(new AssistenteProperties(true, "0".repeat(32), "gateway", "token-ficticio", "dynamic/teste", null, 1500), contextos, gateway, new LimiteAssistente());
        var pedido = new Mensagem("Explique as variáveis", List.of(), ctx);
        for (int i = 0; i < 2; i++) assertThatThrownBy(() -> service.responder("ficticio", pedido)).hasMessageContaining("502");
        verify(gateway, times(2)).consultar(pedido, ctx);
    }
}
