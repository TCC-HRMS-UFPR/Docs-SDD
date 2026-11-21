package br.ufpr.hrms.modulo.folha_pagamento.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufpr.hrms.modulo.folha_pagamento.exception.JustificativaInvalidaException;
import br.ufpr.hrms.config.SecurityConfiguration;
import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.CompetenciaRequest;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.CompetenciaResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.FluxoCalculoResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.FolhaPagamentoResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.UploadResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.VariavelRequest;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.VariavelResponse;
import br.ufpr.hrms.modulo.folha_pagamento.exception.ConflitoFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.exception.RegraFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusUpload;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.service.CompetenciaService;
import br.ufpr.hrms.modulo.folha_pagamento.service.MotorService;
import br.ufpr.hrms.modulo.folha_pagamento.service.ProcessamentoFolhaService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {
        FluxoCalculoController.class,
        VariavelController.class,
        CompetenciaController.class,
        UploadController.class,
        MinhasFolhasController.class
})
@ImportAutoConfiguration(ServletWebSecurityAutoConfiguration.class)
@Import(SecurityConfiguration.class)
class FolhaPagamentoControllerMvcTest {

    private static final String FLUXO = "FOLHA_PAGAMENTO";
    private static final String BASE = "/api/fluxos-calculo/" + FLUXO;
    private static final TipoCompetencia ORDINARIA = TipoCompetencia.ORDINARIA;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MotorService motorService;

    @MockitoBean
    private CompetenciaService competenciaService;

    @MockitoBean
    private ProcessamentoFolhaService processamentoFolhaService;

    @Test
    void flowsAreReadOnlyAndRestrictedToHr() throws Exception {
        when(motorService.listarFluxos()).thenReturn(List.of(new FluxoCalculoResponse(FLUXO, true)));

        mockMvc.perform(get("/api/fluxos-calculo").with(papel("FUNCIONARIO_RH")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value(FLUXO));
        for (String papel : List.of("FUNCIONARIO", "GESTOR", "ADMIN")) {
            mockMvc.perform(get("/api/fluxos-calculo").with(papel(papel))).andExpect(status().isForbidden());
        }
        mockMvc.perform(get("/api/fluxos-calculo")).andExpect(status().isUnauthorized());
    }

    @Test
    void onlyGestorRhChangesVariablesAndCreationReturnsLocation() throws Exception {
        String corpo = """
                {"nome":"HORAS_EXTRAS","tipo":"ENTRADA","flagObrigatoria":true}
                """;
        mockMvc.perform(post(BASE + "/variaveis").with(papel("FUNCIONARIO_RH"))
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isForbidden());
        verify(motorService, never()).criar(any(), any());

        when(motorService.criar(eq(FLUXO), any(VariavelRequest.class))).thenReturn(
                new VariavelResponse(5L, "HORAS_EXTRAS", TipoVariavel.ENTRADA, null, true, null));
        mockMvc.perform(post(BASE + "/variaveis").with(papel("GESTOR_RH"))
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost" + BASE + "/variaveis/5"))
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void hrReadsVariablesFilteredByType() throws Exception {
        when(motorService.listar(FLUXO, TipoVariavel.ENTRADA)).thenReturn(List.of());

        mockMvc.perform(get(BASE + "/variaveis").param("tipo", "ENTRADA").with(papel("FUNCIONARIO_RH")))
                .andExpect(status().isOk());
        verify(motorService).listar(FLUXO, TipoVariavel.ENTRADA);
        mockMvc.perform(get(BASE + "/variaveis").param("tipo", "OUTRO").with(papel("FUNCIONARIO_RH")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void mapsEngineAndStateErrorsTo422And409() throws Exception {
        doThrow(new ConflitoFolhaPagamentoException("em uso")).when(motorService).excluir(FLUXO, 9L);
        mockMvc.perform(delete(BASE + "/variaveis/9").with(papel("GESTOR_RH")))
                .andExpect(status().isConflict());

        when(motorService.atualizar(eq(FLUXO), eq(9L), any())).thenThrow(new RegraFolhaPagamentoException("ciclo"));
        mockMvc.perform(put(BASE + "/variaveis/9").with(papel("GESTOR_RH"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"A","tipo":"CALCULO","expressao":"#A + 1"}
                                """))
                .andExpect(status().is(422));
    }

    @Test
    void hrCreatesACompetenciaWithoutTypeAndGetsItsAnoMesLocation() throws Exception {
        when(competenciaService.criar(eq(FLUXO), any(CompetenciaRequest.class))).thenReturn(competencia());

        mockMvc.perform(post(BASE + "/competencias").with(papel("FUNCIONARIO_RH"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ano":2026,"mes":"DEZEMBRO"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost" + BASE + "/competencias/2026-12"));
    }

    @Test
    void parsesAnoMesAndRejectsInvalidOnes() throws Exception {
        when(competenciaService.buscar(FLUXO, 2026, Mes.MARCO, ORDINARIA)).thenReturn(competencia());

        mockMvc.perform(get(BASE + "/competencias/2026-03").with(papel("GESTOR_RH")))
                .andExpect(status().isOk());
        for (String invalida : List.of("2026-13", "2026-3", "dez-2026")) {
            mockMvc.perform(get(BASE + "/competencias/" + invalida).with(papel("GESTOR_RH")))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void onlyGestorRhChangesTheCompetenciaStatusAndDeletesIt() throws Exception {
        String corpo = """
                {"status":"FECHADA"}
                """;
        mockMvc.perform(patch(BASE + "/competencias/2026-12").with(papel("FUNCIONARIO_RH"))
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete(BASE + "/competencias/2026-12").with(papel("FUNCIONARIO_RH")))
                .andExpect(status().isForbidden());
        mockMvc.perform(put(BASE + "/competencias/2026-12/upload-utilizado").with(papel("FUNCIONARIO_RH"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"idUpload\":3}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(competenciaService);

        when(competenciaService.alterarStatus(FLUXO, 2026, Mes.DEZEMBRO, ORDINARIA, StatusCompetencia.FECHADA, null))
                .thenReturn(competencia());
        mockMvc.perform(patch(BASE + "/competencias/2026-12").with(papel("GESTOR_RH"))
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk());
        mockMvc.perform(patch(BASE + "/competencias/2026-12").with(papel("GESTOR_RH"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        // Reabertura: a justificativa chega ao serviço; sem ela o serviço recusa com 400.
        when(competenciaService.alterarStatus(FLUXO, 2026, Mes.DEZEMBRO, ORDINARIA, StatusCompetencia.CALCULADA,
                "Faltou o adicional noturno do Bruno.")).thenReturn(competencia());
        mockMvc.perform(patch(BASE + "/competencias/2026-12").with(papel("GESTOR_RH"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CALCULADA\",\"justificativa\":\"Faltou o adicional noturno do Bruno.\"}"))
                .andExpect(status().isOk());
        when(competenciaService.alterarStatus(FLUXO, 2026, Mes.DEZEMBRO, ORDINARIA, StatusCompetencia.CALCULADA, null))
                .thenThrow(new JustificativaInvalidaException("Informe a justificativa da reabertura."));
        mockMvc.perform(patch(BASE + "/competencias/2026-12").with(papel("GESTOR_RH"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CALCULADA\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Justificativa inválida"));
        mockMvc.perform(patch(BASE + "/competencias/2026-12").with(papel("GESTOR_RH"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CALCULADA\",\"justificativa\":\"" + "x".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest());

        // Alteração concorrente (@Version): 409 sem detalhes internos.
        when(competenciaService.alterarStatus(FLUXO, 2026, Mes.DEZEMBRO, ORDINARIA, StatusCompetencia.PUBLICADA, null))
                .thenThrow(new org.springframework.orm.ObjectOptimisticLockingFailureException(
                        "StatusCompetenciaFluxoCalculo", 1L));
        mockMvc.perform(patch(BASE + "/competencias/2026-12").with(papel("GESTOR_RH"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"PUBLICADA\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Alteração concorrente"));
    }

    @Test
    void hrUploadsInputsAndInvalidValuesNeverReachTheService() throws Exception {
        when(processamentoFolhaService.registrarUpload(eq(FLUXO), eq(2026), eq(Mes.DEZEMBRO), eq(ORDINARIA), anyList()))
                .thenReturn(new UploadResponse(11L, OffsetDateTime.now(), 1L, "Maria", StatusUpload.CALCULANDO,
                        null, List.of("MAT-0002")));

        mockMvc.perform(post(BASE + "/competencias/2026-12/uploads").with(papel("FUNCIONARIO_RH"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [{"matricula":"MAT-0001","entradas":{"HORAS_EXTRAS":5.50}}]
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location",
                        "http://localhost" + BASE + "/competencias/2026-12/uploads/11"))
                .andExpect(jsonPath("$.status").value("CALCULANDO"))
                .andExpect(jsonPath("$.contratosAusentes[0]").value("MAT-0002"));

        for (String invalido : List.of(
                "[]",
                "[{\"matricula\":\"MAT-0001\",\"entradas\":{\"HORAS_EXTRAS\":-1}}]",
                "[{\"matricula\":\"MAT-0001\",\"entradas\":{\"HORAS_EXTRAS\":1.005}}]",
                "[{\"matricula\":\"\",\"entradas\":{}}]")) {
            mockMvc.perform(post(BASE + "/competencias/2026-12/uploads").with(papel("GESTOR_RH"))
                            .contentType(MediaType.APPLICATION_JSON).content(invalido))
                    .andExpect(status().isBadRequest());
        }
        verify(processamentoFolhaService, org.mockito.Mockito.times(1)).registrarUpload(any(), any(), any(), any(), any());

        // O corpo é validado antes do papel (como nos demais controllers); com corpo válido, 403.
        mockMvc.perform(post(BASE + "/competencias/2026-12/uploads").with(papel("GESTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"matricula\":\"MAT-0001\",\"entradas\":{}}]"))
                .andExpect(status().isForbidden());
    }

    @Test
    void readsOneContractsPayrollAndReturns404ForUploadsOfAnotherCompetencia() throws Exception {
        when(processamentoFolhaService.buscarFolha(FLUXO, 2026, Mes.DEZEMBRO, ORDINARIA, 11L, "MAT-0001"))
                .thenReturn(folha());
        when(processamentoFolhaService.listarFolhas(FLUXO, 2026, Mes.NOVEMBRO, ORDINARIA, 11L))
                .thenThrow(new RecursoNaoEncontradoException("Upload"));

        mockMvc.perform(get(BASE + "/competencias/2026-12/uploads/11/folhas/MAT-0001").with(papel("FUNCIONARIO_RH")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salarioLiquido").value(2745.00));
        mockMvc.perform(get(BASE + "/competencias/2026-11/uploads/11/folhas").with(papel("FUNCIONARIO_RH")))
                .andExpect(status().isNotFound());
    }

    @Test
    void everyNonAdminRoleReadsItsOwnPublishedPayslips() throws Exception {
        when(processamentoFolhaService.buscarMinhasFolhas(2026, Mes.DEZEMBRO)).thenReturn(List.of(folha()));

        for (String papel : List.of("FUNCIONARIO", "GESTOR", "FUNCIONARIO_RH", "GESTOR_RH")) {
            mockMvc.perform(get("/api/eu/minhas-folhas/competencias/2026-12").with(papel(papel)))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Cache-Control", "no-store"))
                    .andExpect(jsonPath("$[0].matricula").value("MAT-0001"));
        }
        mockMvc.perform(get("/api/eu/minhas-folhas/competencias").with(papel("ADMIN")))
                .andExpect(status().isForbidden());

        // Usuário com papel, mas fora da convenção colaborador-{id}.
        when(processamentoFolhaService.listarMinhasCompetencias())
                .thenThrow(new AccessDeniedException("Só colaboradores"));
        mockMvc.perform(get("/api/eu/minhas-folhas/competencias").with(papel("FUNCIONARIO")))
                .andExpect(status().isForbidden());
    }

    private static JwtRequestPostProcessor papel(String papel) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + papel));
    }

    private static CompetenciaResponse competencia() {
        return new CompetenciaResponse(2026, Mes.DEZEMBRO, ORDINARIA, StatusCompetencia.ABERTA, null, null, null);
    }

    private static FolhaPagamentoResponse folha() {
        return new FolhaPagamentoResponse("MAT-0001", List.of(), List.of(), List.of(), List.of(),
                new BigDecimal("3050.00"), new BigDecimal("305.00"), new BigDecimal("2745.00"));
    }
}
