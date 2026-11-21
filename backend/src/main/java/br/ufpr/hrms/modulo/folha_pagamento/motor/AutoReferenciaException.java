package br.ufpr.hrms.modulo.folha_pagamento.motor;

// Separada de CicloCalculoException por decisão de negócio (mensagem mais direta ao usuário).
public class AutoReferenciaException extends MotorCalculoException {

    public AutoReferenciaException(String nomeVariavel) {
        super(nomeVariavel, "A expressão de " + nomeVariavel + " referencia a própria variável.");
    }
}
