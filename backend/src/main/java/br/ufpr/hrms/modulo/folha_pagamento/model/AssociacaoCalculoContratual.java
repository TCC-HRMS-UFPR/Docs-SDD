package br.ufpr.hrms.modulo.folha_pagamento.model;

import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Só a associação, sem valor: habilita um CALCULO_CONTRATUAL para o contrato.
@Getter
@Setter
@NoArgsConstructor
@Entity
// (contrato, cálculo) único entre as ativas, por índice parcial criado em IndicesParciaisFolhaPagamento.
@Table(name = "associacao_calculo_contratual")
public class AssociacaoCalculoContratual {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_contrato", nullable = false)
    private ContratoTrabalho contrato;

    // Deve ser do tipo CALCULO_CONTRATUAL (validado no service).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_calculo", nullable = false)
    private Calculo calculo;

    // Exclusão lógica: null = ativa; excluída junto com o cálculo.
    private OffsetDateTime horaExclusao;
}
