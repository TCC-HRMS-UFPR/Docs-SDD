package br.ufpr.hrms.modulo.folha_de_pagamento.DTO;

import static org.assertj.core.api.Assertions.assertThat;

import br.ufpr.hrms.modulo.folha_de_pagamento.model.TipoRubrica;
import br.ufpr.hrms.modulo.folha_de_pagamento.model.TipoValorRubrica;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class RubricaDTOValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsAFixedAmountAllowanceWithItsRequiredEsocialCode() {
        assertThat(validator.validate(rubrica(
                TipoRubrica.PROVENTO,
                TipoValorRubrica.VALOR_FIXO,
                "1000",
                new BigDecimal("250.00"),
                null,
                null
        ))).isEmpty();
    }

    @Test
    void rejectsAProventoWithoutAnEsocialCode() {
        assertThat(validator.validate(rubrica(
                TipoRubrica.PROVENTO,
                TipoValorRubrica.VALOR_FIXO,
                null,
                new BigDecimal("250.00"),
                null,
                null
        ))).isNotEmpty();
    }

    @Test
    void rejectsConflictingFixedAndPercentageMetadata() {
        assertThat(validator.validate(rubrica(
                TipoRubrica.DESCONTO,
                TipoValorRubrica.PERCENTUAL_SALARIO_BASE,
                null,
                new BigDecimal("10.00"),
                new BigDecimal("6.00"),
                null
        ))).isNotEmpty();
    }

    @Test
    void acceptsFormulaMetadataWithoutAttemptingToEvaluateIt() {
        assertThat(validator.validate(rubrica(
                TipoRubrica.INFORMATIVA,
                TipoValorRubrica.FORMULA_CUSTOMIZADA,
                null,
                null,
                null,
                "baseSalario * 0.05"
        ))).isEmpty();
    }

    @Test
    void rejectsPrecisionThatWouldBeRoundedInTheDatabase() {
        assertThat(validator.validate(rubrica(TipoRubrica.DESCONTO, TipoValorRubrica.VALOR_FIXO,
                null, new BigDecimal("250.001"), null, null))).isNotEmpty();
        assertThat(validator.validate(rubrica(TipoRubrica.DESCONTO, TipoValorRubrica.PERCENTUAL_SALARIO_BASE,
                null, null, new BigDecimal("6.00001"), null))).isNotEmpty();
    }

    private RubricaDTO rubrica(
            TipoRubrica tipo,
            TipoValorRubrica tipoValor,
            String codigoESocial,
            BigDecimal valorFixo,
            BigDecimal percentual,
            String formula
    ) {
        return new RubricaDTO(
                null,
                codigoESocial,
                "Rubrica de teste",
                tipo,
                tipoValor,
                valorFixo,
                percentual,
                formula,
                false,
                false,
                false,
                true
        );
    }
}
