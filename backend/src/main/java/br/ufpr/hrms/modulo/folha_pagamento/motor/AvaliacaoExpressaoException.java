package br.ufpr.hrms.modulo.folha_pagamento.motor;

// Erro em tempo de cálculo (divisão por zero, resultado não numérico...).
public class AvaliacaoExpressaoException extends MotorCalculoException {

    public AvaliacaoExpressaoException(String nomeVariavel, String detalhe, Throwable causa) {
        super(nomeVariavel, "Falha ao calcular " + nomeVariavel + ": " + detalhe, causa);
    }
}
