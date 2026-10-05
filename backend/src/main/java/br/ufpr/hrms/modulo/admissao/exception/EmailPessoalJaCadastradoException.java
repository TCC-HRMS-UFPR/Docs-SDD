package br.ufpr.hrms.modulo.admissao.exception;

public class EmailPessoalJaCadastradoException extends RuntimeException {

    public EmailPessoalJaCadastradoException() {
        super("Este e-mail pessoal já está cadastrado no sistema.");
    }
}
