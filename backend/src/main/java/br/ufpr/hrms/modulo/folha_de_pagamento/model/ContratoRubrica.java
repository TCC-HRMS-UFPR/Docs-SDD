package br.ufpr.hrms.modulo.folha_de_pagamento.model;

import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "contratos_rubricas")
public class ContratoRubrica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private ContratoTrabalho contrato;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Rubrica rubrica;

    @Column(nullable = false)
    private LocalDate inicioVigencia;

    private LocalDate fimVigencia;

    @Column(precision = 19, scale = 2)
    private BigDecimal valorAplicado;
}
