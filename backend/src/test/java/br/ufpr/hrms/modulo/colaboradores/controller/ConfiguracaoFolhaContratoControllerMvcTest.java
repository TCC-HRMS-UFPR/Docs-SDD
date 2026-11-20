package br.ufpr.hrms.modulo.colaboradores.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufpr.hrms.config.SecurityConfiguration;
import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.colaboradores.DTO.ConfiguracaoFolhaContratoResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.EntradaContratualRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.EntradaContratualResponse;
import br.ufpr.hrms.modulo.colaboradores.service.ConfiguracaoFolhaContratoService;
import br.ufpr.hrms.modulo.folha_pagamento.exception.RegraFolhaPagamentoException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = ConfiguracaoFolhaContratoController.class)
@ImportAutoConfiguration(ServletWebSecurityAutoConfiguration.class)
@Import(SecurityConfiguration.class)
class ConfiguracaoFolhaContratoControllerMvcTest {

    private static final String BASE = "/api/colaboradores/7/contrato/configuracao-folha";
    private static final String MATRICULA = "MAT-0001";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ConfiguracaoFolhaContratoService service;

    @Test
    void resolvesTheCurrentContractFromTheColaboradorId() throws Exception {
        when(service.matriculaDoContratoVigente(7L)).thenReturn(MATRICULA);
        when(service.buscar(MATRICULA)).thenReturn(new ConfiguracaoFolhaContratoResponse(MATRICULA, List.of(), List.of()));

        mockMvc.perform(get(BASE).with(papel("FUNCIONARIO_RH")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matricula").value(MATRICULA));

        when(service.matriculaDoContratoVigente(8L)).thenThrow(new RecursoNaoEncontradoException("Contrato vigente"));
        mockMvc.perform(get("/api/colaboradores/8/contrato/configuracao-folha").with(papel("FUNCIONARIO_RH")))
                .andExpect(status().isNotFound());
    }

    @Test
    void onlyHrRolesConfigureThePayroll() throws Exception {
        for (String papel : List.of("FUNCIONARIO", "GESTOR", "ADMIN")) {
            mockMvc.perform(get(BASE).with(papel(papel))).andExpect(status().isForbidden());
        }
        verifyNoInteractions(service);
    }

    @Test
    void addsAValueWithLocationAndRejectsInvalidOnesBeforeTheService() throws Exception {
        when(service.matriculaDoContratoVigente(7L)).thenReturn(MATRICULA);
        when(service.adicionarEntrada(eq(MATRICULA), any(EntradaContratualRequest.class)))
                .thenReturn(new EntradaContratualResponse(30L, 4L, "ADICIONAL", new BigDecimal("250.00")));

        mockMvc.perform(post(BASE + "/entradas-contratuais").with(papel("GESTOR_RH"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idVariavel\":4,\"valor\":250.00}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost" + BASE + "/entradas-contratuais/30"));

        mockMvc.perform(patch(BASE + "/entradas-contratuais/30").with(papel("GESTOR_RH"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":-1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refusesAValueForTheReservedRemuneracaoWith422() throws Exception {
        when(service.matriculaDoContratoVigente(7L)).thenReturn(MATRICULA);
        when(service.adicionarEntrada(eq(MATRICULA), any(EntradaContratualRequest.class)))
                .thenThrow(new RegraFolhaPagamentoException("REMUNERACAO vem do contrato"));

        mockMvc.perform(post(BASE + "/entradas-contratuais").with(papel("FUNCIONARIO_RH"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idVariavel\":1,\"valor\":5000.00}"))
                .andExpect(status().is(422));
    }

    @Test
    void deletesAssociationsLogically() throws Exception {
        when(service.matriculaDoContratoVigente(7L)).thenReturn(MATRICULA);

        mockMvc.perform(delete(BASE + "/associacoes-calculo/12").with(papel("FUNCIONARIO_RH")))
                .andExpect(status().isNoContent());
        verify(service).excluirAssociacao(MATRICULA, 12L);
    }

    private static JwtRequestPostProcessor papel(String papel) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + papel));
    }
}
