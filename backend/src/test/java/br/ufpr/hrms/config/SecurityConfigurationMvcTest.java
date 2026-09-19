package br.ufpr.hrms.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufpr.hrms.modulo.colaboradores.service.EmpresaService;
import br.ufpr.hrms.modulo.colaboradores.controller.EmpresaController;
import br.ufpr.hrms.status.StatusController;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.GrantedAuthority;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {StatusController.class, EmpresaController.class})
@ImportAutoConfiguration(ServletWebSecurityAutoConfiguration.class)
@Import(SecurityConfiguration.class)
class SecurityConfigurationMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @MockitoBean
    private EmpresaService empresaService;

    @Test
    void keepsStatusPublicAndRejectsProtectedEndpointWithoutToken() throws Exception {
        mockMvc.perform(get("/api/status"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/empresas"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deniesProtectedEndpointWithInsufficientRole() throws Exception {
        mockMvc.perform(get("/api/empresas").with(jwt()))
                .andExpect(status().isForbidden());
    }

    @Test
    void acceptsDocumentedGestorRhRole() throws Exception {
        mockMvc.perform(get("/api/empresas")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR_RH"))))
                .andExpect(status().isOk());
    }

    @Test
    void extractsRolesOnlyFromSpringBackendClient() {
        Jwt jwtWithCorrectClient = jwtWithResourceAccess(Map.of(
                "spring-backend", Map.of("roles", List.of("GESTOR_RH")),
                "another-client", Map.of("roles", List.of("ADMIN"))
        ));
        Jwt jwtWithOtherClientOnly = jwtWithResourceAccess(Map.of(
                "another-client", Map.of("roles", List.of("GESTOR_RH"))
        ));

        assertThat(applicationRoles(jwtAuthenticationConverter.convert(jwtWithCorrectClient).getAuthorities()))
                .containsExactlyInAnyOrder("ROLE_GESTOR_RH");
        assertThat(applicationRoles(jwtAuthenticationConverter.convert(jwtWithOtherClientOnly).getAuthorities())).isEmpty();
    }

    private Jwt jwtWithResourceAccess(Map<String, Object> resourceAccess) {
        Instant issuedAt = Instant.now();
        return Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plusSeconds(300))
                .claim("iss", "https://volsung.asgard-cloud.net/auth/realms/volsung")
                .claim("aud", List.of("spring-backend"))
                .claim("resource_access", resourceAccess)
                .build();
    }

    private List<String> applicationRoles(Collection<? extends GrantedAuthority> authorities) {
        return authorities.stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .toList();
    }
}
