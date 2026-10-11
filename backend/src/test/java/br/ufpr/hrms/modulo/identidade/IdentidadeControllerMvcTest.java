package br.ufpr.hrms.modulo.identidade;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.Mockito.*;
import br.ufpr.hrms.config.SecurityConfiguration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {PermissoesController.class, SegurancaContaController.class})
@ImportAutoConfiguration(ServletWebSecurityAutoConfiguration.class)
@Import(SecurityConfiguration.class)
class IdentidadeControllerMvcTest {
    @Autowired MockMvc mvc;
    @MockitoBean PermissoesService permissoes;
    @MockitoBean SegurancaContaService seguranca;
    @Test
    void exigeAutenticacao() throws Exception {
        mvc.perform(get("/api/conta/credenciais")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/colaboradores/7/perfis")).andExpect(status().isUnauthorized());
    }
    @Test
    void leituraEMutacaoDePerfisExigemGestorRh() throws Exception {
        for (String role : List.of("FUNCIONARIO", "GESTOR", "FUNCIONARIO_RH", "ADMIN")) {
            var auth = jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
            mvc.perform(get("/api/colaboradores/7/perfis").with(auth)).andExpect(status().isForbidden());
            mvc.perform(put("/api/colaboradores/7/perfis/GESTOR").with(auth)).andExpect(status().isForbidden());
            mvc.perform(delete("/api/colaboradores/7/perfis/GESTOR").with(auth)).andExpect(status().isForbidden());
        }
        verifyNoInteractions(permissoes);
    }
    @Test
    void naoAceitaUsuarioAlvoParaConsultarCredenciaisDaConta() throws Exception {
        when(seguranca.consultar("eu")).thenReturn(List.of(new IdentidadeGateway.Credencial("pk-id", "webauthn-passwordless", "Minha chave", 1L)));
        mvc.perform(get("/api/conta/credenciais").param("usuarioId", "outro").with(jwt().jwt(j -> j.subject("eu"))))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$[0].userLabel").value("Minha chave"))
                .andExpect(jsonPath("$[0].secretData").doesNotExist())
                .andExpect(jsonPath("$[0].credentialData").doesNotExist());
        verify(seguranca).consultar("eu");
    }
    @Test
    void usaSubjectComoAtorNaMutacaoAutorizada() throws Exception {
        mvc.perform(put("/api/colaboradores/7/perfis/GESTOR")
                .with(jwt().jwt(j -> j.subject("eu")).authorities(new SimpleGrantedAuthority("ROLE_GESTOR_RH"))))
                .andExpect(status().isOk());
        verify(permissoes).alterar(7L, "GESTOR", true, "eu");
    }
}
