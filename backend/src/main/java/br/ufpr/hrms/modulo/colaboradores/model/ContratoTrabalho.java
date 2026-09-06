package br.ufpr.hrms.modulo.colaboradores.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "contratos_trabalho")
public class ContratoTrabalho {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String matricula;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TipoContrato tipoContrato;

    @Column(nullable = false)
    private LocalDate dataAdmissao;

    private LocalDate dataTerminoPrevista;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal remuneracaoAtual;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusContrato status;

    @Column(nullable = false)
    private Boolean clausulaAssecuratoria = false;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Colaborador colaborador;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Cargo cargo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Departamento departamento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private JornadaTrabalho jornadaTrabalho;

    @OneToMany(mappedBy = "contrato")
    private final List<AlteracaoContratual> alteracoes = new ArrayList<>();
}
