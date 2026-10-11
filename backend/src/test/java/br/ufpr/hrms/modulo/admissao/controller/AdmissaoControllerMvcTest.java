package br.ufpr.hrms.modulo.admissao.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufpr.hrms.config.ApiExceptionHandler;
import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoCanceladaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoCriadaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoEfetivadaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AtualizarContratoAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.ContratoAdmissaoResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AtualizarDependentesAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.CriarAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.DependentesAdmissaoResponse;
import br.ufpr.hrms.modulo.admissao.exception.AdmissaoNaoCancelavelException;
import br.ufpr.hrms.modulo.admissao.exception.AdmissaoNaoEditavelException;
import br.ufpr.hrms.modulo.admissao.exception.CpfJaCadastradoException;
import br.ufpr.hrms.modulo.admissao.service.AdmissaoService;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.colaboradores.model.TipoContrato;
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
    void rejectsAnImpossibleDateWithoutCallingTheService() throws Exception {
        mockMvc.perform(post("/api/admissoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload("11144477735").replace("1995-06-15", "1995-02-30")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dados inválidos"))
                .andExpect(jsonPath("$.detail").value("Não foi possível ler os dados. Verifique os formatos, números e datas informados."));
        verify(admissaoService, never()).iniciar(any());
    }

    @Test
    void rejectsAnInvalidUfWithAPortugueseMessageWithoutCallingTheService() throws Exception {
        mockMvc.perform(post("/api/admissoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload("11144477735").replace("\"SP\"", "\"ZZ\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dados inválidos"))
                .andExpect(jsonPath("$.detail").value("Informe uma UF brasileira válida"));
        verify(admissaoService, never()).iniciar(any());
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

    @Test
    void updatesDependentListForAnAdmissionInProgress() throws Exception {
        when(admissaoService.atualizarDependentes(any(Long.class), any(AtualizarDependentesAdmissaoRequest.class)))
                .thenReturn(new DependentesAdmissaoResponse(
                        7L,
                        StatusColaborador.ADMISSAO_EM_ANDAMENTO,
                        java.util.List.of()
                ));

        mockMvc.perform(put("/api/admissoes/7/dependentes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dependentes": [
                                    {
                                      "nomeCompleto": "Ana de Souza",
                                      "cpf": "390.533.447-05",
                                      "dataNascimento": "2018-04-10",
                                      "grauParentesco": "FILHO_A",
                                      "incideIrrf": true,
                                      "elegivelSalarioFamilia": true
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.admissaoId").value(7))
                .andExpect(jsonPath("$.status").value("ADMISSAO_EM_ANDAMENTO"));

        verify(admissaoService).atualizarDependentes(org.mockito.ArgumentMatchers.eq(7L), any());
    }

    @Test
    void rejectsAnInvalidDependentBeforeCallingTheService() throws Exception {
        mockMvc.perform(put("/api/admissoes/7/dependentes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dependentes": [
                                    {
                                      "nomeCompleto": "Ana de Souza",
                                      "cpf": "390a533b447-05",
                                      "dataNascimento": "2018-04-10",
                                      "grauParentesco": "FILHO_A",
                                      "incideIrrf": true,
                                      "elegivelSalarioFamilia": true
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(admissaoService, never()).atualizarDependentes(org.mockito.ArgumentMatchers.anyLong(), any());
    }

    @Test
    void mapsAnAttemptToChangeACancelledAdmissionToConflict() throws Exception {
        when(admissaoService.atualizarDependentes(any(Long.class), any(AtualizarDependentesAdmissaoRequest.class)))
                .thenThrow(new AdmissaoNaoEditavelException());

        mockMvc.perform(put("/api/admissoes/7/dependentes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dependentes\": []}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Admissão não pode ser alterada"));
    }

    @Test
    void usesAnOperationNeutralMessageWhenAContractCannotBeEdited() throws Exception {
        when(admissaoService.atualizarContrato(any(Long.class), any(AtualizarContratoAdmissaoRequest.class)))
                .thenThrow(new AdmissaoNaoEditavelException());

        mockMvc.perform(put("/api/admissoes/7/contrato")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validContractPayload()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Somente admissões em andamento podem ser alteradas."));
    }

    @Test
    void acceptsTheContractDraftAndKeepsTheAdmissionInProgress() throws Exception {
        when(admissaoService.atualizarContrato(any(Long.class), any(AtualizarContratoAdmissaoRequest.class)))
                .thenReturn(new ContratoAdmissaoResponse(
                        12L,
                        null,
                        TipoContrato.CLT_PRAZO_INDETERMINADO,
                        java.time.LocalDate.of(2026, 10, 1),
                        null,
                        new java.math.BigDecimal("3500.00"),
                        false,
                        StatusContrato.EM_ADMISSAO,
                        8L,
                        9L,
                        10L,
                        java.util.List.of()
                ));

        mockMvc.perform(put("/api/admissoes/7/contrato")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validContractPayload()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.status").value("EM_ADMISSAO"))
                .andExpect(jsonPath("$.matricula").doesNotExist());

        verify(admissaoService).atualizarContrato(org.mockito.ArgumentMatchers.eq(7L), any());
    }

    @Test
    void rejectsAnAdmissionWithoutValidPersonalEmailBeforeCallingTheService() throws Exception {
        mockMvc.perform(post("/api/admissoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload("111.444.777-35").replace("maria.souza@example.com", "email-invalido")))
                .andExpect(status().isBadRequest());

        verify(admissaoService, never()).iniciar(any());
    }

    @Test
    void finalizationConfirmsAccessInstructionsWithoutExposingTheTemporaryPassword() throws Exception {
        when(admissaoService.efetivar(7L)).thenReturn(new AdmissaoEfetivadaResponse(
                7L,
                StatusColaborador.ATIVO,
                12L,
                "MAT-00000012"
        ));

        mockMvc.perform(post("/api/admissoes/7/efetivacao"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Cache-Control", "no-store, private"))
                .andExpect(jsonPath("$.matricula").value("MAT-00000012"))
                .andExpect(jsonPath("$.senhaInicialTemporaria").doesNotExist());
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
                  "uf": "SP",
                  "emailPessoal": "maria.souza@example.com"
                }
                """.formatted(cpf);
    }

    private String validContractPayload() {
        return """
                {
                  "cargoId": 8,
                  "departamentoId": 9,
                  "jornadaTrabalhoId": 10,
                  "tipoContrato": "CLT_PRAZO_INDETERMINADO",
                  "dataAdmissao": "2026-10-01",
                  "dataTerminoPrevista": null,
                  "remuneracaoAtual": 3500.00,
                  "clausulaAssecuratoria": false,
                  "rubricaIds": []
                }
                """;
    }
}
