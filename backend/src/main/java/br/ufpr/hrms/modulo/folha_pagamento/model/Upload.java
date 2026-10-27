package br.ufpr.hrms.modulo.folha_pagamento.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "upload")
public class Upload {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // REVISAR: descomentar quando a modelagem de Colaborador for confirmada.
    // Nome distinto de id_colaborador (dono das entradas em EntradaColaborador).
    //@ManyToOne(fetch = FetchType.LAZY, optional = false)
    //@JoinColumn(name = "id_colaborador_responsavel", nullable = false)
    //private Colaborador colaboradorResponsavel;

    // OffsetDateTime: a API trafega ISO 8601 com offset (UTC-3).
    @Column(nullable = false)
    private OffsetDateTime horario;

    // Competência e fluxo vêm pela classe associativa.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_status_competencia_fluxo_calculo", nullable = false)
    private StatusCompetenciaFluxoCalculo statusCompetenciaFluxoCalculo;

    // Cascade: entradas do upload são salvas/removidas junto com ele.
    @OneToMany(mappedBy = "upload", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<EntradaColaborador> entradasColaborador = new ArrayList<>();
}
