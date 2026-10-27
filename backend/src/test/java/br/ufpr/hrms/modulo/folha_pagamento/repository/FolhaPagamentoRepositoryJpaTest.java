package br.ufpr.hrms.modulo.folha_pagamento.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufpr.hrms.modulo.folha_pagamento.model.Calculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.Competencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.Entrada;
import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaColaborador;
import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaContratual;
import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetenciaFluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Upload;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class FolhaPagamentoRepositoryJpaTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private CompetenciaRepository competenciaRepository;

    @Autowired
    private StatusCompetenciaFluxoCalculoRepository statusRepository;

    @Autowired
    private VariavelRepository variavelRepository;

    @Autowired
    private CalculoRepository calculoRepository;

    @Autowired
    private EntradaContratualRepository entradaContratualRepository;

    @Autowired
    private UploadRepository uploadRepository;

    @Autowired
    private EntradaColaboradorRepository entradaColaboradorRepository;

    @Test
    void allowsOrdinaryAndThirteenthSalaryInTheSameMonthButRejectsDuplicates() {
        competenciaRepository.saveAndFlush(competencia(TipoCompetencia.ORDINARIA));
        competenciaRepository.saveAndFlush(competencia(TipoCompetencia.DECIMO_TERCEIRO));

        assertThat(competenciaRepository.findByAnoAndMesAndTipo(2026, Mes.DEZEMBRO, TipoCompetencia.DECIMO_TERCEIRO))
                .isPresent();
        assertThat(competenciaRepository.existsByAnoAndMesAndTipo(2026, Mes.DEZEMBRO, TipoCompetencia.ORDINARIA))
                .isTrue();
        assertThatThrownBy(() -> competenciaRepository.saveAndFlush(competencia(TipoCompetencia.ORDINARIA)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void persistsUploadsByCascadeAndReadsThemThroughTheAssociationClass() {
        Competencia competencia = competenciaRepository.saveAndFlush(competencia(TipoCompetencia.ORDINARIA));
        StatusCompetenciaFluxoCalculo status = statusRepository.saveAndFlush(status(competencia));
        Variavel horasExtras = variavelRepository.saveAndFlush(variavel("HORAS_EXTRAS", TipoVariavel.ENTRADA));
        Variavel faltas = variavelRepository.saveAndFlush(variavel("FALTAS", TipoVariavel.ENTRADA));

        Upload antigo = uploadRepository.saveAndFlush(upload(status, 9, horasExtras));
        Upload recente = uploadRepository.saveAndFlush(upload(status, 15, horasExtras, faltas));
        // FK circular: o status só aponta para o upload depois que ele existe.
        status.setUploadUtilizado(recente);
        statusRepository.saveAndFlush(status);
        entityManager.clear();

        assertThat(uploadRepository.findAllByStatusCompetenciaFluxoCalculoIdOrderByHorarioDesc(status.getId()))
                .extracting(Upload::getId)
                .containsExactly(recente.getId(), antigo.getId());
        assertThat(statusRepository.findAllByCompetenciaId(competencia.getId())).hasSize(1);

        List<EntradaColaborador> entradasColaborador =
                entradaColaboradorRepository.findAllComEntradasByUploadId(recente.getId());
        assertThat(entradasColaborador).hasSize(1);
        // Confirma que o join fetch carregou a coleção na mesma query.
        assertThat(Hibernate.isInitialized(entradasColaborador.getFirst().getEntradas())).isTrue();
        assertThat(entradasColaborador.getFirst().getEntradas())
                .extracting(entrada -> entrada.getVariavel().getNome())
                .containsExactlyInAnyOrder("HORAS_EXTRAS", "FALTAS");

        StatusCompetenciaFluxoCalculo statusRecuperado = statusRepository.findById(status.getId()).orElseThrow();
        assertThat(statusRecuperado.getUploadUtilizado().getId()).isEqualTo(recente.getId());
        assertThat(statusRecuperado.getUploadsRealizados()).hasSize(2);
    }

    @Test
    void rejectsTheSameVariableTwiceForOneCollaboratorEntry() {
        Competencia competencia = competenciaRepository.saveAndFlush(competencia(TipoCompetencia.ORDINARIA));
        StatusCompetenciaFluxoCalculo status = statusRepository.saveAndFlush(status(competencia));
        Variavel horasExtras = variavelRepository.saveAndFlush(variavel("HORAS_EXTRAS", TipoVariavel.ENTRADA));

        assertThatThrownBy(() -> uploadRepository.saveAndFlush(upload(status, 10, horasExtras, horasExtras)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void sharesTheVariableIdWithItsCalculation() {
        Variavel variavel = variavelRepository.saveAndFlush(variavel("SALARIO_BRUTO", TipoVariavel.CALCULO));
        Calculo calculo = new Calculo();
        calculo.setVariavel(variavel);
        calculo.setExpressao("SALARIO_BASE + HORAS_EXTRAS");
        calculoRepository.saveAndFlush(calculo);
        entityManager.clear();

        Calculo recuperado = calculoRepository.findById(variavel.getId()).orElseThrow();
        assertThat(recuperado.getId()).isEqualTo(variavel.getId());
        assertThat(recuperado.getNome()).isEqualTo("SALARIO_BRUTO");
    }

    @Test
    void findsContractualEntriesByVariableAndVariablesByType() {
        Variavel salarioBase = variavel("SALARIO_BASE", TipoVariavel.CONTRATUAL);
        salarioBase.setFlagObrigatoria(true);
        salarioBase = variavelRepository.saveAndFlush(salarioBase);
        EntradaContratual entradaContratual = new EntradaContratual();
        entradaContratual.setVariavel(salarioBase);
        entradaContratual.setValor(new BigDecimal("3500.00"));
        entradaContratualRepository.saveAndFlush(entradaContratual);

        assertThat(entradaContratualRepository.findAllByVariavelId(salarioBase.getId())).hasSize(1);
        assertThat(variavelRepository.findAllByTipo(TipoVariavel.CONTRATUAL))
                .extracting(Variavel::getNome)
                .contains("SALARIO_BASE");
    }

    @Test
    void togglesMandatoryFlagOnlyForInputVariables() {
        Variavel entrada = variavel("FALTAS", TipoVariavel.ENTRADA);
        entrada.switchFlagObrigatoria();
        assertThat(entrada.getFlagObrigatoria()).isTrue();

        Variavel contratual = variavel("SALARIO_BASE", TipoVariavel.CONTRATUAL);
        assertThatThrownBy(contratual::switchFlagObrigatoria).isInstanceOf(IllegalStateException.class);
    }

    private Competencia competencia(TipoCompetencia tipo) {
        Competencia competencia = new Competencia();
        competencia.setAno(2026);
        competencia.setMes(Mes.DEZEMBRO);
        competencia.setTipo(tipo);
        return competencia;
    }

    private StatusCompetenciaFluxoCalculo status(Competencia competencia) {
        StatusCompetenciaFluxoCalculo status = new StatusCompetenciaFluxoCalculo();
        status.setCompetencia(competencia);
        status.setStatus(StatusCompetencia.ABERTA);
        return status;
    }

    private Variavel variavel(String nome, TipoVariavel tipo) {
        Variavel variavel = new Variavel();
        variavel.setNome(nome);
        variavel.setTipo(tipo);
        return variavel;
    }

    private Upload upload(StatusCompetenciaFluxoCalculo status, int hora, Variavel... variaveis) {
        Upload upload = new Upload();
        upload.setStatusCompetenciaFluxoCalculo(status);
        upload.setHorario(OffsetDateTime.of(2026, 12, 5, hora, 0, 0, 0, ZoneOffset.ofHours(-3)));
        EntradaColaborador entradaColaborador = new EntradaColaborador();
        entradaColaborador.setUpload(upload);
        for (Variavel variavel : variaveis) {
            Entrada entrada = new Entrada();
            entrada.setEntradaColaborador(entradaColaborador);
            entrada.setVariavel(variavel);
            entrada.setValor(BigDecimal.TEN);
            entradaColaborador.getEntradas().add(entrada);
        }
        upload.getEntradasColaborador().add(entradaColaborador);
        return upload;
    }
}
