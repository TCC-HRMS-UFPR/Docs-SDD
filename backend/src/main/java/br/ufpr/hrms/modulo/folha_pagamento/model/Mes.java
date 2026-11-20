package br.ufpr.hrms.modulo.folha_pagamento.model;

// Enum em vez da tabela MES: persistido como STRING em quem o referencia.
public enum Mes {
    JANEIRO,
    FEVEREIRO,
    MARCO,
    ABRIL,
    MAIO,
    JUNHO,
    JULHO,
    AGOSTO,
    SETEMBRO,
    OUTUBRO,
    NOVEMBRO,
    DEZEMBRO;

    // Número do mês (1 a 12), usado no caminho AAAA-MM da API.
    public int numero() {
        return ordinal() + 1;
    }

    public static Mes doNumero(int numero) {
        if (numero < 1 || numero > 12) {
            throw new IllegalArgumentException("Mês inválido: " + numero);
        }
        return values()[numero - 1];
    }
}
