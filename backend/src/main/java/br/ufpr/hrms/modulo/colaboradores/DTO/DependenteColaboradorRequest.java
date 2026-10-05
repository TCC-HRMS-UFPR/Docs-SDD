package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.admissao.validation.CpfValido;
import br.ufpr.hrms.modulo.colaboradores.model.GrauParentesco;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record DependenteColaboradorRequest(
        @NotBlank @Size(max = 150) String nomeCompleto,
        @NotBlank @CpfValido String cpf,
        @NotNull @Past LocalDate dataNascimento,
        @NotNull GrauParentesco grauParentesco,
        @NotNull Boolean incideIrrf,
        @NotNull Boolean elegivelSalarioFamilia
) {
}
