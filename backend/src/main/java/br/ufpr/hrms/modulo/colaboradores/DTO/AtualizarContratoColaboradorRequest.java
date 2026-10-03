package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.MotivoAlteracaoContratual;
import br.ufpr.hrms.modulo.colaboradores.model.TipoContrato;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AtualizarContratoColaboradorRequest(
        @NotNull Long cargoId,
        @NotNull Long departamentoId,
        @NotNull Long jornadaTrabalhoId,
        @NotNull TipoContrato tipoContrato,
        LocalDate dataTerminoPrevista,
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal remuneracaoAtual,
        @NotNull Boolean clausulaAssecuratoria,
        @NotNull List<@NotNull Long> rubricaIds,
        @NotNull LocalDate dataVigencia,
        @NotNull MotivoAlteracaoContratual motivo
) {
}
