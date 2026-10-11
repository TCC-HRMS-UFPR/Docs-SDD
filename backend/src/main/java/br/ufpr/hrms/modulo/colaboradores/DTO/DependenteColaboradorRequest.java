package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.admissao.validation.CpfValido;
import br.ufpr.hrms.modulo.colaboradores.model.GrauParentesco;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record DependenteColaboradorRequest(
        @NotBlank(message = "O nome completo do dependente é obrigatório")
        @Size(max = 150, message = "O nome do dependente deve ter no máximo 150 caracteres")
        String nomeCompleto,
        @NotBlank(message = "O CPF do dependente é obrigatório")
        @CpfValido
        String cpf,
        @NotNull(message = "A data de nascimento é obrigatória")
        @Past(message = "A data de nascimento deve estar no passado")
        LocalDate dataNascimento,
        @NotNull(message = "O grau de parentesco é obrigatório")
        GrauParentesco grauParentesco,
        @NotNull(message = "Informe a incidência de IRRF")
        Boolean incideIrrf,
        @NotNull(message = "Informe a elegibilidade ao salário-família")
        Boolean elegivelSalarioFamilia
) {
}
