package br.ufpr.hrms.modulo.identidade;

public class IdentidadeIndisponivelException extends RuntimeException {
    public IdentidadeIndisponivelException() {
        super("Não foi possível consultar ou atualizar a identidade. Tente novamente.");
    }
}
