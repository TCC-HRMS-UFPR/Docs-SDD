package br.ufpr.hrms.modulo.admissao.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;

public record AdmissaoCanceladaResponse(Long id, StatusColaborador status) {
}
