package br.ufpr.hrms.modulo.colaboradores.DTO;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

// Vincula uma variável CONTRATUAL da folha ao contrato, com o valor dela para esse contrato.
public record EntradaContratualRequest(
        @NotNull(message = "A variável é obrigatória")
        Long idVariavel,

        @NotNull(message = "O valor é obrigatório")
        @PositiveOrZero(message = "O valor não pode ser negativo")
        @Digits(integer = 17, fraction = 2, message = "O valor deve ter no máximo 17 dígitos inteiros e 2 casas decimais")
        BigDecimal valor
) {}
