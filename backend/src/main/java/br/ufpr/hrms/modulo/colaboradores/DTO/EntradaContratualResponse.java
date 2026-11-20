package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaContratual;
import java.math.BigDecimal;

public record EntradaContratualResponse(Long id, Long idVariavel, String nomeVariavel, BigDecimal valor) {

    public static EntradaContratualResponse de(EntradaContratual entrada) {
        return new EntradaContratualResponse(entrada.getId(), entrada.getVariavel().getId(),
                entrada.getVariavel().getNome(), entrada.getValor());
    }
}
