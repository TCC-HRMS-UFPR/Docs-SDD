package br.ufpr.hrms.modulo.admissao.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.GrauParentesco;
import java.time.LocalDate;

public record DependenteAdmissaoResponse(
        Long id,
        String nomeCompleto,
        String cpf,
        LocalDate dataNascimento,
        GrauParentesco grauParentesco,
        Boolean incideIrrf,
        Boolean elegivelSalarioFamilia
) {
}
