package br.ufpr.hrms.modulo.folha_pagamento.DTO;

import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;

// Competência publicada em que o usuário logado tem folha (seletor de meses da tela).
public record MinhaCompetenciaResponse(Integer ano, Mes mes) {
}
