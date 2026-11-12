package br.ufpr.hrms.modulo.folha_pagamento.exception;

// Dados que violam uma regra de negócio da folha (nome, tipo, referências do upload...). HTTP 422.
public class RegraFolhaPagamentoException extends RuntimeException {

    public RegraFolhaPagamentoException(String mensagem) {
        super(mensagem);
    }
}
