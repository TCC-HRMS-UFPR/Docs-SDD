package br.ufpr.hrms.modulo.folha_pagamento.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufpr.hrms.modulo.folha_pagamento.exception.JustificativaInvalidaException;
import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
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
import br.ufpr.hrms.modulo.colaboradores.DTO.AssociacaoCalculoContratualRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.EntradaContratualRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.ValorEntradaContratualRequest;
import br.ufpr.hrms.modulo.colaboradores.service.ConfiguracaoFolhaContratoService;
import br.ufpr.hrms.modulo.folha_pagamento.model.ValorCalculado;
import br.ufpr.hrms.modulo.folha_pagamento.repository.FolhaPagamentoRepository;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.CompetenciaRequest;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.CompetenciaResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.EntradaColaboradorRequest;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.FolhaPagamentoResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.MinhaCompetenciaResponse;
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
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;

// O cálculo é chamado de forma síncrona: em teste a transação não comita, então o evento AFTER_COMMIT não dispara.
@SpringBootTest
@Transactional
class ProcessamentoFolhaServiceTest {

    private static final String FLUXO = "FOLHA_PAGAMENTO";
    private static final int ANO = 2026;
    private static final Mes MES = Mes.DEZEMBRO;
    private static final TipoCompetencia TIPO = TipoCompetencia.ORDINARIA;
    private static final String JUSTIFICATIVA = "Faltou o adicional noturno do Bruno.";

    @Autowired
    private br.ufpr.hrms.modulo.auditoria.repository.EventoAuditoriaRepository eventoAuditoriaRepository;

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
    private ConfiguracaoFolhaContratoService configuracaoFolhaContratoService;

    @Autowired
    private FolhaPagamentoRepository folhaPagamentoRepository;

    @Autowired
    private EntityManager entityManager;

    private ContratoTrabalho contrato;

    private Colaborador colaborador;

    private Long idEntradaSalarioBase;

    private Departamento departamento;

    private Cargo cargo;

    private JornadaTrabalho jornada;

    @BeforeEach
    void setUp() {
        FluxoCalculo fluxo = new FluxoCalculo();
        fluxo.setNome(FLUXO);
        fluxoCalculoRepository.saveAndFlush(fluxo);
        competenciaService.criar(FLUXO, new CompetenciaRequest(ANO, MES, TIPO));

        colaborador = estruturaColaborador();
        // Usuário logado = este colaborador, vinculado à conta pelo "sub" do token.
        autenticarComo(colaborador);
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

        idEntradaSalarioBase = configuracaoFolhaContratoService.adicionarEntrada("MAT-0001",
                new EntradaContratualRequest(salarioBase.id(), new BigDecimal("3000.00"))).id();
        entityManager.flush();
    }

    @AfterEach
    void limparAutenticacao() {
        SecurityContextHolder.clearContext();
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

        FolhaPagamentoResponse folha = service.listarFolhas(FLUXO, ANO, MES, TIPO, upload.id()).getFirst();
        assertThat(folha.proventos()).extracting(ValorCalculadoResponse::variavel).containsExactly("BRUTO");
        assertThat(folha.totalDescontos()).isEqualByComparingTo("305.00");
        assertThat(folha.salarioLiquido()).isEqualByComparingTo("2745.00");
        // Entrada opcional ausente entra como 0 e é guardada junto com os demais valores não rubrica.
        assertThat(folha.valoresNaoRubrica()).extracting(ValorCalculadoResponse::variavel)
                .containsExactlyInAnyOrder("SALARIO_BASE", "HORAS_EXTRAS", "FALTAS");

        // Só o valor CONTRATUAL aponta para a linha de EntradaContratual de onde veio.
        List<ValorCalculado> valores = folhaPagamentoRepository.findAllComValoresByUploadId(upload.id())
                .getFirst().getValoresCalculados();
        assertThat(valores).filteredOn(valor -> valor.getVariavel().getNome().equals("SALARIO_BASE"))
                .singleElement()
                .satisfies(valor -> assertThat(valor.getEntradaContratual().getId()).isEqualTo(idEntradaSalarioBase));
        assertThat(valores).filteredOn(valor -> !valor.getVariavel().getNome().equals("SALARIO_BASE"))
                .allSatisfy(valor -> assertThat(valor.getEntradaContratual()).isNull());
    }

    @Test
    void readsRemuneracaoFromTheContractAndPaysContractsOnLeave() {
        motorService.criar(FLUXO, new VariavelRequest(Variavel.NOME_REMUNERACAO, TipoVariavel.CONTRATUAL,
                null, false, null));
        motorService.criar(FLUXO, new VariavelRequest("SALARIO", TipoVariavel.CALCULO, TipoRubrica.PROVENTO,
                false, "#REMUNERACAO * 1"));
        ContratoTrabalho afastado = contrato(colaborador, "MAT-0003", StatusContrato.AFASTADO);
        afastado.setRemuneracaoAtual(new BigDecimal("4200.00"));
        contrato(colaborador, "MAT-0004", StatusContrato.ATIVO);
        contrato(colaborador, "MAT-0005", StatusContrato.EM_ADMISSAO);
        entityManager.flush();

        UploadResponse emAdmissao = registrar(item("MAT-0005", Map.of("HORAS_EXTRAS", BigDecimal.ZERO)));
        assertThat(emAdmissao.status()).isEqualTo(StatusUpload.FALHO);
        assertThat(emAdmissao.mensagemFalha()).contains("MAT-0005", "EM_ADMISSAO");

        UploadResponse upload = registrar(item("MAT-0003", Map.of("HORAS_EXTRAS", BigDecimal.ZERO)));
        // Afastados contam como contratos que deveriam estar no upload; em admissão, não.
        assertThat(upload.contratosAusentes()).containsExactly("MAT-0001", "MAT-0002", "MAT-0004");

        service.calcularUpload(upload.id());
        entityManager.flush();
        entityManager.clear();

        FolhaPagamentoResponse folha = service.listarFolhas(FLUXO, ANO, MES, TIPO, upload.id()).getFirst();
        assertThat(folha.proventos()).singleElement()
                .satisfies(valor -> {
                    assertThat(valor.variavel()).isEqualTo("SALARIO");
                    assertThat(valor.valor()).isEqualByComparingTo("4200.00");
                });
        // Sem EntradaContratual: o valor veio do contrato, então não há linha de origem.
        assertThat(folhaPagamentoRepository.findAllComValoresByUploadId(upload.id()).getFirst().getValoresCalculados())
                .filteredOn(valor -> valor.getVariavel().ehRemuneracao())
                .singleElement()
                .satisfies(valor -> assertThat(valor.getEntradaContratual()).isNull());
    }

    @Test
    void editingAContractualValueAlreadyUsedInAPayrollCreatesANewRow() {
        UploadResponse upload = registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", new BigDecimal("5"))));
        service.calcularUpload(upload.id());
        entityManager.flush();

        Long idNova = configuracaoFolhaContratoService.alterarValorEntrada("MAT-0001", idEntradaSalarioBase,
                new ValorEntradaContratualRequest(new BigDecimal("3200.00"))).id();
        entityManager.flush();
        entityManager.clear();

        assertThat(idNova).isNotEqualTo(idEntradaSalarioBase);
        assertThat(entityManager.find(EntradaContratual.class, idEntradaSalarioBase).getHoraExclusao()).isNotNull();
        // A folha já calculada continua apontando para a linha antiga, com o valor antigo.
        assertThat(service.listarFolhas(FLUXO, ANO, MES, TIPO, upload.id()).getFirst().valoresNaoRubrica())
                .filteredOn(valor -> valor.variavel().equals("SALARIO_BASE"))
                .singleElement()
                .satisfies(valor -> assertThat(valor.valor()).isEqualByComparingTo("3000.00"));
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

        assertThat(service.listarFolhas(FLUXO, ANO, MES, TIPO, primeiro.id()).getFirst().descontos())
                .extracting(ValorCalculadoResponse::variavel).containsExactly("INSS");
        assertThat(service.listarFolhas(FLUXO, ANO, MES, TIPO, segundo.id()).getFirst().descontos()).isEmpty();
    }

    @Test
    void recordsTheLoggedInColaboradorAsTheUploader() {
        UploadResponse upload = registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ONE)));

        assertThat(upload.idColaboradorResponsavel()).isEqualTo(colaborador.getId());
        assertThat(upload.nomeResponsavel()).isEqualTo("Maria de Souza");
    }

    @Test
    void refusesUploadsFromUsersThatAreNotColaboradores() {
        long antes = uploadRepository.count();
        autenticarComToken("sub-sem-colaborador", "admin.rh");

        assertThatThrownBy(() -> registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ONE))))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(uploadRepository.count()).isEqualTo(antes);
    }

    private void autenticarComo(Colaborador colaborador) {
        String sub = "sub-colaborador-" + colaborador.getId();
        colaborador.vincularIdentidade(sub);
        entityManager.flush();
        autenticarComToken(sub, ColaboradorAutenticadoResolver.PREFIXO_USERNAME + colaborador.getId());
    }

    private static void autenticarComToken(String sub, String username) {
        Jwt jwt = new Jwt("token", Instant.now(), Instant.now().plusSeconds(300), Map.of("alg", "RS256"),
                Map.of("sub", sub, "preferred_username", username));
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        SecurityContextHolder.setContext(contexto);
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
    void rejectsNegativeValuesAndValuesWithMoreThanTwoDecimalPlaces() {
        long antes = uploadRepository.count();

        assertThatThrownBy(() -> registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", new BigDecimal("-1")))))
                .isInstanceOf(RegraFolhaPagamentoException.class);
        assertThatThrownBy(() -> registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", new BigDecimal("1.005")))))
                .isInstanceOf(RegraFolhaPagamentoException.class);
        // Zeros à direita não contam como casas extras.
        assertThat(registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", new BigDecimal("1.500")))).status())
                .isEqualTo(StatusUpload.CALCULANDO);
        assertThat(uploadRepository.count()).isEqualTo(antes + 1);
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
        assertThatThrownBy(() -> competenciaService.reabrir(FLUXO, ANO, MES, TIPO, JUSTIFICATIVA))
                .isInstanceOf(ConflitoFolhaPagamentoException.class);
    }

    @Test
    void colaboradorSeesOnlyTheSelectedUploadOfPublishedCompetencias() {
        UploadResponse upload = registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", new BigDecimal("5"))));
        service.calcularUpload(upload.id());
        entityManager.flush();

        // CALCULADA ainda não é visível para o colaborador.
        assertThat(service.listarMinhasCompetencias()).isEmpty();
        assertThatThrownBy(() -> service.buscarMinhasFolhas(ANO, MES))
                .isInstanceOf(RecursoNaoEncontradoException.class);

        competenciaService.alterarStatus(FLUXO, ANO, MES, TIPO, StatusCompetencia.FECHADA, null);
        assertThat(competenciaService.alterarStatus(FLUXO, ANO, MES, TIPO, StatusCompetencia.PUBLICADA, null).status())
                .isEqualTo(StatusCompetencia.PUBLICADA);
        entityManager.flush();
        entityManager.clear();

        assertThat(service.listarMinhasCompetencias()).containsExactly(new MinhaCompetenciaResponse(ANO, MES));
        assertThat(service.buscarMinhasFolhas(ANO, MES)).singleElement()
                .satisfies(folha -> assertThat(folha.salarioLiquido()).isEqualByComparingTo("2745.00"));

        // Outro colaborador não vê folhas que não são dele.
        Colaborador outro = new Colaborador(
                "João da Silva", "52998224725", LocalDate.of(1990, 3, 10), Sexo.MASCULINO, EstadoCivil.CASADO,
                "01001000", "Praça da Sé", "200", null, "Sé", "São Paulo", "SP");
        entityManager.persist(outro);
        autenticarComo(outro);
        assertThat(service.listarMinhasCompetencias()).isEmpty();

        // PUBLICADA -> FECHADA é despublicar; voltar a ABERTA à mão é recusado.
        assertThat(competenciaService.alterarStatus(FLUXO, ANO, MES, TIPO, StatusCompetencia.FECHADA, null).status())
                .isEqualTo(StatusCompetencia.FECHADA);
        assertThatThrownBy(() -> competenciaService.alterarStatus(FLUXO, ANO, MES, TIPO, StatusCompetencia.ABERTA, null))
                .isInstanceOf(ConflitoFolhaPagamentoException.class);
    }

    @Test
    void uploadReadsAreScopedToTheCompetenciaInThePath() {
        UploadResponse upload = registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", new BigDecimal("5"))));
        service.calcularUpload(upload.id());
        competenciaService.criar(FLUXO, new CompetenciaRequest(ANO, Mes.NOVEMBRO, null));
        entityManager.flush();

        assertThat(service.buscarUpload(FLUXO, ANO, MES, TIPO, upload.id()).upload().id()).isEqualTo(upload.id());
        assertThat(service.buscarFolha(FLUXO, ANO, MES, TIPO, upload.id(), "MAT-0001").matricula())
                .isEqualTo("MAT-0001");
        assertThatThrownBy(() -> service.buscarFolha(FLUXO, ANO, MES, TIPO, upload.id(), "MAT-0002"))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.listarFolhas(FLUXO, ANO, Mes.NOVEMBRO, TIPO, upload.id()))
                .isInstanceOf(RecursoNaoEncontradoException.class);

        // Competência com upload não pode ser excluída; fluxo inexistente é 404.
        assertThatThrownBy(() -> competenciaService.excluir(FLUXO, ANO, MES, TIPO))
                .isInstanceOf(ConflitoFolhaPagamentoException.class);
        assertThatThrownBy(() -> competenciaService.excluir("NAO_EXISTE", ANO, Mes.NOVEMBRO, TIPO))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        competenciaService.excluir(FLUXO, ANO, Mes.NOVEMBRO, TIPO);
    }

    @Test
    void contractualCalculationsRunOnlyForContractsWhereTheyAreEnabled() {
        VariavelResponse insalubridade = motorService.criar(FLUXO, new VariavelRequest("INSALUBRIDADE",
                TipoVariavel.CALCULO_CONTRATUAL, TipoRubrica.PROVENTO, false, "1518 * 0.2"));
        configuracaoFolhaContratoService.adicionarAssociacao("MAT-0001",
                new AssociacaoCalculoContratualRequest(insalubridade.id()));
        UploadResponse upload = registrar(
                item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ZERO)),
                item("MAT-0002", Map.of("HORAS_EXTRAS", BigDecimal.ZERO)));
        service.calcularUpload(upload.id());
        entityManager.flush();
        entityManager.clear();

        Map<String, FolhaPagamentoResponse> folhas = service.listarFolhas(FLUXO, ANO, MES, TIPO, upload.id()).stream()
                .collect(java.util.stream.Collectors.toMap(FolhaPagamentoResponse::matricula, folha -> folha));
        assertThat(folhas.get("MAT-0001").proventos())
                .filteredOn(valor -> valor.variavel().equals("INSALUBRIDADE"))
                .singleElement()
                .satisfies(valor -> assertThat(valor.valor()).isEqualByComparingTo("303.60"));
        assertThat(folhas.get("MAT-0002").proventos()).extracting(ValorCalculadoResponse::variavel)
                .doesNotContain("INSALUBRIDADE");
    }

    @Test
    void savesAsFailedAnUploadThatSendsAValueForANonInputVariable() {
        UploadResponse upload = registrar(item("MAT-0001",
                Map.of("HORAS_EXTRAS", BigDecimal.ONE, "SALARIO_BASE", new BigDecimal("9999.00"))));

        assertThat(upload.status()).isEqualTo(StatusUpload.FALHO);
        assertThat(upload.mensagemFalha()).contains("Só variáveis ENTRADA", "SALARIO_BASE");
    }

    @Test
    void rejectsARepeatedMatriculaWithoutSavingTheUpload() {
        long antes = uploadRepository.count();

        assertThatThrownBy(() -> registrar(
                item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ONE)),
                item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.TEN))))
                .isInstanceOf(RegraFolhaPagamentoException.class)
                .hasMessageContaining("repetidas");
        assertThat(uploadRepository.count()).isEqualTo(antes);
    }

    @Test
    void aDisabledFlowRefusesNewCompetenciasAndUploads() {
        fluxoCalculoRepository.findById(FLUXO).orElseThrow().setFlagHabilitado(false);
        entityManager.flush();

        assertThatThrownBy(() -> registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ONE))))
                .isInstanceOf(ConflitoFolhaPagamentoException.class)
                .hasMessageContaining("desabilitado");
        assertThatThrownBy(() -> competenciaService.criar(FLUXO, new CompetenciaRequest(ANO, Mes.NOVEMBRO, null)))
                .isInstanceOf(ConflitoFolhaPagamentoException.class);
    }

    @Test
    void manualSelectionRefusesFailedUploadsUploadsOfOtherCompetenciasAndRunningCalculations() {
        UploadResponse falho = registrar(item("MAT-0001", Map.of("FALTAS", BigDecimal.ONE)));
        assertThat(falho.status()).isEqualTo(StatusUpload.FALHO);
        assertThatThrownBy(() -> competenciaService.selecionarUpload(FLUXO, ANO, MES, TIPO, falho.id()))
                .isInstanceOf(ConflitoFolhaPagamentoException.class);

        competenciaService.criar(FLUXO, new CompetenciaRequest(ANO, Mes.NOVEMBRO, null));
        UploadResponse outroMes = service.registrarUpload(FLUXO, ANO, Mes.NOVEMBRO, TIPO,
                List.of(item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ONE))));
        service.calcularUpload(outroMes.id());
        assertThatThrownBy(() -> competenciaService.selecionarUpload(FLUXO, ANO, MES, TIPO, outroMes.id()))
                .isInstanceOf(ConflitoFolhaPagamentoException.class);

        UploadResponse calculado = registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ONE)));
        service.calcularUpload(calculado.id());
        registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.TEN)));
        assertThatThrownBy(() -> competenciaService.selecionarUpload(FLUXO, ANO, MES, TIPO, calculado.id()))
                .isInstanceOf(ConflitoFolhaPagamentoException.class)
                .hasMessageContaining("em cálculo");
    }

    @Test
    void reopeningAClosedCompetenciaAcceptsUploadsAgain() {
        UploadResponse upload = registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ONE)));
        service.calcularUpload(upload.id());
        competenciaService.alterarStatus(FLUXO, ANO, MES, TIPO, StatusCompetencia.FECHADA, null);
        assertThatThrownBy(() -> registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ONE))))
                .isInstanceOf(ConflitoFolhaPagamentoException.class);

        assertThat(competenciaService.alterarStatus(FLUXO, ANO, MES, TIPO, StatusCompetencia.CALCULADA, JUSTIFICATIVA).status())
                .isEqualTo(StatusCompetencia.CALCULADA);
        assertThat(registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ONE))).status())
                .isEqualTo(StatusUpload.CALCULANDO);
    }

    @Test
    void reopeningRequiresAJustificationThatIsRecordedInTheAuditTrail() {
        UploadResponse upload = registrar(item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ONE)));
        service.calcularUpload(upload.id());
        competenciaService.alterarStatus(FLUXO, ANO, MES, TIPO, StatusCompetencia.FECHADA, null);

        for (String invalida : java.util.Arrays.asList(null, "", "   curta demais      ", "x".repeat(501))) {
            assertThatThrownBy(() -> competenciaService.alterarStatus(
                    FLUXO, ANO, MES, TIPO, StatusCompetencia.CALCULADA, invalida))
                    .isInstanceOf(JustificativaInvalidaException.class);
        }
        assertThat(competenciaService.buscar(FLUXO, ANO, MES, TIPO).status()).isEqualTo(StatusCompetencia.FECHADA);

        competenciaService.alterarStatus(FLUXO, ANO, MES, TIPO, StatusCompetencia.CALCULADA, "  " + JUSTIFICATIVA + " ");
        assertThat(eventoAuditoriaRepository.findAll()).filteredOn(evento -> evento.getAcao().equals("REABRIR_COMPETENCIA"))
                .singleElement()
                .satisfies(evento -> {
                    assertThat(evento.getDetalhe()).isEqualTo(JUSTIFICATIVA);
                    assertThat(evento.getAtorId()).isEqualTo("sub-colaborador-" + colaborador.getId());
                });
    }

    @Test
    void creatingACompetenciaOpensItInEveryEnabledFlowAndDeletingRemovesThemAll() {
        FluxoCalculo plr = new FluxoCalculo();
        plr.setNome("PLR");
        fluxoCalculoRepository.save(plr);
        FluxoCalculo desabilitado = new FluxoCalculo();
        desabilitado.setNome("ADIANTAMENTO");
        desabilitado.setFlagHabilitado(false);
        fluxoCalculoRepository.save(desabilitado);
        entityManager.flush();

        competenciaService.criar(FLUXO, new CompetenciaRequest(ANO, Mes.NOVEMBRO, null));
        assertThat(competenciaService.buscar("PLR", ANO, Mes.NOVEMBRO, TIPO).status())
                .isEqualTo(StatusCompetencia.ABERTA);
        assertThatThrownBy(() -> competenciaService.buscar("ADIANTAMENTO", ANO, Mes.NOVEMBRO, TIPO))
                .isInstanceOf(RecursoNaoEncontradoException.class);

        competenciaService.excluir("PLR", ANO, Mes.NOVEMBRO, TIPO);
        assertThatThrownBy(() -> competenciaService.buscar(FLUXO, ANO, Mes.NOVEMBRO, TIPO))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void aVariableInUseCannotChangeTypeWithinItsGroup() {
        Long idSalarioBase = motorService.listar(FLUXO, TipoVariavel.CONTRATUAL).getFirst().id();

        assertThatThrownBy(() -> motorService.atualizar(FLUXO, idSalarioBase,
                new VariavelRequest("SALARIO_BASE", TipoVariavel.ENTRADA, null, false, null)))
                .isInstanceOf(ConflitoFolhaPagamentoException.class);
    }

    @Test
    void aColaboradorWithTwoContractsSeesOnePayslipPerContract() {
        UploadResponse upload = registrar(
                item("MAT-0001", Map.of("HORAS_EXTRAS", BigDecimal.ONE)),
                item("MAT-0002", Map.of("HORAS_EXTRAS", BigDecimal.ONE)));
        service.calcularUpload(upload.id());
        competenciaService.alterarStatus(FLUXO, ANO, MES, TIPO, StatusCompetencia.FECHADA, null);
        competenciaService.alterarStatus(FLUXO, ANO, MES, TIPO, StatusCompetencia.PUBLICADA, null);
        entityManager.flush();
        entityManager.clear();

        assertThat(service.buscarMinhasFolhas(ANO, MES)).extracting(FolhaPagamentoResponse::matricula)
                .containsExactly("MAT-0001", "MAT-0002");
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
