package br.ufpr.hrms.modulo.colaboradores.DTO;

import jakarta.validation.constraints.NotNull;

// Habilita um cálculo CALCULO_CONTRATUAL da folha para o contrato (sem valor).
public record AssociacaoCalculoContratualRequest(
        @NotNull(message = "O cálculo é obrigatório")
        Long idCalculo
) {}
