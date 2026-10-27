package br.ufpr.hrms.modulo.folha_pagamento.model;

// Enum em vez da tabela TIPO_VARIAVEL: persistido como STRING em Variavel.
public enum TipoVariavel {
    // flagObrigatoria sempre true.
    CONTRATUAL,
    // Única que permite alternar flagObrigatoria.
    ENTRADA,
    CALCULO
}
