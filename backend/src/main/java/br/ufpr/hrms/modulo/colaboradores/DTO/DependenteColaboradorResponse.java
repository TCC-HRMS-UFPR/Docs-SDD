package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.GrauParentesco;
import java.time.LocalDate;

public record DependenteColaboradorResponse(
        Long id,
        String nomeCompleto,
        String cpf,
        LocalDate dataNascimento,
        int idade,
        GrauParentesco grauParentesco,
        Boolean incideIrrf,
        Boolean elegivelSalarioFamilia
) {
}
