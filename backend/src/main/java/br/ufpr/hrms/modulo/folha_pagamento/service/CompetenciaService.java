package br.ufpr.hrms.modulo.folha_pagamento.service;

import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.auditoria.service.AuditoriaService;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.CompetenciaRequest;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.CompetenciaResponse;
import br.ufpr.hrms.modulo.folha_pagamento.exception.ConflitoFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.exception.JustificativaInvalidaException;
import br.ufpr.hrms.modulo.folha_pagamento.model.Competencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.FluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetenciaFluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.Upload;
import br.ufpr.hrms.modulo.folha_pagamento.repository.CompetenciaRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.FluxoCalculoRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.FolhaPagamentoRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.StatusCompetenciaFluxoCalculoRepository;
import br.ufpr.hrms.modulo.folha_pagamento.repository.UploadRepository;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Métodos públicos com DTO servem os controllers; os que recebem/devolvem entidades servem
// o ProcessamentoFolhaService, na transação dele. Este service não chama outros services.
@Service
public class CompetenciaService {

    private static final String ENTIDADE_AUDITORIA = "StatusCompetenciaFluxoCalculo";
    static final int JUSTIFICATIVA_MINIMA = 20;
    static final int JUSTIFICATIVA_MAXIMA = 500;

    private final CompetenciaRepository competenciaRepository;
    private final StatusCompetenciaFluxoCalculoRepository statusRepository;
    private final FluxoCalculoRepository fluxoCalculoRepository;
    private final UploadRepository uploadRepository;
    private final FolhaPagamentoRepository folhaPagamentoRepository;
    private final AuditoriaService auditoriaService;

    public CompetenciaService(
            CompetenciaRepository competenciaRepository,
            StatusCompetenciaFluxoCalculoRepository statusRepository,
            FluxoCalculoRepository fluxoCalculoRepository,
            UploadRepository uploadRepository,
            FolhaPagamentoRepository folhaPagamentoRepository,
            AuditoriaService auditoriaService
    ) {
        this.competenciaRepository = competenciaRepository;
        this.statusRepository = statusRepository;
        this.fluxoCalculoRepository = fluxoCalculoRepository;
        this.uploadRepository = uploadRepository;
        this.folhaPagamentoRepository = folhaPagamentoRepository;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public List<CompetenciaResponse> listar(String nomeFluxo) {
        buscarFluxo(nomeFluxo);
        return statusRepository.findAllByFluxoCalculoNome(nomeFluxo).stream()
                .sorted(Comparator.comparing((StatusCompetenciaFluxoCalculo status) -> status.getCompetencia().getAno())
                        .thenComparing(status -> status.getCompetencia().getMes())
                        .thenComparing(status -> status.getCompetencia().getTipo())
                        .reversed())
                .map(CompetenciaResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public CompetenciaResponse buscar(String nomeFluxo, Integer ano, Mes mes, TipoCompetencia tipo) {
        return CompetenciaResponse.de(buscarStatus(nomeFluxo, ano, mes, tipo));
    }

    // A competência é única entre fluxos; cria-se um status ABERTA para cada fluxo habilitado.
    @Transactional
    public CompetenciaResponse criar(String nomeFluxo, CompetenciaRequest request) {
        FluxoCalculo fluxoSolicitado = buscarFluxo(nomeFluxo);
        if (!Boolean.TRUE.equals(fluxoSolicitado.getFlagHabilitado())) {
            throw new ConflitoFolhaPagamentoException("O fluxo " + nomeFluxo + " está desabilitado.");
        }
        TipoCompetencia tipo = request.tipo() == null ? TipoCompetencia.ORDINARIA : request.tipo();
        if (competenciaRepository.existsByAnoAndMesAndTipo(request.ano(), request.mes(), tipo)) {
            throw new ConflitoFolhaPagamentoException("A competência " + request.mes() + "/" + request.ano()
                    + " (" + tipo + ") já existe.");
        }
        Competencia competencia = new Competencia();
        competencia.setAno(request.ano());
        competencia.setMes(request.mes());
        competencia.setTipo(tipo);
        competencia = competenciaRepository.save(competencia);

        StatusCompetenciaFluxoCalculo statusSolicitado = null;
        for (FluxoCalculo fluxo : fluxoCalculoRepository.findAllByFlagHabilitadoTrue()) {
            StatusCompetenciaFluxoCalculo status = statusRepository.save(
                    new StatusCompetenciaFluxoCalculo(competencia, fluxo));
            if (fluxo.getNome().equals(nomeFluxo)) {
                statusSolicitado = status;
            }
        }
        auditoriaService.registrar("CRIAR_COMPETENCIA", "Competencia", competencia.getId());
        return CompetenciaResponse.de(statusSolicitado);
    }

    // Só sem uploads em nenhum fluxo; os status associados vão junto.
    @Transactional
    public void excluir(String nomeFluxo, Integer ano, Mes mes, TipoCompetencia tipo) {
        Competencia competencia = buscarStatus(nomeFluxo, ano, mes, tipo).getCompetencia();
        if (uploadRepository.existsByStatusCompetenciaFluxoCalculoCompetenciaId(competencia.getId())) {
            throw new ConflitoFolhaPagamentoException("Não é possível excluir uma competência com uploads.");
        }
        statusRepository.deleteAll(statusRepository.findAllByCompetenciaId(competencia.getId()));
        competenciaRepository.delete(competencia);
        auditoriaService.registrar("EXCLUIR_COMPETENCIA", "Competencia", competencia.getId());
    }

    @Transactional
    public CompetenciaResponse fechar(String nomeFluxo, Integer ano, Mes mes, TipoCompetencia tipo) {
        return transicionar(nomeFluxo, ano, mes, tipo, StatusCompetenciaFluxoCalculo::fechar, "FECHAR_COMPETENCIA");
    }

    // RF030: reabrir exige justificativa (20 a 500 caracteres), gravada no evento de auditoria.
    @Transactional
    public CompetenciaResponse reabrir(
            String nomeFluxo, Integer ano, Mes mes, TipoCompetencia tipo, String justificativa
    ) {
        String texto = justificativa == null ? "" : justificativa.strip();
        if (texto.length() < JUSTIFICATIVA_MINIMA || texto.length() > JUSTIFICATIVA_MAXIMA) {
            throw new JustificativaInvalidaException("Informe a justificativa da reabertura, com "
                    + JUSTIFICATIVA_MINIMA + " a " + JUSTIFICATIVA_MAXIMA + " caracteres.");
        }
        StatusCompetenciaFluxoCalculo status = buscarStatus(nomeFluxo, ano, mes, tipo);
        status.reabrir();
        auditoriaService.registrar("REABRIR_COMPETENCIA", ENTIDADE_AUDITORIA, status.getId(), texto);
        return CompetenciaResponse.de(status);
    }

    @Transactional
    public CompetenciaResponse publicar(String nomeFluxo, Integer ano, Mes mes, TipoCompetencia tipo) {
        return transicionar(nomeFluxo, ano, mes, tipo, StatusCompetenciaFluxoCalculo::publicar, "PUBLICAR_COMPETENCIA");
    }

    @Transactional
    public CompetenciaResponse despublicar(String nomeFluxo, Integer ano, Mes mes, TipoCompetencia tipo) {
        return transicionar(nomeFluxo, ano, mes, tipo,
                StatusCompetenciaFluxoCalculo::despublicar, "DESPUBLICAR_COMPETENCIA");
    }

    // PATCH de status: a transição sai do par (atual, desejado). Voltar a ABERTA não é manual.
    @Transactional
    public CompetenciaResponse alterarStatus(
            String nomeFluxo, Integer ano, Mes mes, TipoCompetencia tipo, StatusCompetencia desejado,
            String justificativa
    ) {
        StatusCompetencia atual = buscarStatus(nomeFluxo, ano, mes, tipo).getStatus();
        return switch (desejado) {
            case FECHADA -> atual == StatusCompetencia.PUBLICADA
                    ? despublicar(nomeFluxo, ano, mes, tipo)
                    : fechar(nomeFluxo, ano, mes, tipo);
            case CALCULADA -> reabrir(nomeFluxo, ano, mes, tipo, justificativa);
            case PUBLICADA -> publicar(nomeFluxo, ano, mes, tipo);
            case ABERTA -> throw new ConflitoFolhaPagamentoException(
                    "A competência só volta a ABERTA quando o upload selecionado falha.");
        };
    }

    // Escolha manual de um upload CALCULADO; totais recalculados a partir das folhas dele.
    @Transactional
    public CompetenciaResponse selecionarUpload(
            String nomeFluxo, Integer ano, Mes mes, TipoCompetencia tipo, Long idUpload
    ) {
        StatusCompetenciaFluxoCalculo status = buscarStatus(nomeFluxo, ano, mes, tipo);
        Upload upload = uploadRepository.findById(idUpload)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Upload"));
        status.selecionarUploadCalculado(upload, totalBruto(upload), totalContratos(upload));
        auditoriaService.registrar("SELECIONAR_UPLOAD", ENTIDADE_AUDITORIA, status.getId());
        return CompetenciaResponse.de(status);
    }

    // --- Uso por outros services (entidades, na transação do chamador) ---

    public StatusCompetenciaFluxoCalculo buscarStatus(String nomeFluxo, Integer ano, Mes mes, TipoCompetencia tipo) {
        buscarFluxo(nomeFluxo);
        return statusRepository
                .findByFluxoCalculoNomeAndCompetenciaAnoAndCompetenciaMesAndCompetenciaTipo(nomeFluxo, ano, mes, tipo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Competência"));
    }

    public void registrarCalculoConcluido(Upload upload) {
        upload.getStatusCompetenciaFluxoCalculo()
                .registrarCalculoConcluido(upload, totalBruto(upload), totalContratos(upload));
    }

    public void registrarFalha(Upload upload) {
        upload.getStatusCompetenciaFluxoCalculo().registrarFalha(upload);
    }

    private CompetenciaResponse transicionar(
            String nomeFluxo, Integer ano, Mes mes, TipoCompetencia tipo,
            Consumer<StatusCompetenciaFluxoCalculo> transicao, String acaoAuditoria
    ) {
        StatusCompetenciaFluxoCalculo status = buscarStatus(nomeFluxo, ano, mes, tipo);
        transicao.accept(status);
        auditoriaService.registrar(acaoAuditoria, ENTIDADE_AUDITORIA, status.getId());
        return CompetenciaResponse.de(status);
    }

    private FluxoCalculo buscarFluxo(String nomeFluxo) {
        return fluxoCalculoRepository.findById(nomeFluxo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Fluxo de cálculo"));
    }

    private BigDecimal totalBruto(Upload upload) {
        BigDecimal total = folhaPagamentoRepository.somarProventosPorUploadId(upload.getId());
        return total == null ? BigDecimal.ZERO : total;
    }

    private int totalContratos(Upload upload) {
        return Math.toIntExact(folhaPagamentoRepository.countByEntradaColaboradorUploadId(upload.getId()));
    }
}
