package br.ufpr.hrms.modulo.folha_pagamento.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "calculo")
public class Calculo {

    // Sem @GeneratedValue: o id é copiado da Variavel via @MapsId.
    @Id
    private Long id;

    // PK e FK ao mesmo tempo (id_variavel), como no diagrama.
    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_variavel")
    private Variavel variavel;

    @Column(nullable = false, length = 2000)
    private String expressao;

    // REVISAR: descomentar quando a entidade EtapaFluxo existir.
    //@ManyToOne(fetch = FetchType.LAZY, optional = false)
    //@JoinColumn(name = "id_etapa_fluxo", nullable = false)
    //private EtapaFluxo etapaFluxo;

    public String getNome() {
        return variavel.getNome();
    }

    public boolean ehRubrica() {
        return variavel.ehRubrica();
    }
}
