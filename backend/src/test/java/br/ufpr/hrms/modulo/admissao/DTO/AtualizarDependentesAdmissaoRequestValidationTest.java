package br.ufpr.hrms.modulo.admissao.DTO;

import static org.assertj.core.api.Assertions.assertThat;

import br.ufpr.hrms.modulo.colaboradores.model.GrauParentesco;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class AtualizarDependentesAdmissaoRequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsAValidDependentList() {
        AtualizarDependentesAdmissaoRequest request = new AtualizarDependentesAdmissaoRequest(List.of(
                new DependenteAdmissaoRequest(
                        "Ana de Souza",
                        "390.533.447-05",
                        LocalDate.of(2018, 4, 10),
                        GrauParentesco.FILHO_A,
                        true,
                        true
                )
        ));

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void validatesEachDependentAndTheRequiredFlags() {
        AtualizarDependentesAdmissaoRequest request = new AtualizarDependentesAdmissaoRequest(List.of(
                new DependenteAdmissaoRequest(
                        "Ana de Souza",
                        "390a533b447-05",
                        LocalDate.of(2018, 4, 10),
                        GrauParentesco.FILHO_A,
                        null,
                        null
                )
        ));

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("dependentes[0].cpf", "dependentes[0].incideIrrf", "dependentes[0].elegivelSalarioFamilia");
    }

    @Test
    void requiresTheListEvenWhenAnAdmissionHasNoDependents() {
        AtualizarDependentesAdmissaoRequest request = new AtualizarDependentesAdmissaoRequest(null);

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("dependentes");
    }
}
