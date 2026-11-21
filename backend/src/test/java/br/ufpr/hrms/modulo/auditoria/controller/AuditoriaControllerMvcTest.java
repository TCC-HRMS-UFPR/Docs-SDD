package br.ufpr.hrms.modulo.auditoria.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufpr.hrms.config.SecurityConfiguration;
import br.ufpr.hrms.modulo.auditoria.DTO.EventoAuditoriaResponse;
import br.ufpr.hrms.modulo.auditoria.DTO.PaginaEventosAuditoriaResponse;
import br.ufpr.hrms.modulo.auditoria.service.ConsultaAuditoriaService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AuditoriaController.class)
@ImportAutoConfiguration(ServletWebSecurityAutoConfiguration.class)
@Import(SecurityConfiguration.class)
class AuditoriaControllerMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ConsultaAuditoriaService consultaAuditoriaService;

    @Test
    void onlyGestorRhReadsTheAuditTrail() throws Exception {
        for (String papel : List.of("FUNCIONARIO", "GESTOR", "FUNCIONARIO_RH", "ADMIN")) {
            mockMvc.perform(get("/api/auditoria/eventos").with(papel(papel))).andExpect(status().isForbidden());
        }
        mockMvc.perform(get("/api/auditoria/eventos")).andExpect(status().isUnauthorized());
        verifyNoInteractions(consultaAuditoriaService);
    }

    @Test
    void returnsAPageWithTheReopeningJustification() throws Exception {
        when(consultaAuditoriaService.listar(0, 20)).thenReturn(new PaginaEventosAuditoriaResponse(List.of(
                new EventoAuditoriaResponse(7L, Instant.parse("2026-11-21T13:00:00Z"), "sub-helena", "Helena Duarte Martins",
                        "REABRIR_COMPETENCIA", "StatusCompetenciaFluxoCalculo", 3L,
                        "Faltou o adicional noturno do Bruno.")), 0, 20, 1, 1));

        mockMvc.perform(get("/api/auditoria/eventos").with(papel("GESTOR_RH")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(1))
                .andExpect(jsonPath("$.itens[0].nomeAtor").value("Helena Duarte Martins"))
                .andExpect(jsonPath("$.itens[0].detalhe").value("Faltou o adicional noturno do Bruno."));
    }

    private static JwtRequestPostProcessor papel(String papel) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + papel));
    }
}
