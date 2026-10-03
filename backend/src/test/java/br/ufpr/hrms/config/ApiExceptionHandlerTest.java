package br.ufpr.hrms.config;

import static org.assertj.core.api.Assertions.assertThat;

import br.ufpr.hrms.modulo.admissao.exception.CpfJaCadastradoException;
import jakarta.validation.ConstraintViolationException;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ApiExceptionHandlerTest {

    @Test
    void mapsDuplicateCpfToConflictWithoutPersonalData() {
        var response = new ApiExceptionHandler().handleCpfJaCadastrado(new CpfJaCadastradoException());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getTitle()).isEqualTo("CPF já cadastrado");
        assertThat(response.getBody().getDetail()).isEqualTo("Este CPF já está cadastrado no sistema.");
    }

    @Test
    void mapsMethodValidationFailuresToASafeBadRequest() {
        var response = new ApiExceptionHandler().handleConstraintViolation(new ConstraintViolationException(Set.of()));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getTitle()).isEqualTo("Dados inválidos");
        assertThat(response.getBody().getDetail()).isEqualTo("Um ou mais parâmetros são inválidos.");
    }

    @Test
    void mapsDomainAuthorizationFailuresToForbiddenWithoutBody() {
        var response = new ApiExceptionHandler().handleAccessDenied();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isNull();
    }
}
