package br.ufpr.hrms.modulo.folha_pagamento.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufpr.hrms.modulo.folha_pagamento.DTO.VariavelRequest;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.VariavelResponse;
import br.ufpr.hrms.modulo.folha_pagamento.exception.ConflitoFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.exception.RegraFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.model.FluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoRubrica;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import br.ufpr.hrms.modulo.folha_pagamento.motor.AutoReferenciaException;
import br.ufpr.hrms.modulo.folha_pagamento.motor.CicloCalculoException;
import br.ufpr.hrms.modulo.folha_pagamento.motor.ExpressaoInvalidaException;
import br.ufpr.hrms.modulo.folha_pagamento.motor.ReferenciaDesconhecidaException;
import br.ufpr.hrms.modulo.folha_pagamento.repository.FluxoCalculoRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class MotorServiceTest {

    private static final String FLUXO = "FOLHA_PAGAMENTO";

    @Autowired
    private MotorService service;

    @Autowired
    private FluxoCalculoRepository fluxoCalculoRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void setUp() {
        FluxoCalculo fluxo = new FluxoCalculo();
        fluxo.setNome(FLUXO);
        fluxoCalculoRepository.saveAndFlush(fluxo);
    }

    @Test
    void createsInputsAndCalculationsAndListsThemByName() {
        service.criar(FLUXO, entrada("HORAS_EXTRAS", true));
        service.criar(FLUXO, naoCalculada("SALARIO_BASE", TipoVariavel.CONTRATUAL));
        VariavelResponse bruto = service.criar(FLUXO,
                calculo("BRUTO", "#SALARIO_BASE + #HORAS_EXTRAS * 10", TipoRubrica.PROVENTO));

        assertThat(bruto.expressao()).isEqualTo("#SALARIO_BASE + #HORAS_EXTRAS * 10");
        assertThat(service.listar(FLUXO)).extracting(VariavelResponse::nome)
                .containsExactly("BRUTO", "HORAS_EXTRAS", "SALARIO_BASE");
        assertThat(service.buscar(FLUXO, bruto.id()).tipoRubrica()).isEqualTo(TipoRubrica.PROVENTO);
    }

    @Test
    void rejectsInvalidFieldCombinations() {
        assertThatThrownBy(() -> service.criar(FLUXO, entrada("horasExtras", false)))
                .isInstanceOf(RegraFolhaPagamentoException.class);
        assertThatThrownBy(() -> service.criar(FLUXO,
                new VariavelRequest("BRUTO", TipoVariavel.CALCULO, null, false, " ")))
                .isInstanceOf(RegraFolhaPagamentoException.class);
        assertThatThrownBy(() -> service.criar(FLUXO,
                new VariavelRequest("FALTAS", TipoVariavel.ENTRADA, null, false, "1 + 1")))
                .isInstanceOf(RegraFolhaPagamentoException.class);
        assertThatThrownBy(() -> service.criar(FLUXO,
                new VariavelRequest("SALARIO_BASE", TipoVariavel.CONTRATUAL, null, true, null)))
                .isInstanceOf(RegraFolhaPagamentoException.class);
    }

    @Test
    void rejectsDuplicateNamesInTheFlow() {
        service.criar(FLUXO, entrada("FALTAS", false));

        assertThatThrownBy(() -> service.criar(FLUXO, entrada("FALTAS", true)))
                .isInstanceOf(ConflitoFolhaPagamentoException.class);
    }

    @Test
    void rejectsUnknownReferencesSelfReferencesAndCycles() {
        assertThatThrownBy(() -> service.criar(FLUXO, calculo("BRUTO", "#NAO_EXISTE + 1", null)))
                .isInstanceOf(ReferenciaDesconhecidaException.class);
        assertThatThrownBy(() -> service.criar(FLUXO, calculo("BRUTO", "#BRUTO + 1", null)))
                .isInstanceOf(AutoReferenciaException.class);

        service.criar(FLUXO, entrada("HORAS", false));
        VariavelResponse a = service.criar(FLUXO, calculo("A", "#HORAS * 2", null));
        service.criar(FLUXO, calculo("B", "#A + 1", null));
        assertThatThrownBy(() -> service.atualizar(FLUXO, a.id(), calculo("A", "#B * 2", null)))
                .isInstanceOf(CicloCalculoException.class);
    }

    @Test
    void trialEvaluationRejectsNonNumericResultsButToleratesDivisionByZero() {
        service.criar(FLUXO, entrada("DIAS", false));

        assertThatThrownBy(() -> service.criar(FLUXO, calculo("FLAG", "#DIAS > 1", null)))
                .isInstanceOf(ExpressaoInvalidaException.class);
        // Com DIAS = 1 na avaliação de teste isto divide por zero, mas é uma expressão válida.
        assertThat(service.criar(FLUXO, calculo("MEDIA", "100 / (#DIAS - 1)", null)).id()).isNotNull();
    }

    @Test
    void renamingRewritesReferencesInDependentExpressionsOnly() {
        VariavelResponse salarioBase = service.criar(FLUXO, naoCalculada("SALARIO_BASE", TipoVariavel.CONTRATUAL));
        service.criar(FLUXO, naoCalculada("SALARIO_BASE_EXTRA", TipoVariavel.CONTRATUAL));
        VariavelResponse bruto = service.criar(FLUXO,
                calculo("BRUTO", "#SALARIO_BASE + #SALARIO_BASE_EXTRA", TipoRubrica.PROVENTO));

        service.atualizar(FLUXO, salarioBase.id(), naoCalculada("SALARIO", TipoVariavel.CONTRATUAL));
        entityManager.flush();
        entityManager.clear();

        assertThat(service.buscar(FLUXO, bruto.id()).expressao()).isEqualTo("#SALARIO + #SALARIO_BASE_EXTRA");
        assertThat(service.buscar(FLUXO, salarioBase.id()).nome()).isEqualTo("SALARIO");
    }

    @Test
    void refusesSwitchingBetweenCalculatedAndNonCalculatedTypes() {
        VariavelResponse faltas = service.criar(FLUXO, entrada("FALTAS", false));

        assertThatThrownBy(() -> service.atualizar(FLUXO, faltas.id(), calculo("FALTAS", "1 + 1", null)))
                .isInstanceOf(RegraFolhaPagamentoException.class);
    }

    @Test
    void refusesDeletingAReferencedVariableAndDeletesAFreeOne() {
        VariavelResponse horas = service.criar(FLUXO, entrada("HORAS", false));
        VariavelResponse dobro = service.criar(FLUXO, calculo("DOBRO", "#HORAS * 2", null));

        assertThatThrownBy(() -> service.excluir(FLUXO, horas.id()))
                .isInstanceOf(ConflitoFolhaPagamentoException.class)
                .hasMessageContaining("DOBRO");

        service.excluir(FLUXO, dobro.id());
        service.excluir(FLUXO, horas.id());
        entityManager.flush();
        assertThat(service.listar(FLUXO)).isEmpty();
        // Exclusão lógica: a linha fica e o nome pode ser reutilizado.
        assertThat(entityManager.find(Variavel.class, horas.id()).getHoraExclusao()).isNotNull();
        assertThat(service.criar(FLUXO, entrada("HORAS", true)).id()).isNotEqualTo(horas.id());
    }

    @Test
    void protectsTheReservedRemuneracaoVariable() {
        assertThatThrownBy(() -> service.criar(FLUXO, entrada(Variavel.NOME_REMUNERACAO, false)))
                .isInstanceOf(RegraFolhaPagamentoException.class);
        VariavelResponse remuneracao = service.criar(FLUXO,
                naoCalculada(Variavel.NOME_REMUNERACAO, TipoVariavel.CONTRATUAL));
        VariavelResponse adicional = service.criar(FLUXO, naoCalculada("ADICIONAL", TipoVariavel.CONTRATUAL));

        assertThatThrownBy(() -> service.atualizar(FLUXO, remuneracao.id(),
                naoCalculada("SALARIO", TipoVariavel.CONTRATUAL)))
                .isInstanceOf(RegraFolhaPagamentoException.class);
        assertThatThrownBy(() -> service.atualizar(FLUXO, adicional.id(),
                naoCalculada(Variavel.NOME_REMUNERACAO, TipoVariavel.CONTRATUAL)))
                .isInstanceOf(RegraFolhaPagamentoException.class);
        assertThatThrownBy(() -> service.excluir(FLUXO, remuneracao.id()))
                .isInstanceOf(RegraFolhaPagamentoException.class);
    }

    @Test
    void aVariableWithoutLinksChangesTypeWithinItsGroup() {
        VariavelResponse adicional = service.criar(FLUXO, naoCalculada("ADICIONAL", TipoVariavel.CONTRATUAL));

        assertThat(service.atualizar(FLUXO, adicional.id(), naoCalculada("ADICIONAL", TipoVariavel.ENTRADA)).tipo())
                .isEqualTo(TipoVariavel.ENTRADA);
    }

    @Test
    void togglesMandatoryOnlyForInputs() {
        VariavelResponse faltas = service.criar(FLUXO, entrada("FALTAS", false));
        VariavelResponse salario = service.criar(FLUXO, naoCalculada("SALARIO_BASE", TipoVariavel.CONTRATUAL));

        assertThat(service.alternarObrigatoriedade(FLUXO, faltas.id()).flagObrigatoria()).isTrue();
        assertThatThrownBy(() -> service.alternarObrigatoriedade(FLUXO, salario.id()))
                .isInstanceOf(RegraFolhaPagamentoException.class);
    }

    private static VariavelRequest entrada(String nome, boolean obrigatoria) {
        return new VariavelRequest(nome, TipoVariavel.ENTRADA, null, obrigatoria, null);
    }

    private static VariavelRequest naoCalculada(String nome, TipoVariavel tipo) {
        return new VariavelRequest(nome, tipo, null, false, null);
    }

    private static VariavelRequest calculo(String nome, String expressao, TipoRubrica tipoRubrica) {
        return new VariavelRequest(nome, TipoVariavel.CALCULO, tipoRubrica, false, expressao);
    }
}
