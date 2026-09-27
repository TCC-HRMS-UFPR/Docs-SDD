package br.ufpr.hrms.modulo.admissao.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;

public record AdmissaoEfetivadaResponse(
        Long id,
        StatusColaborador status,
        Long contratoId,
        String matricula,
        String senhaInicialTemporaria
) {
}
