package br.ufpr.hrms.modulo.folha_pagamento.model;

import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
// Substitui a PK composta do diagrama: (contrato, variável) único entre as ativas,
// por índice parcial criado em IndicesParciaisFolhaPagamento.
@Table(name = "entrada_contratual")
public class EntradaContratual {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_contrato", nullable = false)
    private ContratoTrabalho contrato;

    // Deve ser do tipo CONTRATUAL (validado no service).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_variavel", nullable = false)
    private Variavel variavel;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal valor;

    // Exclusão lógica: null = ativa; excluída junto com a variável.
    private OffsetDateTime horaExclusao;
}
