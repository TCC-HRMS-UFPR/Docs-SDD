package br.ufpr.hrms.modulo.admissao.exception;

public class EmailCorporativoJaCadastradoException extends RuntimeException {

    public EmailCorporativoJaCadastradoException() {
        super("Este e-mail corporativo já está cadastrado no sistema.");
    }
}
