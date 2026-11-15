package br.ufpr.hrms.modulo.folha_pagamento.DTO;

import br.ufpr.hrms.modulo.folha_pagamento.model.ValorCalculado;
import java.math.BigDecimal;

public record ValorCalculadoResponse(String variavel, BigDecimal valor) {

    public static ValorCalculadoResponse de(ValorCalculado valorCalculado) {
        return new ValorCalculadoResponse(valorCalculado.getVariavel().getNome(), valorCalculado.getValor());
    }
}
