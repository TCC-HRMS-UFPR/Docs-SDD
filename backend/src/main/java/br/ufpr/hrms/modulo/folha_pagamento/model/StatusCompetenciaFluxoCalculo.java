package br.ufpr.hrms.modulo.folha_pagamento.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "status_competencia_fluxo_calculo"
        // REVISAR: descomentar junto com fluxoCalculo; substitui a PK composta do diagrama.
        // Hibernate falha ao gerar o schema se a coluna da constraint não existir.
        //, uniqueConstraints = @UniqueConstraint(
        //        name = "uk_status_competencia_fluxo_calculo",
        //        columnNames = {"id_competencia", "nome_fluxo_calculo"}
        //)
)
public class StatusCompetenciaFluxoCalculo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_competencia", nullable = false)
    private Competencia competencia;

    // REVISAR: descomentar quando a entidade FluxoCalculo existir.
    //@ManyToOne(fetch = FetchType.LAZY, optional = false)
    //@JoinColumn(name = "nome_fluxo_calculo", nullable = false)
    //private FluxoCalculo fluxoCalculo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusCompetencia status;

    // Nullable: FK circular com Upload (salva-se o status antes do 1º upload).
    // Deve pertencer a uploadsRealizados (validado no service).
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_upload_utilizado")
    private Upload uploadUtilizado;

    // Sem cascade: Upload é persistido pelo próprio repository.
    @OneToMany(mappedBy = "statusCompetenciaFluxoCalculo")
    private final List<Upload> uploadsRealizados = new ArrayList<>();

    @Column(precision = 19, scale = 2)
    private BigDecimal totalBrutoCalculado;

    private Integer totalContratosCalculados;
}
