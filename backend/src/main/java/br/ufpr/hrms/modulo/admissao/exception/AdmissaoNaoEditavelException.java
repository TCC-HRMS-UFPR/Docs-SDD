package br.ufpr.hrms.modulo.admissao.exception;

public class AdmissaoNaoEditavelException extends RuntimeException {

    public AdmissaoNaoEditavelException() {
        super("Somente admissões em andamento podem ter dependentes alterados.");
    }
}
