package br.ufpr.hrms.modulo.auditoria.DTO;

import java.util.List;

public record PaginaEventosAuditoriaResponse(
        List<EventoAuditoriaResponse> itens,
        int pagina,
        int tamanho,
        long totalItens,
        int totalPaginas
) {
}
