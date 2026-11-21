package br.ufpr.hrms.modulo.folha_pagamento.DTO;

import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetenciaFluxoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoCompetencia;
import java.math.BigDecimal;

// Competência vista por um fluxo (status e totais vêm da classe associativa).
public record CompetenciaResponse(
        Integer ano,
        Mes mes,
        TipoCompetencia tipo,
        StatusCompetencia status,
        BigDecimal totalBrutoCalculado,
        Integer totalContratosCalculados,
        Long idUploadUtilizado
) {

    public static CompetenciaResponse de(StatusCompetenciaFluxoCalculo status) {
        return new CompetenciaResponse(
                status.getCompetencia().getAno(),
                status.getCompetencia().getMes(),
                status.getCompetencia().getTipo(),
                status.getStatus(),
                status.getTotalBrutoCalculado(),
                status.getTotalContratosCalculados(),
                status.getUploadUtilizado() == null ? null : status.getUploadUtilizado().getId());
    }
}
