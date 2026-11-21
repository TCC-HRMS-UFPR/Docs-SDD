package br.ufpr.hrms.modulo.folha_pagamento.DTO;

import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetencia;
import jakarta.validation.constraints.NotNull;

// Status desejado; o servidor escolhe a transição (fechar, reabrir, publicar ou despublicar).
public record AlterarStatusCompetenciaRequest(
        @NotNull(message = "O status é obrigatório")
        StatusCompetencia status
) {
}
