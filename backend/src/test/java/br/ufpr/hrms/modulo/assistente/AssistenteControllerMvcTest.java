package br.ufpr.hrms.modulo.assistente;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import br.ufpr.hrms.config.SecurityConfiguration;
import br.ufpr.hrms.config.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AssistenteController.class)
@ImportAutoConfiguration(ServletWebSecurityAutoConfiguration.class)
@Import({SecurityConfiguration.class, ApiExceptionHandler.class})
class AssistenteControllerMvcTest {
    @Autowired MockMvc mvc;
    @MockitoBean AssistenteService service;
    static final String CORPO = """
        {"mensagem":"Explique o catálogo", "historico":[], "contexto":{"contratoId":null,"variavelAlvo":null}}
        """;
    @Test void exigeAutenticacaoENegaPerfisNaoRh() throws Exception {
        mvc.perform(post("/api/assistente/mensagens").contentType(MediaType.APPLICATION_JSON).content(CORPO)).andExpect(status().isUnauthorized());
        for (var role : java.util.List.of("FUNCIONARIO", "GESTOR", "ADMIN"))
            mvc.perform(post("/api/assistente/mensagens").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role)))
                    .contentType(MediaType.APPLICATION_JSON).content(CORPO)).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }
    @Test void permiteAmbosPerfisRhComRespostaNaoCacheavel() throws Exception {
        when(service.responder(anyString(), any())).thenReturn(new AssistenteDtos.Resposta(AssistenteDtos.TipoResposta.EXPLICACAO,
                "Catálogo fictício.", null, java.util.List.of(), java.util.List.of(), java.util.List.of()));
        for (var role : java.util.List.of("FUNCIONARIO_RH", "GESTOR_RH"))
            mvc.perform(post("/api/assistente/mensagens").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role)))
                    .contentType(MediaType.APPLICATION_JSON).content(CORPO)).andExpect(status().isOk())
                    .andExpect(header().string("Cache-Control", "no-store")).andExpect(jsonPath("$.tipo").value("EXPLICACAO"));
    }
    @Test void limitaCorpoInclusiveSemContentLengthEValidaDto() throws Exception {
        // O catálogo vem do servidor: campos do formato antigo (origem, variaveis, rubricas) são recusados.
        for (var corpo : java.util.List.of("{}", CORPO.replace("Explique o catálogo", "a".repeat(4001)),
                CORPO.replace("\"contratoId\":null", "\"contratoId\":0"),
                CORPO.replace("\"contratoId\":null", "\"origem\":\"SERVIDOR\",\"contratoId\":null"),
                CORPO.replace("\"historico\":[]", "\"historico\":[null]"),
                CORPO.replace("\"variavelAlvo\":null", "\"variavelAlvo\":\"#INSS\""),
                CORPO.replace("\"variavelAlvo\":null", "\"variavelAlvo\":\"inss\"")))
            mvc.perform(post("/api/assistente/mensagens").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_FUNCIONARIO_RH")))
                    .contentType(MediaType.APPLICATION_JSON).content(corpo)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").exists());
        mvc.perform(post("/api/assistente/mensagens").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR_RH")))
                .contentType(MediaType.APPLICATION_JSON).content(" ".repeat(65537))).andExpect(status().is(413));
        verifyNoInteractions(service);
    }
}
