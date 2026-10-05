package br.ufpr.hrms.modulo.admissao.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoCriadaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.CriarAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.DisponibilidadeCpfResponse;
import br.ufpr.hrms.modulo.admissao.service.AdmissaoService;
import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class AdmissaoControllerTest {

    @Mock
    private AdmissaoService admissaoService;

    @InjectMocks
    private AdmissaoController admissaoController;

    @Test
    void createsAdmissionWithCreatedStatus() {
        CriarAdmissaoRequest request = validRequest();
        AdmissaoCriadaResponse response = new AdmissaoCriadaResponse(7L, StatusColaborador.ADMISSAO_EM_ANDAMENTO);
        when(admissaoService.iniciar(request)).thenReturn(response);

        var created = admissaoController.iniciar(request);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody()).isEqualTo(response);
        verify(admissaoService).iniciar(request);
    }

    @Test
    void returnsCpfAvailability() {
        when(admissaoService.verificarDisponibilidadeCpf("111.444.777-35"))
                .thenReturn(new DisponibilidadeCpfResponse(true));

        var response = admissaoController.verificarDisponibilidadeCpf("111.444.777-35");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(new DisponibilidadeCpfResponse(true));
        verify(admissaoService).verificarDisponibilidadeCpf("111.444.777-35");
    }

    private CriarAdmissaoRequest validRequest() {
        return new CriarAdmissaoRequest(
                "Maria de Souza",
                "111.444.777-35",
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
