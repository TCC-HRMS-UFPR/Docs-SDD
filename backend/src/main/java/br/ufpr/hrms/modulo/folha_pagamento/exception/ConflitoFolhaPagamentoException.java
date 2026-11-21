package br.ufpr.hrms.modulo.folha_pagamento.exception;

// Operação recusada pelo estado atual (transição de status, competência fechada, upload em andamento...). HTTP 409.
public class ConflitoFolhaPagamentoException extends RuntimeException {

    public ConflitoFolhaPagamentoException(String mensagem) {
        super(mensagem);
    }
}
