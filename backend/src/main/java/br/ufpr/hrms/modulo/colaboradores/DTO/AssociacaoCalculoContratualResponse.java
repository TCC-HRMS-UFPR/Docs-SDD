package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.folha_pagamento.model.AssociacaoCalculoContratual;

public record AssociacaoCalculoContratualResponse(Long id, Long idCalculo, String nomeCalculo) {

    public static AssociacaoCalculoContratualResponse de(AssociacaoCalculoContratual associacao) {
        return new AssociacaoCalculoContratualResponse(associacao.getId(), associacao.getCalculo().getId(),
                associacao.getCalculo().getNome());
    }
}
