package br.ufpr.hrms.modulo.admissao.DTO;

import static org.assertj.core.api.Assertions.assertThat;

import br.ufpr.hrms.modulo.colaboradores.DTO.AtualizarDadosPessoaisColaboradorRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.CargoDTO;
import br.ufpr.hrms.modulo.colaboradores.DTO.EmpresaDTO;
import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class DadosPessoaisValidationTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsFormattedAndNumericPhonesInAllPersonalRequests() {
        for (String telefone : List.of("", "4133334444", "41999998888", "(41) 99999-8888", "+55 (41) 99999-8888")) {
            for (Object request : requests("SP", telefone)) {
                assertThat(validator.validate(request)).isEmpty();
            }
        }
    }

    @Test
    void rejectsInvalidPhonesAndUfsInAllPersonalRequests() {
        for (Object request : requests("ZZ", "telefone")) {
            assertThat(validator.validate(request)).extracting(v -> v.getPropertyPath().toString())
                    .contains("uf", "telefone");
        }
    }

    @Test
    void rejectsExcessPrecisionBeforeTheDatabaseCanRoundIt() {
        assertThat(validator.validate(new CargoDTO(null, "Cargo", null,
                new BigDecimal("100.001"), new BigDecimal("200.00"), true)))
                .extracting(v -> v.getPropertyPath().toString()).contains("pisoSalarial");
        assertThat(validator.validate(new EmpresaDTO(null, "Empresa de teste", "00000000000000", "Teste",
                new BigDecimal("1.00001"), new BigDecimal("1.00001"))))
                .extracting(v -> v.getPropertyPath().toString()).contains("aliquotaRat", "fatorFap");
    }

    private List<Object> requests(String uf, String telefone) {
        return List.of(
                new CriarAdmissaoRequest("Pessoa de teste", "11144477735", LocalDate.of(1995, 6, 15),
                        Sexo.FEMININO, EstadoCivil.SOLTEIRO, "01001-000", "Rua de teste", "1", null,
                        "Bairro", "Cidade", uf, null, "pessoa@example.test", telefone),
                new AtualizarDadosPessoaisAdmissaoRequest("Pessoa de teste", LocalDate.of(1995, 6, 15),
                        Sexo.FEMININO, EstadoCivil.SOLTEIRO, "01001-000", "Rua de teste", "1", null,
                        "Bairro", "Cidade", uf, null, "pessoa@example.test", telefone),
                new AtualizarDadosPessoaisColaboradorRequest("Pessoa de teste", Sexo.FEMININO,
                        EstadoCivil.SOLTEIRO, "01001-000", "Rua de teste", "1", null,
                        "Bairro", "Cidade", uf, null, "pessoa@example.test", telefone)
        );
    }
}
