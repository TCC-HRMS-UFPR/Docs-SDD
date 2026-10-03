package br.ufpr.hrms.modulo.documentos.service;

import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.admissao.exception.AdmissaoNaoEditavelException;
import br.ufpr.hrms.modulo.auditoria.service.AuditoriaService;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import br.ufpr.hrms.modulo.documentos.DTO.DocumentoAdmissaoResponse;
import br.ufpr.hrms.modulo.documentos.exception.DocumentoAdmissaoInvalidoException;
import br.ufpr.hrms.modulo.documentos.model.DocumentoAdmissao;
import br.ufpr.hrms.modulo.documentos.model.TipoDocumentoAdmissao;
import br.ufpr.hrms.modulo.documentos.repository.DocumentoAdmissaoRepository;
import br.ufpr.hrms.modulo.documentos.storage.ArmazenamentoDocumento;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

/**
 * Orquestra anexos de admissão: o binário é privado no R2 e o banco mantém a
 * trilha de auditoria e os metadados necessários para encontrá-lo.
 */
@Service
public class DocumentoAdmissaoService {

    static final long TAMANHO_MAXIMO_BYTES = 10L * 1024 * 1024;
    private static final Logger LOGGER = LoggerFactory.getLogger(DocumentoAdmissaoService.class);

    private final ColaboradorRepository colaboradorRepository;
    private final DocumentoAdmissaoRepository documentoAdmissaoRepository;
    private final ArmazenamentoDocumento armazenamentoDocumento;
    private final CompensacaoDocumentoService compensacaoDocumentoService;
    private final AuditoriaService auditoriaService;
    private final Clock clock;

    public DocumentoAdmissaoService(
            ColaboradorRepository colaboradorRepository,
            DocumentoAdmissaoRepository documentoAdmissaoRepository,
            ArmazenamentoDocumento armazenamentoDocumento,
            CompensacaoDocumentoService compensacaoDocumentoService,
            AuditoriaService auditoriaService
    ) {
        this.colaboradorRepository = colaboradorRepository;
        this.documentoAdmissaoRepository = documentoAdmissaoRepository;
        this.armazenamentoDocumento = armazenamentoDocumento;
        this.compensacaoDocumentoService = compensacaoDocumentoService;
        this.auditoriaService = auditoriaService;
        this.clock = Clock.systemUTC();
    }

    @Transactional(readOnly = true)
    public List<DocumentoAdmissaoResponse> listar(Long admissaoId) {
        buscarColaborador(admissaoId);
        return documentoAdmissaoRepository.findAllByColaboradorIdOrderByEnviadoEmDesc(admissaoId).stream()
                .map(this::paraResponse)
                .toList();
    }

    @Transactional
    public DocumentoAdmissaoResponse enviar(
            Long admissaoId,
            TipoDocumentoAdmissao tipo,
            MultipartFile arquivo
    ) {
        if (tipo == null) {
            throw new DocumentoAdmissaoInvalidoException("Informe o tipo do documento.");
        }
        String tipoConteudo = detectarTipoConteudo(arquivo);
        String nomeOriginal = nomeOriginalSeguro(arquivo.getOriginalFilename());
        String checksum = calcularChecksum(arquivo);
        Colaborador colaborador = colaboradorRepository.findByIdForUpdate(admissaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Admissão"));
        if (colaborador.getStatus() != StatusColaborador.ADMISSAO_EM_ANDAMENTO) {
            throw new AdmissaoNaoEditavelException();
        }

        String chave = "admissoes/%d/%s/%s".formatted(colaborador.getId(), tipo.name().toLowerCase(), UUID.randomUUID());

        try (InputStream conteudo = arquivo.getInputStream()) {
            armazenamentoDocumento.armazenar(chave, tipoConteudo, arquivo.getSize(), conteudo);
        } catch (IOException exception) {
            throw new DocumentoAdmissaoInvalidoException("Não foi possível ler o arquivo enviado.");
        }
        registrarCompensacaoDoObjeto(chave);

        DocumentoAdmissao documento = new DocumentoAdmissao(
                colaborador,
                tipo,
                nomeOriginal,
                tipoConteudo,
                arquivo.getSize(),
                checksum,
                chave,
                Instant.now(clock),
                auditoriaService.identificadorAtorAtual()
        );
        DocumentoAdmissao salvo = documentoAdmissaoRepository.save(documento);
        auditoriaService.registrar("DOCUMENTO_ADMISSAO_ENVIADO", "DOCUMENTO_ADMISSAO", salvo.getId());
        return paraResponse(salvo);
    }

    @Transactional
    public DocumentoParaDownload baixar(Long admissaoId, Long documentoId) {
        buscarColaborador(admissaoId);
        DocumentoAdmissao documento = documentoAdmissaoRepository.findByIdAndColaboradorId(documentoId, admissaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Documento da admissão"));
        InputStream conteudo = armazenamentoDocumento.obter(documento.getChaveArmazenamento());
        auditoriaService.registrar("DOCUMENTO_ADMISSAO_BAIXADO", "DOCUMENTO_ADMISSAO", documento.getId());
        return new DocumentoParaDownload(
                documento.getNomeOriginal(),
                documento.getTipoConteudo(),
                documento.getTamanhoBytes(),
                conteudo
        );
    }

    private Colaborador buscarColaborador(Long admissaoId) {
        return colaboradorRepository.findById(admissaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Admissão"));
    }

    private String detectarTipoConteudo(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty() || arquivo.getSize() <= 0) {
            throw new DocumentoAdmissaoInvalidoException("Selecione um arquivo não vazio.");
        }
        if (arquivo.getSize() > TAMANHO_MAXIMO_BYTES) {
            throw new DocumentoAdmissaoInvalidoException("O arquivo deve ter no máximo 10 MiB.");
        }
        try (InputStream conteudo = arquivo.getInputStream()) {
            byte[] cabecalho = conteudo.readNBytes(8);
            if (comecaCom(cabecalho, new byte[]{'%', 'P', 'D', 'F', '-'})) {
                return "application/pdf";
            }
            if (comecaCom(cabecalho, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF})) {
                return "image/jpeg";
            }
            if (comecaCom(cabecalho, new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', (byte) 0x1A, '\n'})) {
                return "image/png";
            }
        } catch (IOException exception) {
            throw new DocumentoAdmissaoInvalidoException("Não foi possível validar o arquivo enviado.");
        }
        throw new DocumentoAdmissaoInvalidoException("Envie um arquivo PDF, JPEG ou PNG válido.");
    }

    private String calcularChecksum(MultipartFile arquivo) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream conteudo = arquivo.getInputStream()) {
                byte[] buffer = new byte[8192];
                for (int lidos; (lidos = conteudo.read(buffer)) != -1;) {
                    digest.update(buffer, 0, lidos);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 não está disponível na JVM.", exception);
        } catch (IOException exception) {
            throw new DocumentoAdmissaoInvalidoException("Não foi possível ler o arquivo enviado.");
        }
    }

    private String nomeOriginalSeguro(String nomeOriginal) {
        String nome = nomeOriginal == null ? "documento" : nomeOriginal.replace('\\', '/');
        nome = nome.substring(nome.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "_").trim();
        if (nome.isBlank()) {
            return "documento";
        }
        return nome.length() <= 255 ? nome : nome.substring(0, 255);
    }

    private boolean comecaCom(byte[] conteudo, byte[] assinatura) {
        if (conteudo.length < assinatura.length) {
            return false;
        }
        for (int indice = 0; indice < assinatura.length; indice++) {
            if (conteudo[indice] != assinatura[indice]) {
                return false;
            }
        }
        return true;
    }

    private void registrarCompensacaoDoObjeto(String chave) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != TransactionSynchronization.STATUS_COMMITTED) {
                    try {
                        compensacaoDocumentoService.registrar(chave);
                    } catch (RuntimeException exception) {
                        LOGGER.error(
                                "Falha ao registrar pendência de compensação de documento após rollback ({}).",
                                exception.getClass().getSimpleName()
                        );
                    }
                    try {
                        armazenamentoDocumento.remover(chave);
                        compensacaoDocumentoService.concluir(chave);
                    } catch (RuntimeException exception) {
                        // Não registra a chave, nome ou outro metadado sensível do objeto.
                        LOGGER.error(
                                "Falha ao compensar objeto de documento após rollback; a pendência será reconciliada ({}).",
                                exception.getClass().getSimpleName()
                        );
                    }
                }
            }
        });
    }

    private DocumentoAdmissaoResponse paraResponse(DocumentoAdmissao documento) {
        return new DocumentoAdmissaoResponse(
                documento.getId(),
                documento.getTipo(),
                documento.getNomeOriginal(),
                documento.getTipoConteudo(),
                documento.getTamanhoBytes(),
                documento.getEnviadoEm(),
                documento.getEnviadoPor()
        );
    }

    public record DocumentoParaDownload(
            String nomeOriginal,
            String tipoConteudo,
            long tamanhoBytes,
            InputStream conteudo
    ) {
    }
}
