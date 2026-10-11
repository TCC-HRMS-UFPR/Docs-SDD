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
        @NotNull(message = "O cargo é obrigatório")
        Long cargoId,
        @NotNull(message = "O departamento é obrigatório")
        Long departamentoId,
        @NotNull(message = "A jornada de trabalho é obrigatória")
        Long jornadaTrabalhoId,
        @NotNull(message = "O tipo de contrato é obrigatório")
        TipoContrato tipoContrato,
        LocalDate dataTerminoPrevista,
        @NotNull(message = "A remuneração é obrigatória")
        @DecimalMin(value = "0.01", message = "A remuneração deve ser maior que zero")
        @Digits(integer = 17, fraction = 2, message = "A remuneração deve ter no máximo 17 dígitos inteiros e duas casas decimais")
        BigDecimal remuneracaoAtual,
        @NotNull(message = "Informe a cláusula assecuratória")
        Boolean clausulaAssecuratoria,
        @NotNull(message = "A lista de rubricas é obrigatória")
        List<@NotNull(message = "A rubrica é obrigatória") Long> rubricaIds,
        @NotNull(message = "A data de vigência é obrigatória")
        LocalDate dataVigencia,
        @NotNull(message = "O motivo da alteração é obrigatório")
        MotivoAlteracaoContratual motivo
) {
}
