package br.ufpr.hrms.modulo.admissao.DTO;

import static org.assertj.core.api.Assertions.assertThat;

import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class CriarAdmissaoRequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rejectsInvalidCpfBeforeAdmissionStarts() {
        CriarAdmissaoRequest request = new CriarAdmissaoRequest(
                "Maria de Souza",
                "111.111.111-11",
                java.time.LocalDate.of(1995, 6, 15),
                Sexo.FEMININO,
                EstadoCivil.SOLTEIRO,
                "01001-000",
                "Praça da Sé",
                "100",
                null,
                "Sé",
                "São Paulo",
                "SP",
                null,
                "maria.souza@example.com",
                null
        );

        var violations = validator.validate(request);

        assertThat(violations).extracting(violation -> violation.getPropertyPath().toString()).contains("cpf");
    }

    @Test
    void acceptsCpfWithTheOfficialMask() {
        CriarAdmissaoRequest request = validRequestWithCpf("111.444.777-35");

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void rejectsCpfWithArbitraryCharactersInsteadOfSilentlyNormalizingIt() {
        CriarAdmissaoRequest request = validRequestWithCpf("111a444b777-35");

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("cpf");
    }

    private CriarAdmissaoRequest validRequestWithCpf(String cpf) {
        return new CriarAdmissaoRequest(
                "Maria de Souza",
                cpf,
                java.time.LocalDate.of(1995, 6, 15),
                Sexo.FEMININO,
                EstadoCivil.SOLTEIRO,
                "01001-000",
                "Praça da Sé",
                "100",
                null,
                "Sé",
                "São Paulo",
                "SP",
                null,
                "maria.souza@example.com",
                null
        );
    }
}
