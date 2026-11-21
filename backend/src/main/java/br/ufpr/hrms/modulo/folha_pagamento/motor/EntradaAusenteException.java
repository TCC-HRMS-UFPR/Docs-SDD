package br.ufpr.hrms.modulo.folha_pagamento.motor;

// Defesa: a validação do upload deveria barrar antes de chegar ao motor.
public class EntradaAusenteException extends MotorCalculoException {

    public EntradaAusenteException(String nomeVariavel) {
        super(nomeVariavel, "Valor da entrada " + nomeVariavel + " não informado.");
    }
}
