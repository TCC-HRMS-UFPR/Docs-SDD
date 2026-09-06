package br.ufpr.hrms.modulo.colaboradores.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record JornadaTrabalhoDTO(
        Long id,

        @NotBlank(message = "A descrição da jornada é obrigatória")
        @Size(max = 120, message = "A descrição da jornada deve ter no máximo 120 caracteres")
        String descricao,

        @NotNull(message = "A carga horária semanal é obrigatória")
        @Positive(message = "A carga horária semanal deve ser positiva")
        Integer horasSemanais,

        @NotNull(message = "A carga horária mensal é obrigatória")
        @Positive(message = "A carga horária mensal deve ser positiva")
        Integer horasMensais,

        Boolean ativo
) {
}
