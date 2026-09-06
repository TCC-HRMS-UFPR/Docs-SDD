package br.ufpr.hrms.modulo.admissao.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufpr.hrms.config.ApiExceptionHandler;
import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoCanceladaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoCriadaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.CriarAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.exception.AdmissaoNaoCancelavelException;
import br.ufpr.hrms.modulo.admissao.exception.CpfJaCadastradoException;
import br.ufpr.hrms.modulo.admissao.service.AdmissaoService;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@ExtendWith(MockitoExtension.class)
class AdmissaoControllerMvcTest {

    @Mock
    private AdmissaoService admissaoService;

    private MockMvc mockMvc;
    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new AdmissaoController(admissaoService))
                .setControllerAdvice(new ApiExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void acceptsMaskedCpfAndReturnsCreatedAdmission() throws Exception {
        when(admissaoService.iniciar(any(CriarAdmissaoRequest.class)))
                .thenReturn(new AdmissaoCriadaResponse(7L, StatusColaborador.ADMISSAO_EM_ANDAMENTO));

        mockMvc.perform(post("/api/admissoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload("111.444.777-35")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.status").value("ADMISSAO_EM_ANDAMENTO"));

        ArgumentCaptor<CriarAdmissaoRequest> captor = ArgumentCaptor.forClass(CriarAdmissaoRequest.class);
        verify(admissaoService).iniciar(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().cpf()).isEqualTo("111.444.777-35");
    }

    @Test
    void rejectsCpfWithArbitraryCharactersBeforeCallingTheService() throws Exception {
        mockMvc.perform(post("/api/admissoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload("111a444b777-35")))
                .andExpect(status().isBadRequest());

        verify(admissaoService, never()).iniciar(any());
    }

    @Test
    void mapsConfirmedDuplicateCpfToConflict() throws Exception {
        when(admissaoService.iniciar(any(CriarAdmissaoRequest.class)))
                .thenThrow(new CpfJaCadastradoException());

        mockMvc.perform(post("/api/admissoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload("11144477735")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("CPF já cadastrado"));
    }

    @Test
    void cancelsAnAdmissionInProgress() throws Exception {
        when(admissaoService.cancelar(7L))
                .thenReturn(new AdmissaoCanceladaResponse(7L, StatusColaborador.CANCELADA));

        mockMvc.perform(post("/api/admissoes/7/cancelamento"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.status").value("CANCELADA"));
    }

    @Test
    void returnsAConflictWhenTryingToCancelAnActiveCollaborator() throws Exception {
        when(admissaoService.cancelar(7L)).thenThrow(new AdmissaoNaoCancelavelException());

        mockMvc.perform(post("/api/admissoes/7/cancelamento"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Admissão não pode ser cancelada"));
    }

    private String validPayload(String cpf) {
        return """
                {
                  "nomeCompleto": "Maria de Souza",
                  "cpf": "%s",
                  "dataNascimento": "1995-06-15",
                  "sexo": "FEMININO",
                  "estadoCivil": "SOLTEIRO",
                  "cep": "01001-000",
                  "logradouro": "Praça da Sé",
                  "numero": "100",
                  "complemento": null,
                  "bairro": "Sé",
                  "cidade": "São Paulo",
                  "uf": "SP"
                }
                """.formatted(cpf);
    }
}
