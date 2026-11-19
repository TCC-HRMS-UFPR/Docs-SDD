package br.ufpr.hrms.modulo.folha_pagamento.service;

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
import br.ufpr.hrms.modulo.folha_pagamento.DTO.CompetenciaRequest;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.CompetenciaResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.EntradaColaboradorRequest;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.FolhaPagamentoResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.UploadResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.ValorCalculadoResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.VariavelRequest;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.VariavelResponse;
import br.ufpr.hrms.modulo.folha_pagamento.exception.ConflitoFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.exception.RegraFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaContratual;
import br.ufpr.hrms.modulo.folha_pagamento.model.FluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusUpload;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoRubrica;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import br.ufpr.hrms.modulo.folha_pagamento.motor.AvaliacaoExpressaoException;
import br.ufpr.hrms.modulo.folha_pagamento.repository.FluxoCalculoRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.UploadRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

// O cálculo é chamado de forma síncrona: em teste a transação não comita, então o evento AFTER_COMMIT não dispara.
@SpringBootTest
@Transactional
class ProcessamentoFolhaServiceTest {

    private static final String FLUXO = "FOLHA_PAGAMENTO";
    private static final int ANO = 2026;
    private static final Mes MES = Mes.DEZEMBRO;
    private static final TipoCompetencia TIPO = TipoCompetencia.ORDINARIA;

    @Autowired
    private ProcessamentoFolhaService service;

    @Autowired
    private CompetenciaService competenciaService;

    @Autowired
    private MotorService motorService;

    @Autowired
    private FluxoCalculoRepository fluxoCalculoRepository;

    @Autowired
    private UploadRepository uploadRepository;

    @Autowired
    private EntityManager entityManager;

    private ContratoTrabalho contrato;

    private Departamento departamento;

    private Cargo cargo;

    private JornadaTrabalho jornada;

    @BeforeEach
    void setUp() {
        FluxoCalculo fluxo = new FluxoCalculo();
        fluxo.setNome(FLUXO);
        fluxoCalculoRepository.saveAndFlush(fluxo);
        competenciaService.criar(FLUXO, new CompetenciaRequest(ANO, MES, TIPO));

        Colaborador colaborador = estruturaColaborador();
        contrato = contrato(colaborador, "MAT-0001", StatusContrato.ATIVO);
        contrato(colaborador, "MAT-0002", StatusContrato.ATIVO);

        motorService.criar(FLUXO, new VariavelRequest("HORAS_EXTRAS", TipoVariavel.ENTRADA, null, true, null));
        motorService.criar(FLUXO, new VariavelRequest("FALTAS", TipoVariavel.ENTRADA, null, false, null));
        VariavelResponse salarioBase = motorService.criar(FLUXO,
                new VariavelRequest("SALARIO_BASE", TipoVariavel.CONTRATUAL, null, false, null));
        motorService.criar(FLUXO, new VariavelRequest("BRUTO", TipoVariavel.CALCULO, TipoRubrica.PROVENTO, false,
                "#SALARIO_BASE + #HORAS_EXTRAS * 10 - #FALTAS"));
        motorService.criar(FLUXO, new VariavelRequest("INSS", TipoVariavel.CALCULO, TipoRubrica.DESCONTO, false,
                "#BRUTO * 0.1"));

        EntradaContratual entradaContratual = new EntradaContratual();
        entradaContratual.setContrato(contrato);
        entradaContratual.setVariavel(entityManager.find(Variavel.class, salarioBase.id()));
        entradaContratual.setValor(new BigDecimal("3000.00"));
        entityManager.persist(entradaContratual);
        entityManager.flush();
    }

    @Test
    void registersAValidUploadAsCalculatingThenCalculatesItsPayroll() {
        UploadResponse upload = registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", new BigDecimal("5"))));

        assertThat(upload.status()).isEqualTo(StatusUpload.CALCULANDO);
        assertThat(upload.contratosAusentes()).containsExactly("MAT-0002");
        // Selecionado na hora; o status só muda quando o cálculo termina.
        CompetenciaResponse antes = competencia();
        assertThat(antes.status()).isEqualTo(StatusCompetencia.ABERTA);
        assertThat(antes.idUploadUtilizado()).isEqualTo(upload.id());
        assertThatThrownBy(() -> registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ONE))))
                .isInstanceOf(ConflitoFolhaPagamentoException.class);

        service.calcularUpload(upload.id());
        entityManager.flush();
        entityManager.clear();

        assertThat(uploadRepository.findById(upload.id()).orElseThrow().getStatus()).isEqualTo(StatusUpload.CALCULADO);
        CompetenciaResponse depois = competencia();
        assertThat(depois.status()).isEqualTo(StatusCompetencia.CALCULADA);
        assertThat(depois.totalBrutoCalculado()).isEqualByComparingTo("3050.00");
        assertThat(depois.totalContratosCalculados()).isEqualTo(1);

        FolhaPagamentoResponse folha = service.listarFolhas(upload.id()).getFirst();
        assertThat(folha.proventos()).extracting(ValorCalculadoResponse::variavel).containsExactly("BRUTO");
        assertThat(folha.totalDescontos()).isEqualByComparingTo("305.00");
        assertThat(folha.salarioLiquido()).isEqualByComparingTo("2745.00");
        // Entrada opcional ausente entra como 0 e é guardada junto com os demais valores não rubrica.
        assertThat(folha.valoresNaoRubrica()).extracting(ValorCalculadoResponse::variavel)
                .containsExactlyInAnyOrder("SALARIO_BASE", "HORAS_EXTRAS", "FALTAS");
    }

    @Test
    void deletingAVariableUsedByAnUploadKeepsThePayrollIntactAndLeavesItOutOfNewCalculations() {
        UploadResponse primeiro = registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", new BigDecimal("5"))));
        service.calcularUpload(primeiro.id());
        Long idInss = motorService.listar(FLUXO).stream()
                .filter(variavel -> variavel.nome().equals("INSS")).findFirst().orElseThrow().id();

        motorService.excluir(FLUXO, idInss);
        UploadResponse segundo = registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", new BigDecimal("5"))));
        service.calcularUpload(segundo.id());
        entityManager.flush();
        entityManager.clear();

        assertThat(service.listarFolhas(primeiro.id()).getFirst().descontos())
                .extracting(ValorCalculadoResponse::variavel).containsExactly("INSS");
        assertThat(service.listarFolhas(segundo.id()).getFirst().descontos()).isEmpty();
    }

    @Test
    @WithMockUser(username = "rh.maria")
    void recordsTheUploaderFromTheAuthenticatedUser() {
        UploadResponse upload = registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ONE)));

        assertThat(upload.responsavel()).isEqualTo("rh.maria");
        assertThat(uploadRepository.findById(upload.id()).orElseThrow().getIdentificadorResponsavel())
                .isEqualTo("rh.maria");
    }

    @Test
    void savesAnUploadWithInvalidContentAsFailedAndReopensTheCompetencia() {
        UploadResponse upload = registrar(item("MAT-0001", Map.of("FALTAS", BigDecimal.ONE)));

        assertThat(upload.status()).isEqualTo(StatusUpload.FALHO);
        assertThat(upload.mensagemFalha()).contains("HORAS_EXTRAS");
        CompetenciaResponse competencia = competencia();
        assertThat(competencia.status()).isEqualTo(StatusCompetencia.ABERTA);
        assertThat(competencia.idUploadUtilizado()).isNull();
    }

    @Test
    void rejectsUnstorableReferencesWithoutSavingTheUpload() {
        long antes = uploadRepository.count();

        assertThatThrownBy(() -> registrar(item("MAT-9999", Map.of("HORAS_EXTRAS", BigDecimal.ONE))))
                .isInstanceOf(RegraFolhaPagamentoException.class)
                .hasMessageContaining("MAT-9999");
        assertThatThrownBy(() -> registrar(item("MAT-0001", Map.of("NAO_EXISTE", BigDecimal.ONE))))
                .isInstanceOf(RegraFolhaPagamentoException.class)
                .hasMessageContaining("NAO_EXISTE");
        assertThat(uploadRepository.count()).isEqualTo(antes);
    }

    @Test
    void propagatesCalculationErrorsSoTheRunIsRolledBack() {
        motorService.criar(FLUXO, new VariavelRequest("MEDIA", TipoVariavel.CALCULO, null, false, "100 / #FALTAS"));
        UploadResponse upload = registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ONE)));

        assertThatThrownBy(() -> service.calcularUpload(upload.id()))
                .isInstanceOf(AvaliacaoExpressaoException.class)
                .hasMessageContaining("MEDIA");
    }

    @Test
    void closedCompetenciaRefusesUploadsAndManualSelectionRecomputesTotals() {
        UploadResponse primeiro = registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", new BigDecimal("5"))));
        service.calcularUpload(primeiro.id());
        UploadResponse segundo = registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ZERO)));
        service.calcularUpload(segundo.id());
        entityManager.flush();
        assertThat(competencia().totalBrutoCalculado()).isEqualByComparingTo("3000.00");

        CompetenciaResponse selecionada = competenciaService.selecionarUpload(FLUXO, ANO, MES, TIPO, primeiro.id());
        assertThat(selecionada.idUploadUtilizado()).isEqualTo(primeiro.id());
        assertThat(selecionada.totalBrutoCalculado()).isEqualByComparingTo("3050.00");

        assertThat(competenciaService.fechar(FLUXO, ANO, MES, TIPO).status()).isEqualTo(StatusCompetencia.FECHADA);
        assertThatThrownBy(() -> registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ONE))))
                .isInstanceOf(ConflitoFolhaPagamentoException.class);
        assertThat(competenciaService.publicar(FLUXO, ANO, MES, TIPO).status()).isEqualTo(StatusCompetencia.PUBLICADA);
        assertThatThrownBy(() -> competenciaService.reabrir(FLUXO, ANO, MES, TIPO))
                .isInstanceOf(ConflitoFolhaPagamentoException.class);
    }

    private UploadResponse registrar(EntradaColaboradorRequest... itens) {
        return service.registrarUpload(FLUXO, ANO, MES, TIPO, List.of(itens));
    }

    private CompetenciaResponse competencia() {
        return competenciaService.buscar(FLUXO, ANO, MES, TIPO);
    }

    private static EntradaColaboradorRequest item(String matricula, Map<String, BigDecimal> entradas) {
        return new EntradaColaboradorRequest(matricula, entradas);
    }

    // Estrutura mínima do módulo colaboradores, compartilhada pelos dois contratos.
    private Colaborador estruturaColaborador() {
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

        departamento = new Departamento();
        departamento.setNomeDepartamento("Recursos Humanos");
        departamento.setCentroCusto("RH-001");
        departamento.setEstabelecimento(estabelecimento);
        entityManager.persist(departamento);

        cargo = new Cargo();
        cargo.setTitulo("Analista de RH");
        cargo.setCbo("2524-05");
        cargo.setPisoSalarial(new BigDecimal("3000.00"));
        cargo.setTetoSalarial(new BigDecimal("5000.00"));
        cargo.setAtivo(true);
        entityManager.persist(cargo);

        jornada = new JornadaTrabalho();
        jornada.setDescricao("220 horas mensais");
        jornada.setHorasSemanais(44);
        jornada.setHorasMensais(220);
        jornada.setAtivo(true);
        entityManager.persist(jornada);

        Colaborador colaborador = new Colaborador(
                "Maria de Souza", "11144477735", LocalDate.of(1995, 6, 15), Sexo.FEMININO, EstadoCivil.SOLTEIRO,
                "01001000", "Praça da Sé", "100", null, "Sé", "São Paulo", "SP");
        entityManager.persist(colaborador);
        return colaborador;
    }

    private ContratoTrabalho contrato(Colaborador colaborador, String matricula, StatusContrato status) {
        ContratoTrabalho novo = new ContratoTrabalho();
        novo.setMatricula(matricula);
        novo.setTipoContrato(TipoContrato.CLT_PRAZO_INDETERMINADO);
        novo.setDataAdmissao(LocalDate.of(2026, 1, 5));
        novo.setRemuneracaoAtual(new BigDecimal("3000.00"));
        novo.setStatus(status);
        novo.setClausulaAssecuratoria(false);
        novo.setColaborador(colaborador);
        novo.setCargo(cargo);
        novo.setDepartamento(departamento);
        novo.setJornadaTrabalho(jornada);
        entityManager.persist(novo);
        return novo;
    }
}
