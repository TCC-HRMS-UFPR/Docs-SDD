package br.ufpr.hrms.modulo.assistente;

import static br.ufpr.hrms.modulo.assistente.AssistenteDtos.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import br.ufpr.hrms.modulo.colaboradores.model.*;
import br.ufpr.hrms.modulo.colaboradores.repository.ContratoTrabalhoRepository;
import br.ufpr.hrms.modulo.folha_de_pagamento.repository.*;
import java.util.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ContextoAssistenteServiceTest {
    final ContratoTrabalhoRepository contratos = mock(ContratoTrabalhoRepository.class);
    final RubricaRepository rubricas = mock(RubricaRepository.class);
    final ContratoRubricaRepository vinculos = mock(ContratoRubricaRepository.class);
    final ContextoAssistenteService service = new ContextoAssistenteService(contratos, rubricas, vinculos);

    @Test void consultaContratoAtivoEIgnoraValoresContratuaisDoNavegador() {
        var pessoa = mock(Colaborador.class); when(pessoa.getStatus()).thenReturn(StatusColaborador.ATIVO);
        var contrato = new ContratoTrabalho(); contrato.setId(7L); contrato.setStatus(StatusContrato.ATIVO);
        contrato.setColaborador(pessoa); contrato.setRemuneracaoAtual(new BigDecimal("3000.00"));
        when(contratos.findById(7L)).thenReturn(Optional.of(contrato));
        when(vinculos.findAllByContratoId(7L)).thenReturn(List.of());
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
    @Test void negaContratoInexistenteOuInativo() {
        when(contratos.findById(7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.resolver(new Contexto(Origem.SERVIDOR, 7L, null, List.of(), List.of()))).hasMessageContaining("404");
        var contrato = new ContratoTrabalho(); contrato.setStatus(StatusContrato.CANCELADO);
        when(contratos.findById(7L)).thenReturn(Optional.of(contrato));
        assertThatThrownBy(() -> service.resolver(new Contexto(Origem.SERVIDOR, 7L, null, List.of(), List.of()))).hasMessageContaining("404");
        verifyNoInteractions(vinculos);
    }
    @Test void demonstracaoNaoConsultaBancoERejeitaContratoRealDisfarcado() {
        var ctx = AssistenteServiceTest.contexto(null);
        assertThat(service.resolver(ctx)).isSameAs(ctx);
        assertThatThrownBy(() -> service.resolver(new Contexto(Origem.DEMONSTRACAO, 7L, null, ctx.variaveis(), List.of())))
                .hasMessageContaining("400");
        verifyNoInteractions(contratos, rubricas, vinculos);
    }
}
