package br.ufpr.hrms.modulo.folha_de_pagamento.validation;

import br.ufpr.hrms.modulo.folha_de_pagamento.DTO.RubricaDTO;
import br.ufpr.hrms.modulo.folha_de_pagamento.model.TipoRubrica;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ValorRubricaValidoValidator implements ConstraintValidator<ValorRubricaValido, RubricaDTO> {

    @Override
    public boolean isValid(RubricaDTO rubrica, ConstraintValidatorContext context) {
        if (rubrica == null || rubrica.tipoValor() == null || rubrica.tipo() == null) {
            return true;
        }

        boolean codigoObrigatorioPreenchido = rubrica.tipo() != TipoRubrica.PROVENTO
                || (rubrica.codigoESocial() != null && !rubrica.codigoESocial().isBlank());

        if (!codigoObrigatorioPreenchido) {
            return false;
        }

        return switch (rubrica.tipoValor()) {
            case VALOR_FIXO -> rubrica.valorFixo() != null
                    && rubrica.percentualSobreSalarioBase() == null
                    && emBranco(rubrica.formulaCustomizada());
            case PERCENTUAL_SALARIO_BASE -> rubrica.valorFixo() == null
                    && rubrica.percentualSobreSalarioBase() != null
                    && emBranco(rubrica.formulaCustomizada());
            case FORMULA_CUSTOMIZADA -> rubrica.valorFixo() == null
                    && rubrica.percentualSobreSalarioBase() == null
                    && !emBranco(rubrica.formulaCustomizada());
        };
    }

    private boolean emBranco(String value) {
        return value == null || value.isBlank();
    }
}
