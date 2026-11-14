package br.ufpr.hrms.modulo.folha_pagamento.motor;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

// Dados de um contrato para uma execução, todos indexados pelo nome da variável.
public record EntradasCalculo(
        // Valores do upload (variáveis ENTRADA).
        Map<String, BigDecimal> entradas,
        // Valores de EntradaContratual (variáveis CONTRATUAL); ausente => nó e dependentes pulados.
        Map<String, BigDecimal> contratuais,
        // CALCULO_CONTRATUAL com AssociacaoCalculoContratual; ausente => nó e dependentes pulados.
        Set<String> calculosContratuaisHabilitados
) {

    public EntradasCalculo {
        entradas = Map.copyOf(entradas);
        contratuais = Map.copyOf(contratuais);
        calculosContratuaisHabilitados = Set.copyOf(calculosContratuaisHabilitados);
    }
}
