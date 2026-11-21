package br.ufpr.hrms.modulo.admissao.identidade;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import br.ufpr.hrms.modulo.admissao.exception.ContaAcessoJaExisteException;
import br.ufpr.hrms.modulo.admissao.exception.EmailPessoalJaCadastradoException;
import br.ufpr.hrms.modulo.identidade.KeycloakAdminClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class KeycloakAdminIdentityProvisioningServiceTest {

    private static final String USUARIOS = "http://keycloak.test/auth/admin/realms/volsung/users";

    private MockRestServiceServer keycloak;
    private KeycloakAdminIdentityProvisioningService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://keycloak.test/auth");
        keycloak = MockRestServiceServer.bindTo(builder).build();
        KeycloakAdminClient admin = mock(KeycloakAdminClient.class);
        when(admin.restClient()).thenReturn(builder.build());
        when(admin.realm()).thenReturn("volsung");
        when(admin.token()).thenReturn("token-de-teste");
        service = new KeycloakAdminIdentityProvisioningService(admin);
    }

    @Test
    void aConflictOnTheUsernameIsReportedAsAnExistingAccessAccountNotAsADuplicatedEmail() {
        keycloak.expect(requestTo(USUARIOS)).andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"errorMessage\":\"User exists with same username\"}"));

        assertThatThrownBy(() -> service.provisionarFuncionario(10L, "Maria de Souza", "maria@example.test"))
                .isInstanceOf(ContaAcessoJaExisteException.class)
                .hasMessageContaining("colaborador-10");
        keycloak.verify();
    }

    @Test
    void aConflictOnTheEmailKeepsTheDuplicatedEmailMessage() {
        keycloak.expect(requestTo(USUARIOS)).andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"errorMessage\":\"User exists with same email\"}"));

        assertThatThrownBy(() -> service.provisionarFuncionario(10L, "Maria de Souza", "maria@example.test"))
                .isInstanceOf(EmailPessoalJaCadastradoException.class);
        keycloak.verify();
    }
}
