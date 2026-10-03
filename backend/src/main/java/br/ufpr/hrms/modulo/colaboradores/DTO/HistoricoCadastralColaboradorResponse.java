package br.ufpr.hrms.modulo.colaboradores.DTO;

import java.time.Instant;
public record HistoricoCadastralColaboradorResponse(
        Long id,
        Instant alteradoEm,
        String alteradoPor,
        String dadosAnteriores,
        String dadosNovos
) {
}
