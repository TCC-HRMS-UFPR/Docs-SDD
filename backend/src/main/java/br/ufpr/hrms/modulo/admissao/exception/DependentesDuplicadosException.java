package br.ufpr.hrms.modulo.admissao.exception;

public class DependentesDuplicadosException extends RuntimeException {

    public DependentesDuplicadosException() {
        super("A lista de dependentes contém CPF duplicado.");
    }
}
