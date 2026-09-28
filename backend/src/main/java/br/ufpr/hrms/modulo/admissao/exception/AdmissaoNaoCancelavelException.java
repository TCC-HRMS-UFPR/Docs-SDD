package br.ufpr.hrms.modulo.admissao.exception;

public class AdmissaoNaoCancelavelException extends RuntimeException {

    public AdmissaoNaoCancelavelException() {
        super("A admissão não pode ser cancelada no estado atual.");
    }
}
