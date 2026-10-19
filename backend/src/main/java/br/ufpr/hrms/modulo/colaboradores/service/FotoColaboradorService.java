package br.ufpr.hrms.modulo.colaboradores.service;

import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.auditoria.service.AuditoriaService;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import br.ufpr.hrms.modulo.documentos.exception.ArmazenamentoDocumentosIndisponivelException;
import br.ufpr.hrms.modulo.documentos.service.CompensacaoDocumentoService;
import br.ufpr.hrms.modulo.documentos.storage.ArmazenamentoDocumento;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FotoColaboradorService {
    private static final int LIMITE_BYTES = 2 * 1024 * 1024;
    private static final Semaphore PROCESSAMENTO = new Semaphore(2);
    private static final Logger LOGGER = LoggerFactory.getLogger(FotoColaboradorService.class);

    private final ColaboradorRepository colaboradores;
    private final ArmazenamentoDocumento armazenamento;
    private final CompensacaoDocumentoService compensacao;
    private final AuditoriaService auditoria;

    public FotoColaboradorService(ColaboradorRepository colaboradores, ArmazenamentoDocumento armazenamento,
                                  CompensacaoDocumentoService compensacao, AuditoriaService auditoria) {
        this.colaboradores = colaboradores;
        this.armazenamento = armazenamento;
        this.compensacao = compensacao;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public byte[] obter(Long id, String versao) {
        var colaborador = ativo(colaboradores.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Colaborador")));
        if (colaborador.getFotoVersao() == null) return null;
        if (versao != null && !versao.equals(colaborador.getFotoVersao())) {
            throw new ResponseStatusException(HttpStatus.PRECONDITION_FAILED, "A foto foi alterada.");
        }
        try (var conteudo = armazenamento.obter(colaborador.getFotoChaveArmazenamento())) {
            byte[] bytes = conteudo.readNBytes(LIMITE_BYTES + 1);
            if (bytes.length != colaborador.getFotoTamanhoBytes() || bytes.length > LIMITE_BYTES) {
                throw new ArmazenamentoDocumentosIndisponivelException();
            }
            return bytes;
        } catch (IOException exception) {
            throw new ArmazenamentoDocumentosIndisponivelException(exception);
        }
    }

    @Transactional
    public FotoAtual enviar(Long id, MultipartFile arquivo, String versaoEsperada) {
        byte[] imagem = normalizar(arquivo);
        String checksum = checksum(imagem);
        var colaborador = ativo(colaboradores.findByIdForUpdate(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Colaborador")));
        conferirVersao(colaborador, versaoEsperada);
        if (checksum.equals(colaborador.getFotoChecksum())) return new FotoAtual(colaborador.getFotoVersao());

        String versao = UUID.randomUUID().toString();
        String chave = "fotos/" + UUID.randomUUID();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    try {
                        compensacao.compensar(chave);
                    } catch (RuntimeException exception) {
                        LOGGER.error("Falha ao registrar compensação de foto após rollback ({}).",
                                exception.getClass().getSimpleName());
                    }
                }
            }
        });
        armazenamento.armazenar(chave, "image/png", imagem.length, new ByteArrayInputStream(imagem));
        if (colaborador.getFotoChaveArmazenamento() != null) {
            compensacao.enfileirarNaTransacao(colaborador.getFotoChaveArmazenamento());
        }
        colaborador.atualizarFoto(chave, checksum, (long) imagem.length, versao);
        auditoria.registrar("FOTO_COLABORADOR_ATUALIZADA", "COLABORADOR", id);
        return new FotoAtual(versao);
    }

    @Transactional
    public void remover(Long id, String versaoEsperada) {
        var colaborador = ativo(colaboradores.findByIdForUpdate(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Colaborador")));
        if (colaborador.getFotoVersao() == null) return;
        conferirVersao(colaborador, versaoEsperada);
        try (var conteudo = armazenamento.obter(colaborador.getFotoChaveArmazenamento())) {
            conteudo.readNBytes(1);
        } catch (IOException exception) {
            throw new ArmazenamentoDocumentosIndisponivelException(exception);
        }
        compensacao.enfileirarNaTransacao(colaborador.getFotoChaveArmazenamento());
        colaborador.atualizarFoto(null, null, null, null);
        auditoria.registrar("FOTO_COLABORADOR_REMOVIDA", "COLABORADOR", id);
    }

    private Colaborador ativo(Colaborador colaborador) {
        if (colaborador.getStatus() != StatusColaborador.ATIVO) {
            throw new RecursoNaoEncontradoException("Colaborador ativo");
        }
        return colaborador;
    }

    private void conferirVersao(Colaborador colaborador, String esperada) {
        String atual = Objects.requireNonNullElse(colaborador.getFotoVersao(), "0");
        if (!("\"" + atual + "\"").equals(esperada)) {
            throw new ResponseStatusException(HttpStatus.PRECONDITION_FAILED,
                    "A foto foi alterada. Atualize o colaborador antes de tentar novamente.");
        }
    }

    private byte[] normalizar(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) throw invalida("Selecione uma foto JPEG ou PNG.");
        if (arquivo.getSize() > LIMITE_BYTES) throw invalida("A foto deve ter no máximo 2 MiB.");
        if (!PROCESSAMENTO.tryAcquire()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "O processamento de fotos está ocupado. Tente novamente.");
        }
        try (var entrada = arquivo.getInputStream()) {
            byte[] bytes = entrada.readNBytes(LIMITE_BYTES + 1);
            if (bytes.length > LIMITE_BYTES) throw invalida("A foto deve ter no máximo 2 MiB.");
            try (var conteudo = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
                var leitores = ImageIO.getImageReaders(conteudo);
                if (!leitores.hasNext()) throw invalida("Envie uma imagem JPEG ou PNG válida.");
                var leitor = leitores.next();
                try {
                    String formato = leitor.getFormatName().toLowerCase(Locale.ROOT);
                    if (!formato.equals("jpeg") && !formato.equals("png")) {
                        throw invalida("Envie uma imagem JPEG ou PNG válida.");
                    }
                    leitor.setInput(conteudo, true, true);
                    int largura = leitor.getWidth(0), altura = leitor.getHeight(0);
                    if (largura < 1 || altura < 1 || largura > 4096 || altura > 4096
                            || (long) largura * altura > 16_000_000) {
                        throw invalida("A foto deve ter até 4096 px por lado e 16 milhões de pixels.");
                    }
                    var aviso = new AtomicBoolean();
                    leitor.addIIOReadWarningListener((origem, mensagem) -> aviso.set(true));
                    var parametros = leitor.getDefaultReadParam();
                    int amostragem = Math.max(1, (int) Math.ceil(Math.max(largura, altura) / 512.0));
                    parametros.setSourceSubsampling(amostragem, amostragem, 0, 0);
                    BufferedImage original = leitor.read(0, parametros);
                    if (original == null || aviso.get()) throw invalida("A imagem está incompleta ou inválida.");
                    double escala = Math.min(1, 512.0 / Math.max(original.getWidth(), original.getHeight()));
                    var normalizada = new BufferedImage(Math.max(1, (int) (original.getWidth() * escala)),
                            Math.max(1, (int) (original.getHeight() * escala)), BufferedImage.TYPE_INT_ARGB);
                    var grafico = normalizada.createGraphics();
                    try {
                        grafico.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                        grafico.drawImage(original, 0, 0, normalizada.getWidth(), normalizada.getHeight(), null);
                    } finally {
                        grafico.dispose();
                        original.flush();
                    }
                    var saida = new ByteArrayOutputStream();
                    if (!ImageIO.write(normalizada, "png", saida)) throw new IllegalStateException("PNG indisponível.");
                    return saida.toByteArray();
                } finally {
                    leitor.dispose();
                }
            }
        } catch (IOException | IllegalArgumentException exception) {
            throw invalida("Não foi possível ler a imagem. Envie um JPEG ou PNG válido.");
        } finally {
            PROCESSAMENTO.release();
        }
    }

    private ResponseStatusException invalida(String mensagem) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mensagem);
    }

    private String checksum(byte[] imagem) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(imagem));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 indisponível.", exception);
        }
    }

    public record FotoAtual(String versao) {}
}
