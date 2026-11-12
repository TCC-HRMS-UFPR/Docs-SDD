package br.ufpr.hrms.modulo.folha_pagamento.model;

import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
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
        name = "entrada_colaborador",
        // Por contrato, não por colaborador: um colaborador pode ter mais de um contrato no mesmo upload.
        uniqueConstraints = @UniqueConstraint(
                name = "uk_entrada_colaborador_upload_contrato",
                columnNames = {"id_upload", "id_contrato"}
        )
)
public class EntradaColaborador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_upload", nullable = false)
    private Upload upload;

    // Só o contrato: o colaborador é obtido por contrato.colaborador.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_contrato", nullable = false)
    private ContratoTrabalho contrato;

    @OneToMany(mappedBy = "entradaColaborador", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<Entrada> entradas = new ArrayList<>();
}
