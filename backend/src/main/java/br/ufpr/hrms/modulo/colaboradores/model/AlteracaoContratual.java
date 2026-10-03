package br.ufpr.hrms.modulo.colaboradores.model;

import java.math.BigDecimal;
import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "alteracoes_contratuais")
public class AlteracaoContratual {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate dataInicio;

    private LocalDate dataFim;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Cargo cargo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Departamento departamento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private JornadaTrabalho jornadaTrabalho;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TipoContrato tipoContrato;

    private LocalDate dataTerminoPrevista;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal remuneracaoAtual;

    @Column(nullable = false)
    private Boolean clausulaAssecuratoria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private MotivoAlteracaoContratual motivo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private ContratoTrabalho contrato;
}
