package br.ufpr.hrms.modulo.folha_pagamento.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufpr.hrms.modulo.auditoria.model.EventoAuditoria;
import br.ufpr.hrms.modulo.auditoria.repository.EventoAuditoriaRepository;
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
import br.ufpr.hrms.modulo.folha_pagamento.DTO.UploadResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.VariavelRequest;
import br.ufpr.hrms.modulo.folha_pagamento.model.Entrada;
import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaColaborador;
import br.ufpr.hrms.modulo.folha_pagamento.model.FluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetenciaFluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusUpload;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoRubrica;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Upload;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import br.ufpr.hrms.modulo.folha_pagamento.repository.FolhaPagamentoRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.UploadRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.VariavelRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.support.TransactionTemplate;

// Sem @Transactional: o cálculo só começa depois do commit, numa thread do ExecutorCalculoUpload.
// Por isso os dados são gravados de verdade e apagados (TRUNCATE) depois de cada teste.
@SpringBootTest
class CalculoAssincronoUploadIntegrationTest {

    private static final String SUB_COLABORADOR = "sub-colaborador-assincrono";

    private static final String FLUXO = FluxoCalculo.FOLHA_PAGAMENTO;
    private static final int ANO = 2031;
    private static final Mes MES = Mes.JANEIRO;
    private static final TipoCompetencia TIPO = TipoCompetencia.ORDINARIA;

    @Autowired
    private ProcessamentoFolhaService service;

    @Autowired
    private CompetenciaService competenciaService;

    @Autowired
    private MotorService motorService;

    @Autowired
    private ExecutorCalculoUpload executorCalculoUpload;

    @Autowired
    private UploadRepository uploadRepository;

    @Autowired
    private VariavelRepository variavelRepository;

    @Autowired
    private FolhaPagamentoRepository folhaPagamentoRepository;

    @Autowired
    private EventoAuditoriaRepository eventoAuditoriaRepository;

    @Autowired
    private br.ufpr.hrms.modulo.folha_pagamento.repository.StatusCompetenciaFluxoCalculoRepository statusRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long idColaborador;

    @BeforeEach
    void setUp() {
        limparBanco();
        transactionTemplate.executeWithoutResult(status -> {
            FluxoCalculo fluxo = new FluxoCalculo();
            fluxo.setNome(FLUXO);
            entityManager.persist(fluxo);
            idColaborador = estruturaComDoisContratos();
        });
        competenciaService.criar(FLUXO, new CompetenciaRequest(ANO, MES, null));
        motorService.criar(FLUXO, new VariavelRequest(Variavel.NOME_REMUNERACAO, TipoVariavel.CONTRATUAL,
                null, false, null));
        motorService.criar(FLUXO, new VariavelRequest("FALTAS", TipoVariavel.ENTRADA, null, false, null));
        motorService.criar(FLUXO, new VariavelRequest("SALARIO", TipoVariavel.CALCULO, TipoRubrica.PROVENTO,
                false, "#REMUNERACAO - #REMUNERACAO / 30 * #FALTAS"));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        limparBanco();
    }

    @Test
    void calculatesAfterCommitInTheBackgroundAndAuditsTheUploaderAsTheActor() {
        autenticarComo("colaborador-" + idColaborador);

        UploadResponse upload = service.registrarUpload(FLUXO, ANO, MES, TIPO, List.of(
                item("MAT-ASY-1", "0"), item("MAT-ASY-2", "3")));
        assertThat(upload.status()).isEqualTo(StatusUpload.CALCULANDO);

        assertThat(aguardarFimDoCalculo(upload.id())).isEqualTo(StatusUpload.CALCULADO);
        CompetenciaResponse competencia = competenciaService.buscar(FLUXO, ANO, MES, TIPO);
        assertThat(competencia.status()).isEqualTo(StatusCompetencia.CALCULADA);
        // 3000 + (4000 - 4000 / 30 * 3) = 3000 + 3600
        assertThat(competencia.totalBrutoCalculado()).isEqualByComparingTo("6600.00");
        assertThat(competencia.totalContratosCalculados()).isEqualTo(2);
        // Com JWT, o ator é o "sub" da conta (o mesmo das demais auditorias da requisição).
        assertThat(atoresDe("CALCULAR_UPLOAD", upload.id())).containsExactly(SUB_COLABORADOR);

        // Upload calculado é final: chamar o cálculo de novo não grava outra folha.
        service.calcularUpload(upload.id());
        assertThat(folhaPagamentoRepository.countByEntradaColaboradorUploadId(upload.id())).isEqualTo(2);
    }

    @Test
    void anErrorInOneContractDiscardsEveryPayrollAndMarksTheUploadAsFailed() {
        motorService.criar(FLUXO, new VariavelRequest("MEDIA", TipoVariavel.CALCULO, null, false, "100 / #FALTAS"));
        autenticarComo("colaborador-" + idColaborador);

        // MAT-ASY-2 calcula; MAT-ASY-1 divide por zero. Nada do cálculo pode ficar gravado.
        UploadResponse upload = service.registrarUpload(FLUXO, ANO, MES, TIPO, List.of(
                item("MAT-ASY-1", "0"), item("MAT-ASY-2", "2")));

        assertThat(aguardarFimDoCalculo(upload.id())).isEqualTo(StatusUpload.FALHO);
        assertThat(uploadRepository.findById(upload.id()).orElseThrow().getMensagemFalha()).contains("MEDIA");
        assertThat(folhaPagamentoRepository.countByEntradaColaboradorUploadId(upload.id())).isZero();
        CompetenciaResponse competencia = competenciaService.buscar(FLUXO, ANO, MES, TIPO);
        assertThat(competencia.status()).isEqualTo(StatusCompetencia.ABERTA);
        assertThat(competencia.idUploadUtilizado()).isNull();
        assertThat(atoresDe("FALHA_CALCULO_UPLOAD", upload.id())).hasSize(1);
    }

    @Test
    void resumesUploadsLeftCalculatingByARestartUsingTheUploaderAsTheActor() {
        // Upload gravado como CALCULANDO sem disparar o evento: é o estado deixado por um reinício.
        Long idUpload = transactionTemplate.execute(status -> uploadInterrompido());

        executorCalculoUpload.retomarPendentes();

        assertThat(aguardarFimDoCalculo(idUpload)).isEqualTo(StatusUpload.CALCULADO);
        assertThat(competenciaService.buscar(FLUXO, ANO, MES, TIPO).status()).isEqualTo(StatusCompetencia.CALCULADA);
        // Mesmo ator do envio: a conta (identidadeId) do responsável.
        assertThat(atoresDe("CALCULAR_UPLOAD", idUpload)).containsExactly(SUB_COLABORADOR);
    }

    // Sem controle de versão, uma gravação feita a partir de uma leitura anterior ao fechamento
    // regravava a linha inteira e a competência voltava a CALCULADA sem que ninguém a reabrisse.
    @Test
    void aStaleWriteAfterTheCompetenciaIsClosedIsRejectedAndTheCompetenciaStaysClosed() {
        autenticarComo("colaborador-" + idColaborador);
        UploadResponse upload = service.registrarUpload(FLUXO, ANO, MES, TIPO, List.of(
                item("MAT-ASY-1", "0"), item("MAT-ASY-2", "0")));
        assertThat(aguardarFimDoCalculo(upload.id())).isEqualTo(StatusUpload.CALCULADO);

        StatusCompetenciaFluxoCalculo leituraAntiga = competenciaService.buscarStatus(FLUXO, ANO, MES, TIPO);
        competenciaService.alterarStatus(FLUXO, ANO, MES, TIPO, StatusCompetencia.FECHADA, null);
        leituraAntiga.setTotalBrutoCalculado(BigDecimal.ONE);

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(
                status -> statusRepository.save(leituraAntiga)))
                .isInstanceOf(org.springframework.dao.OptimisticLockingFailureException.class);
        CompetenciaResponse competencia = competenciaService.buscar(FLUXO, ANO, MES, TIPO);
        assertThat(competencia.status()).isEqualTo(StatusCompetencia.FECHADA);
        assertThat(competencia.totalBrutoCalculado()).isEqualByComparingTo("7000.00");
    }

    private StatusUpload aguardarFimDoCalculo(Long idUpload) {
        long limite = System.currentTimeMillis() + 20_000;
        StatusUpload status = StatusUpload.CALCULANDO;
        while (status == StatusUpload.CALCULANDO && System.currentTimeMillis() < limite) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException excecao) {
                Thread.currentThread().interrupt();
                break;
            }
            status = uploadRepository.findById(idUpload).orElseThrow().getStatus();
        }
        return status;
    }

    private List<String> atoresDe(String acao, Long idUpload) {
        return eventoAuditoriaRepository.findAll().stream()
                .filter(evento -> evento.getAcao().equals(acao) && evento.getEntidadeId().equals(idUpload))
                .map(EventoAuditoria::getAtorId)
                .toList();
    }

    private Long uploadInterrompido() {
        StatusCompetenciaFluxoCalculo status = competenciaService.buscarStatus(FLUXO, ANO, MES, TIPO);
        Variavel faltas = variavelRepository.findAtivasPorFluxo(FLUXO).stream()
                .filter(variavel -> variavel.getNome().equals("FALTAS")).findFirst().orElseThrow();
        Upload upload = new Upload();
        upload.setHorario(OffsetDateTime.now());
        upload.setColaboradorResponsavel(entityManager.find(Colaborador.class, idColaborador));
        upload.setStatusCompetenciaFluxoCalculo(status);
        for (String matricula : List.of("MAT-ASY-1", "MAT-ASY-2")) {
            EntradaColaborador entradaColaborador = new EntradaColaborador();
            entradaColaborador.setUpload(upload);
            entradaColaborador.setContrato(entityManager
                    .createQuery("select c from ContratoTrabalho c where c.matricula = :m", ContratoTrabalho.class)
                    .setParameter("m", matricula).getSingleResult());
            Entrada entrada = new Entrada();
            entrada.setEntradaColaborador(entradaColaborador);
            entrada.setVariavel(faltas);
            entrada.setValor(BigDecimal.ZERO);
            entradaColaborador.getEntradas().add(entrada);
            upload.getEntradasColaborador().add(entradaColaborador);
        }
        upload = uploadRepository.save(upload);
        status.selecionarNovoUpload(upload);
        return upload.getId();
    }

    private static EntradaColaboradorRequest item(String matricula, String faltas) {
        return new EntradaColaboradorRequest(matricula, Map.of("FALTAS", new BigDecimal(faltas)));
    }

    // Login por JWT da conta vinculada ao colaborador do teste.
    private static void autenticarComo(String username) {
        Jwt jwt = new Jwt("token", Instant.now(), Instant.now().plusSeconds(300), Map.of("alg", "RS256"),
                Map.of("sub", SUB_COLABORADOR, "preferred_username", username));
        var contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        SecurityContextHolder.setContext(contexto);
    }

    private void limparBanco() {
        List<String> tabelas = jdbcTemplate.queryForList(
                "select tablename from pg_tables where schemaname = 'public'", String.class);
        if (!tabelas.isEmpty()) {
            jdbcTemplate.execute("truncate table " + String.join(", ", tabelas) + " restart identity cascade");
        }
    }

    private Long estruturaComDoisContratos() {
        Empresa empresa = new Empresa();
        empresa.setRazaoSocial("Empresa Assíncrona Ltda.");
        empresa.setCnpjPrincipal("11222333000181");
        empresa.setEnquadramentoTributario("LUCRO_PRESUMIDO");
        empresa.setAliquotaRat(new BigDecimal("2.00"));
        empresa.setFatorFap(new BigDecimal("1.0000"));
        entityManager.persist(empresa);

        Estabelecimento estabelecimento = new Estabelecimento();
        estabelecimento.setNomeEstabelecimento("Matriz");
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
        cargo.setPisoSalarial(new BigDecimal("2000.00"));
        cargo.setTetoSalarial(new BigDecimal("6000.00"));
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
        colaborador.vincularIdentidade(SUB_COLABORADOR);
        entityManager.persist(colaborador);

        String[][] contratos = {{"MAT-ASY-1", "3000.00"}, {"MAT-ASY-2", "4000.00"}};
        for (String[] dados : contratos) {
            ContratoTrabalho contrato = new ContratoTrabalho();
            contrato.setMatricula(dados[0]);
            contrato.setTipoContrato(TipoContrato.CLT_PRAZO_INDETERMINADO);
            contrato.setDataAdmissao(LocalDate.of(2030, 1, 2));
            contrato.setRemuneracaoAtual(new BigDecimal(dados[1]));
            contrato.setStatus(StatusContrato.ATIVO);
            contrato.setClausulaAssecuratoria(false);
            contrato.setColaborador(colaborador);
            contrato.setCargo(cargo);
            contrato.setDepartamento(departamento);
            contrato.setJornadaTrabalho(jornada);
            entityManager.persist(contrato);
        }
        return colaborador.getId();
    }
}
