package br.ufpr.hrms.modulo.folha_pagamento.DTO;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.util.Map;

// Item do corpo do upload (o corpo é uma lista destes): valores de ENTRADA por nome de variável.
public record EntradaColaboradorRequest(
        @NotBlank(message = "A matrícula é obrigatória")
        String matricula,

        @NotNull(message = "As entradas são obrigatórias")
        Map<String,
                @NotNull(message = "O valor da entrada é obrigatório")
                @PositiveOrZero(message = "O valor da entrada não pode ser negativo")
                @Digits(integer = 17, fraction = 2,
                        message = "O valor da entrada deve ter no máximo 17 dígitos inteiros e 2 casas decimais")
                BigDecimal> entradas
) {}
