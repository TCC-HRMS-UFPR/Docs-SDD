package br.ufpr.hrms.modulo.folha_pagamento.motor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.spel.support.SimpleEvaluationContext;

// Valores de um contrato durante uma execução; um contexto novo por contrato.
public class ContextoCalculo {

    public static final int ESCALA = 10;

    // Simple (não Standard): sem T(), new, beans nem chamadas de método.
    private final SimpleEvaluationContext contextoSpel = SimpleEvaluationContext.forReadOnlyDataBinding().build();

    void definir(String nome, BigDecimal valor) {
        contextoSpel.setVariable(nome, valor.setScale(ESCALA, RoundingMode.HALF_EVEN));
    }

    BigDecimal obter(String nome) {
        return (BigDecimal) contextoSpel.lookupVariable(nome);
    }

    EvaluationContext spel() {
        return contextoSpel;
    }
}
