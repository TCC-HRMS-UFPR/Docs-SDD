package br.ufpr.hrms.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufpr.hrms.modulo.admissao.controller.AdmissaoController;
import br.ufpr.hrms.modulo.admissao.service.AdmissaoService;
import br.ufpr.hrms.modulo.colaboradores.controller.CargoController;
import br.ufpr.hrms.modulo.colaboradores.controller.ColaboradorController;
import br.ufpr.hrms.modulo.colaboradores.controller.DepartamentoController;
import br.ufpr.hrms.modulo.colaboradores.service.EmpresaService;
import br.ufpr.hrms.modulo.colaboradores.controller.EmpresaController;
import br.ufpr.hrms.modulo.colaboradores.controller.EstabelecimentoController;
import br.ufpr.hrms.modulo.colaboradores.controller.JornadaTrabalhoController;
import br.ufpr.hrms.modulo.colaboradores.service.CargoService;
import br.ufpr.hrms.modulo.colaboradores.service.DepartamentoService;
import br.ufpr.hrms.modulo.colaboradores.service.EstabelecimentoService;
import br.ufpr.hrms.modulo.colaboradores.service.JornadaTrabalhoService;
import br.ufpr.hrms.modulo.colaboradores.service.GestaoColaboradorService;
import br.ufpr.hrms.modulo.documentos.controller.DocumentoAdmissaoController;
import br.ufpr.hrms.modulo.documentos.service.DocumentoAdmissaoService;
import br.ufpr.hrms.modulo.folha_de_pagamento.controller.RubricaController;
import br.ufpr.hrms.modulo.folha_de_pagamento.service.RubricaService;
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
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {
        StatusController.class,
        EmpresaController.class,
        EstabelecimentoController.class,
        DepartamentoController.class,
        CargoController.class,
        JornadaTrabalhoController.class,
        RubricaController.class,
        AdmissaoController.class,
        ColaboradorController.class,
        DocumentoAdmissaoController.class
})
@ImportAutoConfiguration(ServletWebSecurityAutoConfiguration.class)
@Import(SecurityConfiguration.class)
class SecurityConfigurationMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @MockitoBean
    private EmpresaService empresaService;

    @MockitoBean
    private EstabelecimentoService estabelecimentoService;

    @MockitoBean
    private DepartamentoService departamentoService;

    @MockitoBean
    private CargoService cargoService;

    @MockitoBean
    private JornadaTrabalhoService jornadaTrabalhoService;

    @MockitoBean
    private RubricaService rubricaService;

    @MockitoBean
    private AdmissaoService admissaoService;

    @MockitoBean
    private GestaoColaboradorService gestaoColaboradorService;

    @MockitoBean
    private DocumentoAdmissaoService documentoAdmissaoService;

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
    void rejectsFractionalHoursInsteadOfTruncatingThem() throws Exception {
        mockMvc.perform(post("/api/jornadas-trabalho")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR_RH")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"descricao":"Jornada de teste","horasSemanais":44.5,"horasMensais":220}
                                """))
                .andExpect(status().isBadRequest());
        org.mockito.Mockito.verify(jornadaTrabalhoService, org.mockito.Mockito.never()).criar(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void allowsRhToReadTheAdmissionCatalogs() throws Exception {
        for (String endpoint : List.of(
                "/api/estabelecimentos",
                "/api/departamentos",
                "/api/cargos",
                "/api/jornadas-trabalho",
                "/api/rubricas"
        )) {
            mockMvc.perform(get(endpoint).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_FUNCIONARIO_RH"))))
                    .andExpect(status().isOk());
            mockMvc.perform(get(endpoint).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR_RH"))))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void keepsNonAdmissionCatalogsRestrictedToGestorRh() throws Exception {
        mockMvc.perform(get("/api/empresas").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_FUNCIONARIO_RH"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/empresas").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR_RH"))))
                .andExpect(status().isOk());
    }

    @Test
    void deniesFuncionarioRhWhenWritingAdmissionCatalogs() throws Exception {
        Map<String, String> requests = Map.of(
                "/api/estabelecimentos", "{\"nomeEstabelecimento\":\"Matriz\",\"cnpj\":\"12345678000195\",\"empresaId\":1}",
                "/api/departamentos", "{\"nomeDepartamento\":\"Pessoas\",\"centroCusto\":\"PES-001\",\"estabelecimentoId\":1}",
                "/api/cargos", "{\"titulo\":\"Analista\",\"pisoSalarial\":3000,\"tetoSalarial\":5000}",
                "/api/jornadas-trabalho", "{\"descricao\":\"44 horas\",\"horasSemanais\":44,\"horasMensais\":220}"
        );

        for (Map.Entry<String, String> request : requests.entrySet()) {
            mockMvc.perform(post(request.getKey())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(request.getValue())
                            .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_FUNCIONARIO_RH"))))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void allowsGestorRhWhenWritingEmpresaAndCargoCatalogs() throws Exception {
        mockMvc.perform(post("/api/empresas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial":"Volsung Tecnologia Ltda.",
                                  "cnpjPrincipal":"12345678000195",
                                  "enquadramentoTributario":"Lucro Presumido",
                                  "aliquotaRat":2,
                                  "fatorFap":1
                                }
                                """)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR_RH"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/cargos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "titulo":"Analista de RH",
                                  "pisoSalarial":3000,
                                  "tetoSalarial":5000,
                                  "ativo":true
                                }
                                """)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR_RH"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/jornadas-trabalho")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "descricao":"44 horas semanais",
                                  "horasSemanais":44,
                                  "horasMensais":220,
                                  "ativo":true
                                }
                                """)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR_RH"))))
                .andExpect(status().isCreated());
    }

    @Test
    void deniesFuncionarioRhWhenWritingRubricas() throws Exception {
        mockMvc.perform(post("/api/rubricas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "descricao":"Vale-transporte",
                                  "tipo":"DESCONTO",
                                  "tipoValor":"VALOR_FIXO",
                                  "valorFixo":100.00,
                                  "incideInss":false,
                                  "incideFgts":false,
                                  "incideIrrf":false
                                }
                                """)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_FUNCIONARIO_RH"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void allowsOnlyRhRolesToOperateAdmissions() throws Exception {
        mockMvc.perform(get("/api/admissoes/disponibilidade-cpf")
                        .param("cpf", "11144477735")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_FUNCIONARIO"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admissoes/disponibilidade-cpf")
                        .param("cpf", "11144477735")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_FUNCIONARIO_RH"))))
                .andExpect(status().isOk());
    }

    @Test
    void allowsOnlyRhRolesToReadAdmissionDocumentsAndActiveCollaborators() throws Exception {
        for (String endpoint : List.of("/api/admissoes/7/documentos", "/api/colaboradores")) {
            mockMvc.perform(get(endpoint).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_FUNCIONARIO"))))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get(endpoint).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_FUNCIONARIO_RH"))))
                    .andExpect(status().isOk());
            mockMvc.perform(get(endpoint).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR_RH"))))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void returnsBadRequestForAnInvalidCpfQueryParameter() throws Exception {
        mockMvc.perform(get("/api/admissoes/disponibilidade-cpf")
                        .param("cpf", "cpf-inválido")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_FUNCIONARIO_RH"))))
                .andExpect(status().isBadRequest())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.title")
                        .value("Dados inválidos"));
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
