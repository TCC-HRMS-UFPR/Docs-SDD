package br.ufpr.hrms.modulo.documentos.model;

import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Metadados de um anexo privado; o conteúdo binário permanece exclusivamente no R2. */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "documentos_admissao",
        uniqueConstraints = @UniqueConstraint(name = "uk_documentos_admissao_chave", columnNames = "chave_armazenamento")
)
public class DocumentoAdmissao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Colaborador colaborador;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 48)
    private TipoDocumentoAdmissao tipo;

    @Column(name = "nome_original", nullable = false, length = 255)
    private String nomeOriginal;

    @Column(name = "tipo_conteudo", nullable = false, length = 100)
    private String tipoConteudo;

    @Column(name = "tamanho_bytes", nullable = false)
    private long tamanhoBytes;

    @Column(name = "checksum_sha256", nullable = false, length = 64)
    private String checksumSha256;

    @Column(name = "chave_armazenamento", nullable = false, length = 512)
    private String chaveArmazenamento;

    @Column(name = "enviado_em", nullable = false)
    private Instant enviadoEm;

    @Column(name = "enviado_por", nullable = false, length = 255)
    private String enviadoPor;

    public DocumentoAdmissao(
            Colaborador colaborador,
            TipoDocumentoAdmissao tipo,
            String nomeOriginal,
            String tipoConteudo,
            long tamanhoBytes,
            String checksumSha256,
            String chaveArmazenamento,
            Instant enviadoEm,
            String enviadoPor
    ) {
        this.colaborador = colaborador;
        this.tipo = tipo;
        this.nomeOriginal = nomeOriginal;
        this.tipoConteudo = tipoConteudo;
        this.tamanhoBytes = tamanhoBytes;
        this.checksumSha256 = checksumSha256;
        this.chaveArmazenamento = chaveArmazenamento;
        this.enviadoEm = enviadoEm;
        this.enviadoPor = enviadoPor;
    }
}
