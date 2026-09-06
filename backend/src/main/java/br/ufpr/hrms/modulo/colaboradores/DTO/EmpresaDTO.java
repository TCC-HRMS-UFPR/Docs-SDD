package br.ufpr.hrms.modulo.colaboradores.DTO;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record EmpresaDTO(
        Long id,

        @NotBlank(message = "A razão social é obrigatória")
        @Size(max = 180, message = "A razão social deve ter no máximo 180 caracteres")
        String razaoSocial,

        @NotBlank(message = "O CNPJ principal é obrigatório")
        @Pattern(regexp = "\\d{14}", message = "O CNPJ principal deve conter exatamente 14 dígitos numéricos")
        String cnpjPrincipal,

        @NotBlank(message = "O enquadramento tributário é obrigatório")
        @Size(max = 80, message = "O enquadramento tributário deve ter no máximo 80 caracteres")
        String enquadramentoTributario,

        @NotNull(message = "A alíquota RAT é obrigatória")
        @DecimalMin(value = "0.0", inclusive = true, message = "A alíquota RAT não pode ser negativa")
        BigDecimal aliquotaRat,

        @NotNull(message = "O fator FAP é obrigatório")
        @DecimalMin(value = "0.5", message = "O fator FAP deve ser no mínimo 0,5")
        @DecimalMax(value = "2.0", message = "O fator FAP deve ser no máximo 2,0")
        BigDecimal fatorFap
) {
}
