package br.ufpr.hrms.modulo.folha_pagamento.DTO;

import br.ufpr.hrms.modulo.folha_pagamento.model.FluxoCalculo;

public record FluxoCalculoResponse(String nome, Boolean flagHabilitado) {

    public static FluxoCalculoResponse de(FluxoCalculo fluxo) {
        return new FluxoCalculoResponse(fluxo.getNome(), fluxo.getFlagHabilitado());
    }
}
