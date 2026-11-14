package br.ufpr.hrms.modulo.folha_pagamento.motor;

import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

// Saída de um contrato: valores na ordem de cálculo (escala 10) e variáveis puladas.
// O service converte cada valor em ValorCalculado da FolhaPagamento.
public record ResultadoCalculo(Map<Variavel, BigDecimal> valores, Set<Variavel> pulados) {

    public ResultadoCalculo {
        valores = Collections.unmodifiableMap(new LinkedHashMap<>(valores));
        pulados = Collections.unmodifiableSet(new LinkedHashSet<>(pulados));
    }
}
