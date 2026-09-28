package br.ufpr.hrms.modulo.admissao.DTO;

import br.ufpr.hrms.modulo.folha_de_pagamento.model.TipoRubrica;
import br.ufpr.hrms.modulo.folha_de_pagamento.model.TipoValorRubrica;

public record RubricaContratoAdmissaoResponse(
        Long id,
        Long rubricaId,
        String codigoESocial,
        String descricao,
        TipoRubrica tipo,
        TipoValorRubrica tipoValor
) {
}
