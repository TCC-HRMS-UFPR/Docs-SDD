package br.ufpr.hrms.modulo.folha_pagamento.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.Map;

// Item do corpo do upload (o corpo é uma lista destes): valores de ENTRADA por nome de variável.
public record EntradaColaboradorRequest(
        @NotBlank(message = "A matrícula é obrigatória")
        String matricula,

        @NotNull(message = "As entradas são obrigatórias")
        Map<String, @NotNull(message = "O valor da entrada é obrigatório") BigDecimal> entradas
) {}
