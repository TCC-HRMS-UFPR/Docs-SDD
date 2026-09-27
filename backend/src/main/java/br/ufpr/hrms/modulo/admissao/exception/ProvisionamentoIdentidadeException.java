package br.ufpr.hrms.modulo.admissao.exception;

public class ProvisionamentoIdentidadeException extends RuntimeException {

    public ProvisionamentoIdentidadeException() {
        super("Não foi possível provisionar a conta de acesso. Tente novamente.");
    }
}
