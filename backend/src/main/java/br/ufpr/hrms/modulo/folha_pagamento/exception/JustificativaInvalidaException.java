package br.ufpr.hrms.modulo.folha_pagamento.exception;

// Reabertura de competência sem justificativa válida (RF030): resposta 400.
public class JustificativaInvalidaException extends RuntimeException {

    public JustificativaInvalidaException(String message) {
        super(message);
    }
}
