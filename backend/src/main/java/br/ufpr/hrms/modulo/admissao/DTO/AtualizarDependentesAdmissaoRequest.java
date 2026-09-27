package br.ufpr.hrms.modulo.admissao.DTO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record AtualizarDependentesAdmissaoRequest(
        @NotNull(message = "A lista de dependentes é obrigatória")
        List<@Valid DependenteAdmissaoRequest> dependentes
) {
}
