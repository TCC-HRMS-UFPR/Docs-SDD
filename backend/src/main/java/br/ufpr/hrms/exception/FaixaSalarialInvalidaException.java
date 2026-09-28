package br.ufpr.hrms.exception;

public class FaixaSalarialInvalidaException extends RuntimeException {

    public FaixaSalarialInvalidaException() {
        super("O teto salarial deve ser maior que o piso salarial.");
    }
}
