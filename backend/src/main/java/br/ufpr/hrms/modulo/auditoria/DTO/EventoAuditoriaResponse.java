package br.ufpr.hrms.modulo.auditoria.DTO;

import java.time.Instant;

// nomeAtor: nome do colaborador vinculado à conta que fez a operação; null para contas técnicas e o sistema.
public record EventoAuditoriaResponse(
        Long id,
        Instant ocorridoEm,
        String atorId,
        String nomeAtor,
        String acao,
        String entidade,
        Long entidadeId,
        String detalhe
) {
}
