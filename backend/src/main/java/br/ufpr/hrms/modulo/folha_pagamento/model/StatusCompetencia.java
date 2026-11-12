package br.ufpr.hrms.modulo.folha_pagamento.model;

// Enum em vez da tabela STATUS_COMPETENCIA: persistido como STRING em StatusCompetenciaFluxoCalculo.
// Enquanto o upload selecionado está CALCULANDO, o status anterior é mantido.
public enum StatusCompetencia {
    // Sem uploads, ou upload selecionado FALHO.
    ABERTA,
    // Upload selecionado CALCULADO.
    CALCULADA,
    // Manual; recusa novos uploads.
    FECHADA,
    // Valores visíveis aos colaboradores.
    PUBLICADA
}
