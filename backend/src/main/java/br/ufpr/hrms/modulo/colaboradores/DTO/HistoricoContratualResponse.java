package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.MotivoAlteracaoContratual;
import br.ufpr.hrms.modulo.colaboradores.model.TipoContrato;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record HistoricoContratualResponse(
        Long id,
        LocalDate dataInicio,
        LocalDate dataFim,
        MotivoAlteracaoContratual motivo,
        TipoContrato tipoContrato,
        LocalDate dataTerminoPrevista,
        BigDecimal remuneracaoAtual,
        Boolean clausulaAssecuratoria,
        Long cargoId,
        String cargo,
        Long departamentoId,
        String departamento,
        Long jornadaTrabalhoId,
        String jornadaTrabalho,
        List<RubricaContratoAtivoResponse> rubricas
) {
}
