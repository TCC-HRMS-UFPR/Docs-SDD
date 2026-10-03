package br.ufpr.hrms.modulo.documentos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Pendência técnica para apagar um objeto privado que sobreviveu ao rollback da
 * transação que criaria seus metadados. A chave é opaca e não contém PII.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "compensacoes_documentos_pendentes",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_compensacoes_documentos_pendentes_chave",
                columnNames = "chave_armazenamento"
        )
)
public class CompensacaoDocumentoPendente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "chave_armazenamento", nullable = false, length = 512)
    private String chaveArmazenamento;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    @Column(name = "ultima_tentativa_em", nullable = false)
    private Instant ultimaTentativaEm;

    @Column(nullable = false)
    private int tentativas;

    public CompensacaoDocumentoPendente(String chaveArmazenamento, Instant criadaEm) {
        this.chaveArmazenamento = chaveArmazenamento;
        this.criadaEm = criadaEm;
        this.ultimaTentativaEm = criadaEm;
        this.tentativas = 0;
    }

    public void registrarTentativa(Instant instante) {
        this.ultimaTentativaEm = instante;
        this.tentativas++;
    }
}
