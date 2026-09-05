package br.ufpr.hrms.modulo.admissao.exception;

public class CpfJaCadastradoException extends RuntimeException {
    public CpfJaCadastradoException() {
        super("Este CPF já está cadastrado no sistema.");
    }
}
