package br.ufpr.hrms.modulo.folha_pagamento.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "entrada",
        // Substitui a PK composta do diagrama.
        uniqueConstraints = @UniqueConstraint(
                name = "uk_entrada_entrada_colaborador_variavel",
                columnNames = {"id_entrada_colaborador", "id_variavel"}
        )
)
public class Entrada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_entrada_colaborador", nullable = false)
    private EntradaColaborador entradaColaborador;

    // Deve ser do tipo ENTRADA (validado no service).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_variavel", nullable = false)
    private Variavel variavel;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal valor;
}
