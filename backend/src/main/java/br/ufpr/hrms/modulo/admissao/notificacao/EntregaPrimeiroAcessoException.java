package br.ufpr.hrms.modulo.admissao.notificacao;

public class EntregaPrimeiroAcessoException extends RuntimeException {

    public EntregaPrimeiroAcessoException(String message, Throwable cause) {
        super(message, cause);
    }

    public EntregaPrimeiroAcessoException(String message) {
        super(message);
    }
}
