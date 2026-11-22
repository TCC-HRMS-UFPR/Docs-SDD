package br.ufpr.hrms.exception;

public class CnpjJaCadastradoException extends RuntimeException {

    public CnpjJaCadastradoException(String cadastro) {
        super("Já existe " + cadastro + " com este CNPJ.");
    }
}
