package br.ufpr.hrms.config;

import static org.assertj.core.api.Assertions.assertThat;

import br.ufpr.hrms.modulo.admissao.exception.CpfJaCadastradoException;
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
}
