package br.ufpr.hrms.modulo.folha_pagamento.DTO;

import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetencia;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Status desejado; o servidor escolhe a transição (fechar, reabrir, publicar ou despublicar).
// A justificativa só é usada, e então obrigatória, na reabertura (FECHADA -> CALCULADA).
public record AlterarStatusCompetenciaRequest(
        @NotNull(message = "O status é obrigatório")
        StatusCompetencia status,

        @Size(max = 500, message = "A justificativa deve ter no máximo 500 caracteres")
        String justificativa
) {
}
