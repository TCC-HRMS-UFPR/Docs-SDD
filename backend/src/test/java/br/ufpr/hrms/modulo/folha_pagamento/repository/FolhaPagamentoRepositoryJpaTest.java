package br.ufpr.hrms.modulo.folha_pagamento.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufpr.hrms.modulo.colaboradores.model.Cargo;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import br.ufpr.hrms.modulo.colaboradores.model.Empresa;
import br.ufpr.hrms.modulo.colaboradores.model.Estabelecimento;
import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.JornadaTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.colaboradores.model.TipoContrato;
import br.ufpr.hrms.modulo.folha_pagamento.model.AssociacaoCalculoContratual;
import br.ufpr.hrms.modulo.folha_pagamento.model.Calculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.Competencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.Entrada;
import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaColaborador;
import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaContratual;
import br.ufpr.hrms.modulo.folha_pagamento.model.FluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.FolhaPagamento;
import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetenciaFluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusUpload;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoRubrica;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Upload;
import br.ufpr.hrms.modulo.folha_pagamento.model.ValorCalculado;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class FolhaPagamentoRepositoryJpaTest {

    private static final String FLUXO = "FOLHA_PAGAMENTO";

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private FluxoCalculoRepository fluxoCalculoRepository;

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
    private AssociacaoCalculoContratualRepository associacaoRepository;

    @Autowired
    private UploadRepository uploadRepository;

    @Autowired
    private EntradaColaboradorRepository entradaColaboradorRepository;

    @Autowired
    private FolhaPagamentoRepository folhaPagamentoRepository;

    private FluxoCalculo fluxo;

    private ContratoTrabalho contrato;

    @BeforeEach
    void setUp() {
        FluxoCalculo novoFluxo = new FluxoCalculo();
        novoFluxo.setNome(FLUXO);
        fluxo = fluxoCalculoRepository.saveAndFlush(novoFluxo);
        contrato = contrato("MAT-0001");
    }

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
    void rejectsASecondStatusForTheSameCompetenciaAndFlow() {
        Competencia competencia = competenciaRepository.saveAndFlush(competencia(TipoCompetencia.ORDINARIA));
        statusRepository.saveAndFlush(status(competencia));

        assertThat(statusRepository.findByCompetenciaIdAndFluxoCalculoNome(competencia.getId(), FLUXO)).isPresent();
        assertThatThrownBy(() -> statusRepository.saveAndFlush(status(competencia)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void persistsUploadsByCascadeAndReadsThemThroughTheAssociationClass() {
        Competencia competencia = competenciaRepository.saveAndFlush(competencia(TipoCompetencia.ORDINARIA));
        StatusCompetenciaFluxoCalculo status = statusRepository.saveAndFlush(status(competencia));
        Variavel horasExtras = variavelRepository.saveAndFlush(variavel("HORAS_EXTRAS", TipoVariavel.ENTRADA));
        Variavel faltas = variavelRepository.saveAndFlush(variavel("FALTAS", TipoVariavel.ENTRADA));

        Upload antigo = uploadRepository.saveAndFlush(upload(status, 9, horasExtras));
        antigo.setStatus(StatusUpload.CALCULADO);
        Upload recente = uploadRepository.saveAndFlush(upload(status, 15, horasExtras, faltas));
        // FK circular: o status só aponta para o upload depois que ele existe.
        status.setUploadUtilizado(recente);
        statusRepository.saveAndFlush(status);
        entityManager.clear();

        assertThat(uploadRepository.findAllByStatusCompetenciaFluxoCalculoIdOrderByHorarioDesc(status.getId()))
                .extracting(Upload::getId)
                .containsExactly(recente.getId(), antigo.getId());
        assertThat(uploadRepository.findAllPorCompetenciaEFluxo(2026, Mes.DEZEMBRO, TipoCompetencia.ORDINARIA, FLUXO))
                .hasSize(2);
        // Novo upload nasce CALCULANDO; o service usa esta checagem para recusar outro em paralelo.
        assertThat(uploadRepository.existsByStatusCompetenciaFluxoCalculoIdAndStatus(
                status.getId(), StatusUpload.CALCULANDO)).isTrue();

        List<EntradaColaborador> entradasColaborador =
                entradaColaboradorRepository.findAllComEntradasByUploadId(recente.getId());
        assertThat(entradasColaborador).hasSize(1);
        // Confirma que o join fetch carregou a coleção na mesma query.
        assertThat(Hibernate.isInitialized(entradasColaborador.getFirst().getEntradas())).isTrue();
        assertThat(entradasColaborador.getFirst().getEntradas())
                .extracting(entrada -> entrada.getVariavel().getNome())
                .containsExactlyInAnyOrder("HORAS_EXTRAS", "FALTAS");
        assertThat(entradaColaboradorRepository.findByUploadIdAndContratoMatricula(recente.getId(), "MAT-0001"))
                .isPresent();

        StatusCompetenciaFluxoCalculo statusRecuperado = statusRepository.findById(status.getId()).orElseThrow();
        assertThat(statusRecuperado.getUploadUtilizado().getId()).isEqualTo(recente.getId());
        assertThat(statusRecuperado.getUploadsRealizados()).hasSize(2);
    }

    @Test
    void rejectsTheSameVariableTwiceForOneContractEntry() {
        Competencia competencia = competenciaRepository.saveAndFlush(competencia(TipoCompetencia.ORDINARIA));
        StatusCompetenciaFluxoCalculo status = statusRepository.saveAndFlush(status(competencia));
        Variavel horasExtras = variavelRepository.saveAndFlush(variavel("HORAS_EXTRAS", TipoVariavel.ENTRADA));

        assertThatThrownBy(() -> uploadRepository.saveAndFlush(upload(status, 10, horasExtras, horasExtras)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejectsTwoActiveVariablesWithTheSameName() {
        variavelRepository.saveAndFlush(variavel("FALTAS", TipoVariavel.ENTRADA));

        assertThat(variavelRepository.existsAtivaComNome(FLUXO, "FALTAS")).isTrue();
        // Índice parcial (where hora_exclusao is null): o banco recusa duas ativas com o mesmo nome.
        assertThatThrownBy(() -> variavelRepository.saveAndFlush(variavel("FALTAS", TipoVariavel.ENTRADA)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void allowsReusingTheNameOfALogicallyDeletedVariable() {
        Variavel antiga = variavelRepository.saveAndFlush(variavel("FALTAS", TipoVariavel.ENTRADA));
        antiga.excluir(OffsetDateTime.now());
        variavelRepository.saveAndFlush(antiga);

        assertThat(variavelRepository.existsAtivaComNome(FLUXO, "FALTAS")).isFalse();
        Variavel nova = variavelRepository.saveAndFlush(variavel("FALTAS", TipoVariavel.ENTRADA));
        assertThat(variavelRepository.findAtivasPorFluxo(FLUXO)).extracting(Variavel::getId)
                .containsExactly(nova.getId());
        // A excluída continua no banco para uploads antigos.
        assertThat(variavelRepository.findById(antiga.getId())).isPresent();
    }

    @Test
    void storesCalculationsAsVariablesThroughJoinedInheritance() {
        Calculo salarioBruto = calculo("SALARIO_BRUTO", TipoVariavel.CALCULO, "#SALARIO_BASE + #HORAS_EXTRAS");
        salarioBruto.setTipoRubrica(TipoRubrica.PROVENTO);
        calculoRepository.saveAndFlush(salarioBruto);
        variavelRepository.saveAndFlush(variavel("SALARIO_BASE", TipoVariavel.CONTRATUAL));
        entityManager.clear();

        // Pela base vêm as duas, e o Calculo já como subclasse.
        List<Variavel> variaveis = variavelRepository.findAtivasPorFluxo(FLUXO);
        assertThat(variaveis).hasSize(2);
        assertThat(variaveis).filteredOn(Calculo.class::isInstance)
                .singleElement()
                .satisfies(variavel -> {
                    assertThat(((Calculo) variavel).getExpressao()).isEqualTo("#SALARIO_BASE + #HORAS_EXTRAS");
                    assertThat(variavel.ehRubrica()).isTrue();
                });
        assertThat(calculoRepository.findAllByFluxoCalculoNomeAndHoraExclusaoIsNull(FLUXO))
                .extracting(Variavel::getNome)
                .containsExactly("SALARIO_BRUTO");
        assertThat(variavelRepository.findAtivasPorFluxoETipo(FLUXO, TipoVariavel.CONTRATUAL))
                .extracting(Variavel::getNome)
                .containsExactly("SALARIO_BASE");
    }

    @Test
    void findsContractualEntriesAndCalculationAssociationsByContract() {
        Variavel salarioBase = variavelRepository.saveAndFlush(variavel("SALARIO_BASE", TipoVariavel.CONTRATUAL));
        EntradaContratual entradaContratual = new EntradaContratual();
        entradaContratual.setContrato(contrato);
        entradaContratual.setVariavel(salarioBase);
        entradaContratual.setValor(new BigDecimal("3500.00"));
        entradaContratualRepository.saveAndFlush(entradaContratual);

        Calculo insalubridade = calculoRepository.saveAndFlush(
                calculo("INSALUBRIDADE", TipoVariavel.CALCULO_CONTRATUAL, "#SALARIO_BASE * 0.2"));
        AssociacaoCalculoContratual associacao = new AssociacaoCalculoContratual();
        associacao.setContrato(contrato);
        associacao.setCalculo(insalubridade);
        associacaoRepository.saveAndFlush(associacao);
        entityManager.clear();

        assertThat(entradaContratualRepository.findAllByContratoIdAndHoraExclusaoIsNull(contrato.getId()))
                .extracting(entrada -> entrada.getVariavel().getNome())
                .containsExactly("SALARIO_BASE");
        assertThat(entradaContratualRepository.existsByContratoIdAndVariavelIdAndHoraExclusaoIsNull(
                contrato.getId(), salarioBase.getId()))
                .isTrue();
        assertThat(associacaoRepository.existsByContratoIdAndCalculoIdAndHoraExclusaoIsNull(
                contrato.getId(), insalubridade.getId()))
                .isTrue();

        // Exclusão lógica em cascata usada pelo service; as linhas continuam no banco.
        OffsetDateTime agora = OffsetDateTime.now();
        assertThat(entradaContratualRepository.excluirPorVariavel(salarioBase.getId(), agora)).isEqualTo(1);
        assertThat(associacaoRepository.excluirPorCalculo(insalubridade.getId(), agora)).isEqualTo(1);
        assertThat(entradaContratualRepository.findAllByContratoIdAndHoraExclusaoIsNull(contrato.getId())).isEmpty();
        assertThat(associacaoRepository.findAllByContratoIdAndHoraExclusaoIsNull(contrato.getId())).isEmpty();
        assertThat(entradaContratualRepository.count()).isEqualTo(1);
    }

    @Test
    void persistsPayrollWithRoundedRubricasTotalsAndUsageCheck() {
        Competencia competencia = competenciaRepository.saveAndFlush(competencia(TipoCompetencia.ORDINARIA));
        StatusCompetenciaFluxoCalculo status = statusRepository.saveAndFlush(status(competencia));
        Variavel horasExtras = variavelRepository.saveAndFlush(variavel("HORAS_EXTRAS", TipoVariavel.ENTRADA));
        Variavel salario = rubrica("SALARIO", TipoRubrica.PROVENTO);
        Variavel inss = rubrica("INSS", TipoRubrica.DESCONTO);
        Variavel fgts = rubrica("FGTS", TipoRubrica.INFORMATIVO);
        Variavel aliquota = variavelRepository.saveAndFlush(variavel("ALIQUOTA_INSS", TipoVariavel.CALCULO));
        Variavel semUso = variavelRepository.saveAndFlush(variavel("SEM_USO", TipoVariavel.ENTRADA));
        Upload upload = uploadRepository.saveAndFlush(upload(status, 10, horasExtras));

        FolhaPagamento folha = new FolhaPagamento(upload.getEntradasColaborador().getFirst());
        folha.adicionarValorCalculado(new ValorCalculado(salario, new BigDecimal("3500.005")));
        folha.adicionarValorCalculado(new ValorCalculado(inss, new BigDecimal("385.0049")));
        folha.adicionarValorCalculado(new ValorCalculado(fgts, new BigDecimal("280.00")));
        folha.adicionarValorCalculado(new ValorCalculado(aliquota, new BigDecimal("0.1123456789")));
        folhaPagamentoRepository.saveAndFlush(folha);
        entityManager.clear();

        List<FolhaPagamento> folhas = folhaPagamentoRepository.findAllComValoresByUploadId(upload.getId());
        assertThat(folhas).hasSize(1);
        FolhaPagamento recuperada = folhas.getFirst();
        // HALF_EVEN: 3500.005 -> 3500.00; 385.0049 -> 385.00.
        assertThat(recuperada.getTotalProventos()).isEqualByComparingTo("3500.00");
        assertThat(recuperada.getTotalDescontos()).isEqualByComparingTo("385.00");
        assertThat(recuperada.getSalarioLiquido()).isEqualByComparingTo("3115.00");
        assertThat(recuperada.getProventos()).singleElement()
                .satisfies(valor -> assertThat(valor.getVariavel().getNome()).isEqualTo("SALARIO"));
        assertThat(recuperada.getDescontos()).hasSize(1);
        assertThat(recuperada.getInformativos()).hasSize(1);
        // Não-rubrica mantém as 10 casas do cálculo.
        assertThat(recuperada.getValoresNaoRubrica()).singleElement()
                .satisfies(valor -> assertThat(valor.getValor()).isEqualByComparingTo("0.1123456789"));

        assertThat(variavelRepository.estahEmUsoPorUpload(horasExtras.getId())).isTrue();
        assertThat(variavelRepository.estahEmUsoPorUpload(salario.getId())).isTrue();
        assertThat(variavelRepository.estahEmUsoPorUpload(semUso.getId())).isFalse();

        // Uma folha por EntradaColaborador.
        FolhaPagamento duplicada = new FolhaPagamento(
                entradaColaboradorRepository.findById(folha.getEntradaColaborador().getId()).orElseThrow());
        assertThatThrownBy(() -> folhaPagamentoRepository.saveAndFlush(duplicada))
                .isInstanceOf(DataIntegrityViolationException.class);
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
        status.setFluxoCalculo(fluxo);
        status.setStatus(StatusCompetencia.ABERTA);
        return status;
    }

    private Variavel variavel(String nome, TipoVariavel tipo) {
        Variavel variavel = new Variavel();
        variavel.setNome(nome);
        variavel.setTipo(tipo);
        variavel.setFluxoCalculo(fluxo);
        return variavel;
    }

    private Variavel rubrica(String nome, TipoRubrica tipoRubrica) {
        Variavel variavel = variavel(nome, TipoVariavel.CALCULO);
        variavel.setTipoRubrica(tipoRubrica);
        return variavelRepository.saveAndFlush(variavel);
    }

    private Calculo calculo(String nome, TipoVariavel tipo, String expressao) {
        Calculo calculo = new Calculo();
        calculo.setNome(nome);
        calculo.setTipo(tipo);
        calculo.setFluxoCalculo(fluxo);
        calculo.setExpressao(expressao);
        return calculo;
    }

    private Upload upload(StatusCompetenciaFluxoCalculo status, int hora, Variavel... variaveis) {
        Upload upload = new Upload();
        upload.setIdentificadorResponsavel("rh.teste");
        upload.setStatusCompetenciaFluxoCalculo(status);
        upload.setHorario(OffsetDateTime.of(2026, 12, 5, hora, 0, 0, 0, ZoneOffset.ofHours(-3)));
        EntradaColaborador entradaColaborador = new EntradaColaborador();
        entradaColaborador.setUpload(upload);
        entradaColaborador.setContrato(contrato);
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

    // Estrutura mínima do módulo colaboradores para ter um contrato válido.
    private ContratoTrabalho contrato(String matricula) {
        Empresa empresa = new Empresa();
        empresa.setRazaoSocial("Asgard Cloud Tecnologia Ltda.");
        empresa.setCnpjPrincipal("11222333000181");
        empresa.setEnquadramentoTributario("LUCRO_PRESUMIDO");
        empresa.setAliquotaRat(new BigDecimal("2.00"));
        empresa.setFatorFap(new BigDecimal("1.0000"));
        entityManager.persist(empresa);

        Estabelecimento estabelecimento = new Estabelecimento();
        estabelecimento.setNomeEstabelecimento("Matriz Curitiba");
        estabelecimento.setCnpj("11222333000181");
        estabelecimento.setEmpresa(empresa);
        entityManager.persist(estabelecimento);

        Departamento departamento = new Departamento();
        departamento.setNomeDepartamento("Recursos Humanos");
        departamento.setCentroCusto("RH-001");
        departamento.setEstabelecimento(estabelecimento);
        entityManager.persist(departamento);

        Cargo cargo = new Cargo();
        cargo.setTitulo("Analista de RH");
        cargo.setCbo("2524-05");
        cargo.setPisoSalarial(new BigDecimal("3000.00"));
        cargo.setTetoSalarial(new BigDecimal("5000.00"));
        cargo.setAtivo(true);
        entityManager.persist(cargo);

        JornadaTrabalho jornada = new JornadaTrabalho();
        jornada.setDescricao("220 horas mensais");
        jornada.setHorasSemanais(44);
        jornada.setHorasMensais(220);
        jornada.setAtivo(true);
        entityManager.persist(jornada);

        Colaborador colaborador = new Colaborador(
                "Maria de Souza", "11144477735", LocalDate.of(1995, 6, 15), Sexo.FEMININO, EstadoCivil.SOLTEIRO,
                "01001000", "Praça da Sé", "100", null, "Sé", "São Paulo", "SP");
        entityManager.persist(colaborador);

        ContratoTrabalho novoContrato = new ContratoTrabalho();
        novoContrato.setMatricula(matricula);
        novoContrato.setTipoContrato(TipoContrato.CLT_PRAZO_INDETERMINADO);
        novoContrato.setDataAdmissao(LocalDate.of(2026, 1, 5));
        novoContrato.setRemuneracaoAtual(new BigDecimal("3500.00"));
        novoContrato.setStatus(StatusContrato.ATIVO);
        novoContrato.setClausulaAssecuratoria(false);
        novoContrato.setColaborador(colaborador);
        novoContrato.setCargo(cargo);
        novoContrato.setDepartamento(departamento);
        novoContrato.setJornadaTrabalho(jornada);
        entityManager.persist(novoContrato);
        entityManager.flush();
        return novoContrato;
    }
}
