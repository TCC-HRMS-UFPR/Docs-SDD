package br.ufpr.hrms.modulo.folha_pagamento.DTO;

import br.ufpr.hrms.modulo.folha_pagamento.model.FolhaPagamento;
import br.ufpr.hrms.modulo.folha_pagamento.model.ValorCalculado;
import java.math.BigDecimal;
import java.util.List;

public record FolhaPagamentoResponse(
        String matricula,
        List<ValorCalculadoResponse> proventos,
        List<ValorCalculadoResponse> descontos,
        List<ValorCalculadoResponse> informativos,
        List<ValorCalculadoResponse> valoresNaoRubrica,
        BigDecimal totalProventos,
        BigDecimal totalDescontos,
        BigDecimal salarioLiquido
) {

    public static FolhaPagamentoResponse de(FolhaPagamento folha) {
        return new FolhaPagamentoResponse(
                folha.getEntradaColaborador().getContrato().getMatricula(),
                valores(folha.getProventos()),
                valores(folha.getDescontos()),
                valores(folha.getInformativos()),
                valores(folha.getValoresNaoRubrica()),
                folha.getTotalProventos(),
                folha.getTotalDescontos(),
                folha.getSalarioLiquido());
    }

    private static List<ValorCalculadoResponse> valores(List<ValorCalculado> valores) {
        return valores.stream().map(ValorCalculadoResponse::de).toList();
    }
}
