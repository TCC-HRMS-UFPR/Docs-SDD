package br.ufpr.hrms.modulo.colaboradores.exception;

public class CargoComContratoAtivoException extends RuntimeException {

    public CargoComContratoAtivoException() {
        super("Não é possível inativar um cargo com contratos ativos.");
    }
}
