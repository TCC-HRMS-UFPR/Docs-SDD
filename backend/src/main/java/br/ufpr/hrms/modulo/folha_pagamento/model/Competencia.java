package br.ufpr.hrms.modulo.folha_pagamento.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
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
        name = "competencia",
        // Substitui a PK composta do diagrama; tipo entra para permitir 13º no mesmo mês.
        uniqueConstraints = @UniqueConstraint(
                name = "uk_competencia_ano_mes_tipo",
                columnNames = {"ano", "mes", "tipo"}
        )
)
public class Competencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // nullable = false: NULL escaparia da unique constraint no PostgreSQL.
    @Column(nullable = false)
    private Integer ano;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Mes mes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoCompetencia tipo;

    @OneToMany(mappedBy = "competencia")
    private final List<StatusCompetenciaFluxoCalculo> statusFluxos = new ArrayList<>();
}
