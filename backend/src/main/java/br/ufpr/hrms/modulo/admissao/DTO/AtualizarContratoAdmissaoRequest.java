package br.ufpr.hrms.modulo.admissao.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.TipoContrato;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AtualizarContratoAdmissaoRequest(
        @NotNull(message = "O cargo é obrigatório")
        Long cargoId,

        @NotNull(message = "O departamento é obrigatório")
        Long departamentoId,

        @NotNull(message = "A jornada de trabalho é obrigatória")
        Long jornadaTrabalhoId,

        @NotNull(message = "O tipo de contrato é obrigatório")
        TipoContrato tipoContrato,

        @NotNull(message = "A data de admissão é obrigatória")
        LocalDate dataAdmissao,

        LocalDate dataTerminoPrevista,

        @NotNull(message = "A remuneração é obrigatória")
        @DecimalMin(value = "0.01", message = "A remuneração deve ser maior que zero")
        @Digits(integer = 17, fraction = 2, message = "A remuneração deve possuir no máximo duas casas decimais")
        BigDecimal remuneracaoAtual,

        @NotNull(message = "Informar a cláusula assecuratória é obrigatório")
        Boolean clausulaAssecuratoria,

        @NotNull(message = "A lista de rubricas é obrigatória")
        List<@NotNull(message = "A rubrica é obrigatória") Long> rubricaIds,

        @NotNull(message = "O e-mail corporativo é obrigatório")
        @Email(message = "Informe um e-mail corporativo válido")
        @Size(max = 254, message = "O e-mail corporativo deve ter no máximo 254 caracteres")
        String emailCorporativo
) {
}
