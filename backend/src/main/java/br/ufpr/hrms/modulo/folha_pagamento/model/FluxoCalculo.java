package br.ufpr.hrms.modulo.folha_pagamento.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "fluxo_calculo")
public class FluxoCalculo {

    // PK natural, como no diagrama; carregado pela rotina de seed (só "folha de pagamento" por ora).
    @Id
    @Column(length = 100)
    private String nome;

    @Column(nullable = false)
    private Boolean flagHabilitado = true;

    @OneToMany(mappedBy = "fluxoCalculo")
    private final List<Variavel> variaveis = new ArrayList<>();

    @OneToMany(mappedBy = "fluxoCalculo")
    private final List<StatusCompetenciaFluxoCalculo> statusCompetencias = new ArrayList<>();
}
