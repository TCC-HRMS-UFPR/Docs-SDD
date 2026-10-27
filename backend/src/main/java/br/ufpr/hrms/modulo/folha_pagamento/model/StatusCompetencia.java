package br.ufpr.hrms.modulo.folha_pagamento.model;

// Enum em vez da tabela STATUS_COMPETENCIA: persistido como STRING em StatusCompetenciaFluxoCalculo.
public enum StatusCompetencia {
    ABERTA,
    CALCULANDO,
    CALCULADA,
    FECHADA,
    PUBLICADA
}
