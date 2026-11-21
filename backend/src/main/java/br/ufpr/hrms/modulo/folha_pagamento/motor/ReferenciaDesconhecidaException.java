package br.ufpr.hrms.modulo.folha_pagamento.motor;

import lombok.Getter;

@Getter
public class ReferenciaDesconhecidaException extends MotorCalculoException {

    private final String referencia;

    public ReferenciaDesconhecidaException(String nomeVariavel, String referencia) {
        super(nomeVariavel, "A expressão de " + nomeVariavel + " referencia #" + referencia
                + ", que não existe no fluxo.");
        this.referencia = referencia;
    }
}
