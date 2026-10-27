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
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "entrada_contratual"
        // REVISAR: descomentar junto com contrato; substitui a PK composta do diagrama.
        //, uniqueConstraints = @UniqueConstraint(
        //        name = "uk_entrada_contratual_contrato_variavel",
        //        columnNames = {"id_contrato", "id_variavel"}
        //)
)
public class EntradaContratual {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // REVISAR: descomentar quando a modelagem de ContratoTrabalho for confirmada.
    //@ManyToOne(fetch = FetchType.LAZY, optional = false)
    //@JoinColumn(name = "id_contrato", nullable = false)
    //private ContratoTrabalho contrato;

    // Deve ser do tipo CONTRATUAL (validado no service).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_variavel", nullable = false)
    private Variavel variavel;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal valor;
}
