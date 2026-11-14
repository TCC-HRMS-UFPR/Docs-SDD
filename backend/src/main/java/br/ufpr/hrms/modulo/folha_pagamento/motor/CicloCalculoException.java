package br.ufpr.hrms.modulo.folha_pagamento.motor;

import lombok.Getter;

@Getter
public class CicloCalculoException extends MotorCalculoException {

    // Dependência que fecharia o ciclo.
    private final String referencia;

    public CicloCalculoException(String nomeVariavel, String referencia) {
        super(nomeVariavel, "A referência de " + nomeVariavel + " a #" + referencia
                + " cria uma dependência circular.");
        this.referencia = referencia;
    }
}
