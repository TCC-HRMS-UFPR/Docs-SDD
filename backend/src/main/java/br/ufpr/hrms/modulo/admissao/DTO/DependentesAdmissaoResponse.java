package br.ufpr.hrms.modulo.admissao.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import java.util.List;

public record DependentesAdmissaoResponse(
        Long admissaoId,
        StatusColaborador status,
        List<DependenteAdmissaoResponse> dependentes
) {
}
