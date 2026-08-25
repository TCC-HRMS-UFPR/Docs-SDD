package br.ufpr.hrms.modulo.folha_de_pagamento.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "rubricas")
public class Rubrica {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String codigoESocial;

    @Column(nullable = false)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoRubrica tipo;

    private Boolean incideInss = false;
    private Boolean incideFgts = false;
    private Boolean incideIrrf = false;

    private Boolean ativo = true;

}