package br.ufpr.hrms.modulo.folha_de_pagamento.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "rubricas")
public class Rubrica {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 30)
    private String codigoESocial;

    @Column(nullable = false)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoRubrica tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TipoValorRubrica tipoValor;

    @Column(precision = 19, scale = 2)
    private BigDecimal valorFixo;

    @Column(precision = 7, scale = 4)
    private BigDecimal percentualSobreSalarioBase;

    @Column(length = 2000)
    private String formulaCustomizada;

    private Boolean incideInss = false;
    private Boolean incideFgts = false;
    private Boolean incideIrrf = false;

    private Boolean ativo = true;

}
