package br.ufpr.hrms.modulo.folha_pagamento.model;

// Enum em vez da tabela TIPO_VARIAVEL: persistido como STRING em Variavel.
public enum TipoVariavel {
    // Valor vem de EntradaContratual; sem ela, o nó e seus dependentes são pulados.
    CONTRATUAL,
    // Calculo avaliado só se o contrato tiver AssociacaoCalculoContratual.
    CALCULO_CONTRATUAL,
    // Valor vem do upload; única que permite alternar flagObrigatoria.
    ENTRADA,
    CALCULO
}
