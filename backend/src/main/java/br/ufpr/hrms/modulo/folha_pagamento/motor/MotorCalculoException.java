package br.ufpr.hrms.modulo.folha_pagamento.motor;

import lombok.Getter;

// Base dos erros do motor; nomeVariavel é a variável cuja expressão/valor causou o erro.
@Getter
public abstract class MotorCalculoException extends RuntimeException {

    private final String nomeVariavel;

    protected MotorCalculoException(String nomeVariavel, String mensagem) {
        super(mensagem);
        this.nomeVariavel = nomeVariavel;
    }

    protected MotorCalculoException(String nomeVariavel, String mensagem, Throwable causa) {
        super(mensagem, causa);
        this.nomeVariavel = nomeVariavel;
    }
}
