package br.ufpr.hrms.modulo.folha_pagamento.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "variavel")
public class Variavel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(nullable = false)
    private Boolean flagRubrica = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoVariavel tipo;

    @Column(nullable = false)
    private Boolean flagObrigatoria = false;

    // REVISAR: descomentar quando a entidade FluxoCalculo existir.
    //@ManyToOne(fetch = FetchType.LAZY, optional = false)
    //@JoinColumn(name = "fluxo_calculo", nullable = false)
    //private FluxoCalculo fluxoCalculo;

    public boolean ehRubrica() {
        return Boolean.TRUE.equals(flagRubrica);
    }

    // Regra do diagrama: só ENTRADA alterna a obrigatoriedade.
    public void switchFlagObrigatoria() {
        if (tipo != TipoVariavel.ENTRADA) {
            throw new IllegalStateException("Somente variáveis do tipo ENTRADA podem alternar a obrigatoriedade.");
        }
        flagObrigatoria = !Boolean.TRUE.equals(flagObrigatoria);
    }
}
