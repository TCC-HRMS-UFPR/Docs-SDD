package br.ufpr.hrms.modulo.folha_pagamento.DTO;

import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoCompetencia;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CompetenciaRequest(
        @NotNull(message = "O ano é obrigatório")
        @Min(value = 2000, message = "Ano inválido")
        @Max(value = 2999, message = "Ano inválido")
        Integer ano,

        @NotNull(message = "O mês é obrigatório")
        Mes mes,

        @NotNull(message = "O tipo da competência é obrigatório")
        TipoCompetencia tipo
) {}
