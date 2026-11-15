package br.ufpr.hrms.modulo.folha_pagamento.DTO;

import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaColaborador;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public record EntradaColaboradorResponse(String matricula, Map<String, BigDecimal> entradas) {

    public static EntradaColaboradorResponse de(EntradaColaborador entradaColaborador) {
        Map<String, BigDecimal> entradas = new LinkedHashMap<>();
        entradaColaborador.getEntradas()
                .forEach(entrada -> entradas.put(entrada.getVariavel().getNome(), entrada.getValor()));
        return new EntradaColaboradorResponse(entradaColaborador.getContrato().getMatricula(), entradas);
    }
}
