package br.ufpr.hrms.modulo.folha_pagamento.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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
@Table(
        name = "entrada_colaborador"
        // REVISAR: descomentar junto com colaborador; substitui a PK composta do diagrama.
        //, uniqueConstraints = @UniqueConstraint(
        //        name = "uk_entrada_colaborador_upload_colaborador",
        //        columnNames = {"id_upload", "id_colaborador"}
        //)
)
public class EntradaColaborador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_upload", nullable = false)
    private Upload upload;

    // REVISAR: descomentar quando a modelagem de Colaborador for confirmada.
    //@ManyToOne(fetch = FetchType.LAZY, optional = false)
    //@JoinColumn(name = "id_colaborador", nullable = false)
    //private Colaborador colaborador;

    // REVISAR: descomentar quando a modelagem de ContratoTrabalho for confirmada.
    // Deve ser um contrato do próprio colaborador (validado no service).
    //@ManyToOne(fetch = FetchType.LAZY, optional = false)
    //@JoinColumn(name = "id_contrato", nullable = false)
    //private ContratoTrabalho contrato;

    @OneToMany(mappedBy = "entradaColaborador", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<Entrada> entradas = new ArrayList<>();
}
