package br.ufpr.hrms.modulo.folha_pagamento.motor;

// Sintaxe SpEL inválida ou construção fora da lista permitida.
public class ExpressaoInvalidaException extends MotorCalculoException {

    public ExpressaoInvalidaException(String nomeVariavel, String detalhe) {
        super(nomeVariavel, "Expressão inválida em " + nomeVariavel + ": " + detalhe);
    }

    public ExpressaoInvalidaException(String nomeVariavel, String detalhe, Throwable causa) {
        super(nomeVariavel, "Expressão inválida em " + nomeVariavel + ": " + detalhe, causa);
    }
}
