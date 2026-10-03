package br.ufpr.hrms.modulo.colaboradores.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Revisão imutável dos dados pessoais, separada do evento de auditoria genérico. */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "historicos_cadastrais_colaborador")
public class HistoricoCadastralColaborador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Colaborador colaborador;

    @Column(name = "alterado_em", nullable = false)
    private Instant alteradoEm;

    @Column(name = "alterado_por", nullable = false, length = 255)
    private String alteradoPor;

    @Lob
    @Column(name = "dados_anteriores", nullable = false)
    private String dadosAnteriores;

    @Lob
    @Column(name = "dados_novos", nullable = false)
    private String dadosNovos;

    public HistoricoCadastralColaborador(
            Colaborador colaborador,
            Instant alteradoEm,
            String alteradoPor,
            String dadosAnteriores,
            String dadosNovos
    ) {
        this.colaborador = colaborador;
        this.alteradoEm = alteradoEm;
        this.alteradoPor = alteradoPor;
        this.dadosAnteriores = dadosAnteriores;
        this.dadosNovos = dadosNovos;
    }
}
