package br.ufpr.hrms.modulo.assistente;

import static br.ufpr.hrms.modulo.assistente.AssistenteDtos.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import br.ufpr.hrms.modulo.colaboradores.model.*;
import br.ufpr.hrms.modulo.colaboradores.repository.ContratoTrabalhoRepository;
import br.ufpr.hrms.modulo.folha_pagamento.model.AssociacaoCalculoContratual;
import br.ufpr.hrms.modulo.folha_pagamento.model.Calculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaContratual;
import br.ufpr.hrms.modulo.folha_pagamento.model.FluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoRubrica;
import br.ufpr.hrms.modulo.folha_pagamento.repository.AssociacaoCalculoContratualRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.EntradaContratualRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.VariavelRepository;
import java.util.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ContextoAssistenteServiceTest {
    final ContratoTrabalhoRepository contratos = mock(ContratoTrabalhoRepository.class);
    final VariavelRepository variaveis = mock(VariavelRepository.class);
    final EntradaContratualRepository entradas = mock(EntradaContratualRepository.class);
    final AssociacaoCalculoContratualRepository associacoes = mock(AssociacaoCalculoContratualRepository.class);
    final ContextoAssistenteService service = new ContextoAssistenteService(contratos, variaveis, entradas, associacoes);

    @Test void consultaContratoAtivoEIgnoraValoresContratuaisDoNavegador() {
        contratoAtivo();
        var ctx = new Contexto(Origem.SERVIDOR, 7L, null, List.of(
                new Variavel("salario_base", TipoVariavel.CONTRATUAL, "", BigDecimal.ONE),
                new Variavel("fator", TipoVariavel.ENTRADA, "", BigDecimal.TEN)), List.of());
        var resolvido = service.resolver(ctx);
        assertThat(resolvido.variaveis().stream().filter(v -> v.id().equals("salario_base")).findFirst().orElseThrow().valor())
                .isEqualByComparingTo("3000.00");
        assertThat(resolvido.variaveis().stream().filter(v -> v.id().equals("fator")).findFirst().orElseThrow().valor()).isNull();
        assertThat(AssistenteJson.MAPPER.writeValueAsString(resolvido)).doesNotContain("Pessoa fictícia", "matricula", "cpf", "7");
        assertThat(resolvido.contratoId()).isNull();
    }
    @Test void catalogoDoContratoSegueAsRegrasDoMotor() {
        contratoAtivo();
        var contratual = variavel(11L, "ADICIONAL", br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel.CONTRATUAL, TipoRubrica.PROVENTO);
        var contratualSemEntrada = variavel(12L, "AUXILIO", br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel.CONTRATUAL, TipoRubrica.PROVENTO);
        var associado = calculo(13L, "BONUS", br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel.CALCULO_CONTRATUAL, "#REMUNERACAO * 0.1");
        var naoAssociado = calculo(14L, "COMISSAO", br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel.CALCULO_CONTRATUAL, "#REMUNERACAO * 0.2");
        var geral = calculo(15L, "INSS", br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel.CALCULO, "#REMUNERACAO * 0.08");
        var naoRubrica = variavel(16L, "HORAS", br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel.ENTRADA, null);
        when(variaveis.findAtivasPorFluxo(FluxoCalculo.FOLHA_PAGAMENTO))
                .thenReturn(List.of(contratual, contratualSemEntrada, associado, naoAssociado, geral, naoRubrica));
        var entrada = new EntradaContratual(); entrada.setVariavel(contratual); entrada.setValor(new BigDecimal("250.00"));
        when(entradas.findAllByContratoIdAndHoraExclusaoIsNull(7L)).thenReturn(List.of(entrada));
        var associacao = new AssociacaoCalculoContratual(); associacao.setCalculo(associado);
        when(associacoes.findAllByContratoIdAndHoraExclusaoIsNull(7L)).thenReturn(List.of(associacao));

        var catalogo = service.resolver(new Contexto(Origem.SERVIDOR, 7L, null, List.of(), List.of())).rubricas();

        assertThat(catalogo).extracting(RubricaContexto::id).containsExactly("rubrica_11", "rubrica_13", "rubrica_15");
        assertThat(catalogo.get(0).valorAplicado()).isEqualByComparingTo("250.00");
        assertThat(catalogo.get(0).tipo()).isEqualTo("PROVENTO");
        assertThat(catalogo.get(0).tipoValor()).isEqualTo("CONTRATUAL");
        assertThat(catalogo.get(2).expressao()).isEqualTo("#REMUNERACAO * 0.08");
        assertThat(catalogo.get(2).valorAplicado()).isNull();
    }
    @Test void semContratoListaTodasAsRubricasAtivasSemValor() {
        when(variaveis.findAtivasPorFluxo(FluxoCalculo.FOLHA_PAGAMENTO)).thenReturn(List.of(
                variavel(11L, "ADICIONAL", br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel.CONTRATUAL, TipoRubrica.PROVENTO),
                calculo(13L, "BONUS", br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel.CALCULO_CONTRATUAL, "#REMUNERACAO")));
        var catalogo = service.resolver(new Contexto(Origem.SERVIDOR, null, null, List.of(), List.of())).rubricas();
        assertThat(catalogo).extracting(RubricaContexto::id).containsExactly("rubrica_11", "rubrica_13");
        assertThat(catalogo).allSatisfy(r -> assertThat(r.valorAplicado()).isNull());
        verifyNoInteractions(contratos, entradas, associacoes);
    }
    @Test void negaContratoInexistenteOuInativo() {
        when(contratos.findById(7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.resolver(new Contexto(Origem.SERVIDOR, 7L, null, List.of(), List.of()))).hasMessageContaining("404");
        var contrato = new ContratoTrabalho(); contrato.setStatus(StatusContrato.CANCELADO);
        when(contratos.findById(7L)).thenReturn(Optional.of(contrato));
        assertThatThrownBy(() -> service.resolver(new Contexto(Origem.SERVIDOR, 7L, null, List.of(), List.of()))).hasMessageContaining("404");
        verifyNoInteractions(variaveis, entradas, associacoes);
    }
    @Test void demonstracaoNaoConsultaBancoERejeitaContratoRealDisfarcado() {
        var ctx = AssistenteServiceTest.contexto(null);
        assertThat(service.resolver(ctx)).isSameAs(ctx);
        assertThatThrownBy(() -> service.resolver(new Contexto(Origem.DEMONSTRACAO, 7L, null, ctx.variaveis(), List.of())))
                .hasMessageContaining("400");
        verifyNoInteractions(contratos, variaveis, entradas, associacoes);
    }

    private void contratoAtivo() {
        var pessoa = mock(Colaborador.class); when(pessoa.getStatus()).thenReturn(StatusColaborador.ATIVO);
        var contrato = new ContratoTrabalho(); contrato.setId(7L); contrato.setStatus(StatusContrato.ATIVO);
        contrato.setColaborador(pessoa); contrato.setRemuneracaoAtual(new BigDecimal("3000.00"));
        when(contratos.findById(7L)).thenReturn(Optional.of(contrato));
    }
    private static br.ufpr.hrms.modulo.folha_pagamento.model.Variavel variavel(Long id, String nome,
            br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel tipo, TipoRubrica tipoRubrica) {
        var v = new br.ufpr.hrms.modulo.folha_pagamento.model.Variavel();
        v.setId(id); v.setNome(nome); v.setTipo(tipo); v.setTipoRubrica(tipoRubrica);
        return v;
    }
    private static Calculo calculo(Long id, String nome, br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel tipo, String expressao) {
        var c = new Calculo();
        c.setId(id); c.setNome(nome); c.setTipo(tipo); c.setTipoRubrica(TipoRubrica.DESCONTO); c.setExpressao(expressao);
        return c;
    }
}
