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
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import br.ufpr.hrms.modulo.folha_pagamento.repository.AssociacaoCalculoContratualRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.EntradaContratualRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.VariavelRepository;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ContextoAssistenteServiceTest {
    static final long CONTRATO = 987654L;
    final ContratoTrabalhoRepository contratos = mock(ContratoTrabalhoRepository.class);
    final VariavelRepository variaveis = mock(VariavelRepository.class);
    final EntradaContratualRepository entradas = mock(EntradaContratualRepository.class);
    final AssociacaoCalculoContratualRepository associacoes = mock(AssociacaoCalculoContratualRepository.class);
    final ContextoAssistenteService service = new ContextoAssistenteService(contratos, variaveis, entradas, associacoes);

    final Variavel remuneracao = variavel(10L, "REMUNERACAO", TipoVariavel.CONTRATUAL, TipoRubrica.PROVENTO);
    final Variavel adicional = variavel(11L, "ADICIONAL", TipoVariavel.CONTRATUAL, TipoRubrica.PROVENTO);
    final Variavel auxilio = variavel(12L, "AUXILIO", TipoVariavel.CONTRATUAL, TipoRubrica.PROVENTO);
    final Calculo bonus = calculo(13L, "BONUS", TipoVariavel.CALCULO_CONTRATUAL, "#REMUNERACAO * 0.1");
    final Calculo comissao = calculo(14L, "COMISSAO", TipoVariavel.CALCULO_CONTRATUAL, "#REMUNERACAO * 0.2");
    final Calculo inss = calculo(15L, "INSS", TipoVariavel.CALCULO, "#REMUNERACAO * 0.08");
    final Variavel horas = variavel(16L, "HORAS", TipoVariavel.ENTRADA, null);

    @Test void semContratoDevolveAConfiguracaoAtivaSemValores() {
        when(variaveis.findAtivasPorFluxo(FluxoCalculo.FOLHA_PAGAMENTO)).thenReturn(List.of(remuneracao, inss, horas));
        var catalogo = service.resolver(new Contexto(null, null));
        assertThat(catalogo.contratoSelecionado()).isFalse();
        assertThat(catalogo.variaveis()).extracting(VariavelCatalogo::nome).containsExactly("REMUNERACAO", "INSS", "HORAS");
        assertThat(catalogo.variaveis().get(1)).isEqualTo(
                new VariavelCatalogo("INSS", "CALCULO", "DESCONTO", "#REMUNERACAO * 0.08", null, null));
        assertThat(catalogo.variaveis().get(2).tipoRubrica()).isNull();
        verifyNoInteractions(contratos, entradas, associacoes);
    }
    @Test void comContratoSegueAsRegrasDoMotorSemExporOContrato() {
        contratoAtivo();
        when(variaveis.findAtivasPorFluxo(FluxoCalculo.FOLHA_PAGAMENTO))
                .thenReturn(List.of(remuneracao, adicional, auxilio, bonus, comissao, inss, horas));
        var entrada = new EntradaContratual(); entrada.setVariavel(adicional); entrada.setValor(new BigDecimal("250.00"));
        when(entradas.findAllByContratoIdAndHoraExclusaoIsNull(CONTRATO)).thenReturn(List.of(entrada));
        var associacao = new AssociacaoCalculoContratual(); associacao.setCalculo(bonus);
        when(associacoes.findAllByContratoIdAndHoraExclusaoIsNull(CONTRATO)).thenReturn(List.of(associacao));

        var catalogo = service.resolver(new Contexto(CONTRATO, null));

        assertThat(catalogo.contratoSelecionado()).isTrue();
        var porNome = new HashMap<String, VariavelCatalogo>();
        catalogo.variaveis().forEach(v -> porNome.put(v.nome(), v));
        assertThat(porNome.get("REMUNERACAO").valorContrato()).isEqualByComparingTo("3000.00");
        assertThat(porNome.get("ADICIONAL").valorContrato()).isEqualByComparingTo("250.00");
        assertThat(porNome.get("ADICIONAL").aplicavelAoContrato()).isTrue();
        assertThat(porNome.get("AUXILIO").aplicavelAoContrato()).isFalse();
        assertThat(porNome.get("BONUS").aplicavelAoContrato()).isTrue();
        assertThat(porNome.get("COMISSAO").aplicavelAoContrato()).isFalse();
        assertThat(porNome.get("INSS").aplicavelAoContrato()).isTrue();
        assertThat(porNome.get("INSS").valorContrato()).isNull();
        assertThat(AssistenteJson.MAPPER.writeValueAsString(catalogo))
                .doesNotContain(String.valueOf(CONTRATO), "Pessoa fictícia", "matricula", "cpf");
    }
    @Test void negaContratoInexistenteOuInativo() {
        when(contratos.findById(CONTRATO)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.resolver(new Contexto(CONTRATO, null))).hasMessageContaining("404");
        var contrato = new ContratoTrabalho(); contrato.setStatus(StatusContrato.CANCELADO);
        when(contratos.findById(CONTRATO)).thenReturn(Optional.of(contrato));
        assertThatThrownBy(() -> service.resolver(new Contexto(CONTRATO, null))).hasMessageContaining("404");
        verifyNoInteractions(variaveis, entradas, associacoes);
    }
    @Test void variavelAlvoPrecisaSerUmCalculoAtivo() {
        when(variaveis.findAtivasPorFluxo(FluxoCalculo.FOLHA_PAGAMENTO)).thenReturn(List.of(remuneracao, inss, horas));
        assertThat(service.resolver(new Contexto(null, "INSS")).variavelAlvo()).isEqualTo("INSS");
        for (var alvo : List.of("HORAS", "REMUNERACAO", "INEXISTENTE"))
            assertThatThrownBy(() -> service.resolver(new Contexto(null, alvo))).as(alvo).hasMessageContaining("400");
    }
    @Test void recusaCatalogoMaiorQueOLimite() {
        var muitas = IntStream.rangeClosed(1, ContextoAssistenteService.LIMITE_VARIAVEIS + 1)
                .mapToObj(i -> variavel((long) i, "V" + i, TipoVariavel.ENTRADA, null)).toList();
        when(variaveis.findAtivasPorFluxo(FluxoCalculo.FOLHA_PAGAMENTO)).thenReturn(muitas);
        assertThatThrownBy(() -> service.resolver(new Contexto(null, null))).hasMessageContaining("400");
    }

    private void contratoAtivo() {
        var pessoa = mock(Colaborador.class); when(pessoa.getStatus()).thenReturn(StatusColaborador.ATIVO);
        var contrato = new ContratoTrabalho(); contrato.setId(CONTRATO); contrato.setStatus(StatusContrato.ATIVO);
        contrato.setColaborador(pessoa); contrato.setRemuneracaoAtual(new BigDecimal("3000.00"));
        when(contratos.findById(CONTRATO)).thenReturn(Optional.of(contrato));
    }
    private static Variavel variavel(Long id, String nome, TipoVariavel tipo, TipoRubrica tipoRubrica) {
        var v = new Variavel();
        v.setId(id); v.setNome(nome); v.setTipo(tipo); v.setTipoRubrica(tipoRubrica);
        return v;
    }
    private static Calculo calculo(Long id, String nome, TipoVariavel tipo, String expressao) {
        var c = new Calculo();
        c.setId(id); c.setNome(nome); c.setTipo(tipo); c.setTipoRubrica(TipoRubrica.DESCONTO); c.setExpressao(expressao);
        return c;
    }
}
