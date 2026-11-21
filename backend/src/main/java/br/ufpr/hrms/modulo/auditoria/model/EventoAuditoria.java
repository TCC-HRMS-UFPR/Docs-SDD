package br.ufpr.hrms.modulo.auditoria.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "eventos_auditoria")
public class EventoAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ocorrido_em", nullable = false)
    private Instant ocorridoEm;

    @Column(name = "ator_id", nullable = false, length = 255)
    private String atorId;

    @Column(nullable = false, length = 80)
    private String acao;

    @Column(nullable = false, length = 80)
    private String entidade;

    @Column(name = "entidade_id", nullable = false)
    private Long entidadeId;

    // Texto livre do ator quando a operação exige motivo (ex.: justificativa da reabertura da folha).
    @Column(length = 500)
    private String detalhe;

    public EventoAuditoria(Instant ocorridoEm, String atorId, String acao, String entidade, Long entidadeId) {
        this.ocorridoEm = ocorridoEm;
        this.atorId = atorId;
        this.acao = acao;
        this.entidade = entidade;
        this.entidadeId = entidadeId;
    }

    public EventoAuditoria(
            Instant ocorridoEm, String atorId, String acao, String entidade, Long entidadeId, String detalhe
    ) {
        this(ocorridoEm, atorId, acao, entidade, entidadeId);
        this.detalhe = detalhe;
    }
}
