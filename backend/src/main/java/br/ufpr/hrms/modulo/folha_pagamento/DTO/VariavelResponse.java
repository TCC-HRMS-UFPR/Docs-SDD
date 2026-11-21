package br.ufpr.hrms.modulo.folha_pagamento.DTO;

import br.ufpr.hrms.modulo.folha_pagamento.model.Calculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoRubrica;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;

public record VariavelResponse(
        Long id,
        String nome,
        TipoVariavel tipo,
        TipoRubrica tipoRubrica,
        Boolean flagObrigatoria,
        String expressao
) {

    // Mapeamento manual: a expressão só existe na subclasse Calculo.
    public static VariavelResponse de(Variavel variavel) {
        String expressao = variavel instanceof Calculo calculo ? calculo.getExpressao() : null;
        return new VariavelResponse(variavel.getId(), variavel.getNome(), variavel.getTipo(),
                variavel.getTipoRubrica(), variavel.getFlagObrigatoria(), expressao);
    }
}
