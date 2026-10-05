package br.ufpr.hrms.modulo.admissao.identidade;

import br.ufpr.hrms.modulo.admissao.exception.EmailPessoalJaCadastradoException;
import br.ufpr.hrms.modulo.admissao.exception.ProvisionamentoIdentidadeException;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.net.URI;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Service
public class KeycloakAdminIdentityProvisioningService implements IdentityProvisioningService {

    private static final String PERFIL_INICIAL = "FUNCIONARIO";
    private static final String ALFABETO_SENHA = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%*-_";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Logger LOGGER = LoggerFactory.getLogger(KeycloakAdminIdentityProvisioningService.class);

    private final RestClient restClient;
    private final String realm;
    private final String clientId;
    private final String clientSecret;

    public KeycloakAdminIdentityProvisioningService(
            @Value("${volsung.keycloak.admin.base-url:http://keycloak:8080/auth}") String baseUrl,
            @Value("${volsung.keycloak.admin.realm:volsung}") String realm,
            @Value("${volsung.keycloak.admin.client-id:hrms-admission-service}") String clientId,
            @Value("${volsung.keycloak.admin.client-secret:}") String clientSecret
    ) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.realm = realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    @Override
    public IdentidadeProvisionada provisionarFuncionario(Long colaboradorId, String nomeCompleto, String emailPessoal) {
        validarConfiguracao();
        String token = null;
        String identidadeId = null;

        try {
            token = obterToken().accessToken();
            String tokenDeAcesso = token;
            ResponseEntity<Void> resposta = restClient.post()
                    .uri("/admin/realms/{realm}/users", realm)
                    .headers(headers -> headers.setBearerAuth(tokenDeAcesso))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(usuario(colaboradorId, nomeCompleto, emailPessoal))
                    .retrieve()
                    .toBodilessEntity();

            identidadeId = extrairId(resposta.getHeaders().getLocation());
            String senhaTemporaria = gerarSenhaTemporaria();
            definirSenhaTemporaria(tokenDeAcesso, identidadeId, senhaTemporaria);
            associarPerfilInicial(tokenDeAcesso, identidadeId);
            return new IdentidadeProvisionada(identidadeId, senhaTemporaria);
        } catch (RestClientResponseException exception) {
            compensarCriacao(token, identidadeId);
            if (exception.getStatusCode().value() == 409) {
                throw new EmailPessoalJaCadastradoException();
            }
            throw new ProvisionamentoIdentidadeException();
        } catch (ProvisionamentoIdentidadeException | EmailPessoalJaCadastradoException exception) {
            compensarCriacao(token, identidadeId);
            throw exception;
        } catch (RuntimeException exception) {
            compensarCriacao(token, identidadeId);
            throw new ProvisionamentoIdentidadeException();
        }
    }

    @Override
    public void remover(String identidadeId) {
        if (!StringUtils.hasText(identidadeId)) {
            return;
        }
        try {
            removerComToken(obterToken().accessToken(), identidadeId);
        } catch (RuntimeException exception) {
            throw new ProvisionamentoIdentidadeException();
        }
    }

    @Override
    public void atualizarPerfilFuncionario(Long colaboradorId, String nomeCompleto, String emailPessoal) {
        validarConfiguracao();
        try {
            String token = obterToken().accessToken();
            UsuarioKeycloak usuario = buscarUsuarioPorColaborador(token, colaboradorId);
            NomeKeycloak nome = separarNome(nomeCompleto);
            restClient.put()
                    .uri("/admin/realms/{realm}/users/{id}", realm, usuario.id())
                    .headers(headers -> headers.setBearerAuth(token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "username", usuario.username(),
                            "firstName", nome.primeiroNome(),
                            "lastName", nome.sobrenome(),
                            "email", emailPessoal,
                            "enabled", Boolean.TRUE.equals(usuario.enabled())
                    ))
                    .retrieve()
                    .toBodilessEntity();
        } catch (ProvisionamentoIdentidadeException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new ProvisionamentoIdentidadeException();
        }
    }

    private TokenResponse obterToken() {
        LinkedMultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);

        TokenResponse token = restClient.post()
                .uri("/realms/{realm}/protocol/openid-connect/token", realm)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(TokenResponse.class);
        if (token == null || !StringUtils.hasText(token.accessToken())) {
            throw new ProvisionamentoIdentidadeException();
        }
        return token;
    }

    private void definirSenhaTemporaria(String token, String identidadeId, String senhaTemporaria) {
        restClient.put()
                .uri("/admin/realms/{realm}/users/{id}/reset-password", realm, identidadeId)
                .headers(headers -> headers.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("type", "password", "value", senhaTemporaria, "temporary", true))
                .retrieve()
                .toBodilessEntity();
    }

    private void associarPerfilInicial(String token, String identidadeId) {
        List<GroupResponse> grupos = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/admin/realms/{realm}/groups")
                        .queryParam("search", PERFIL_INICIAL)
                        .queryParam("exact", true)
                        .build(realm))
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });

        GroupResponse grupo = grupos == null ? null : grupos.stream()
                .filter(candidate -> PERFIL_INICIAL.equals(candidate.name()))
                .findFirst()
                .orElse(null);
        if (grupo == null || !StringUtils.hasText(grupo.id())) {
            throw new ProvisionamentoIdentidadeException();
        }

        restClient.put()
                .uri("/admin/realms/{realm}/users/{userId}/groups/{groupId}", realm, identidadeId, grupo.id())
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .toBodilessEntity();
    }

    private void removerComToken(String token, String identidadeId) {
        restClient.delete()
                .uri("/admin/realms/{realm}/users/{id}", realm, identidadeId)
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .toBodilessEntity();
    }

    private void compensarCriacao(String token, String identidadeId) {
        if (token == null || identidadeId == null) {
            return;
        }
        try {
            removerComToken(token, identidadeId);
        } catch (RuntimeException exception) {
            // Não há PII nem segredos no log; viabiliza a reconciliação operacional da falha.
            LOGGER.error(
                    "Não foi possível desfazer a criação de identidade no Keycloak ({})",
                    exception.getClass().getSimpleName()
            );
        }
    }

    private UsuarioKeycloak buscarUsuarioPorColaborador(String token, Long colaboradorId) {
        List<UsuarioKeycloak> usuarios = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/admin/realms/{realm}/users")
                        .queryParam("username", "colaborador-" + colaboradorId)
                        .queryParam("exact", true)
                        .build(realm))
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
        UsuarioKeycloak usuario = usuarios == null ? null : usuarios.stream()
                .filter(candidate -> ("colaborador-" + colaboradorId).equals(candidate.username()))
                .findFirst()
                .orElse(null);
        if (usuario == null || !StringUtils.hasText(usuario.id()) || !StringUtils.hasText(usuario.email())) {
            throw new ProvisionamentoIdentidadeException();
        }
        return usuario;
    }

    private Map<String, Object> usuario(Long colaboradorId, String nomeCompleto, String emailPessoal) {
        NomeKeycloak nome = separarNome(nomeCompleto);
        return Map.of(
                "username", "colaborador-" + colaboradorId,
                "firstName", nome.primeiroNome(),
                "lastName", nome.sobrenome(),
                "email", emailPessoal,
                "enabled", true,
                "emailVerified", false
        );
    }

    private NomeKeycloak separarNome(String nomeCompleto) {
        String[] partes = nomeCompleto.trim().replaceAll("\\s+", " ").split(" ");
        if (partes.length == 1) {
            return new NomeKeycloak(partes[0], partes[0]);
        }
        String sobrenome = partes[partes.length - 1];
        String primeiroNome = String.join(" ", java.util.Arrays.copyOf(partes, partes.length - 1));
        return new NomeKeycloak(primeiroNome, sobrenome);
    }

    private String extrairId(URI location) {
        if (location == null || !StringUtils.hasText(location.getPath())) {
            throw new ProvisionamentoIdentidadeException();
        }
        String[] segmentos = location.getPath().split("/");
        String id = segmentos[segmentos.length - 1];
        if (!StringUtils.hasText(id)) {
            throw new ProvisionamentoIdentidadeException();
        }
        return id;
    }

    private String gerarSenhaTemporaria() {
        List<Character> caracteres = new ArrayList<>(List.of('A', 'a', '2', '!'));
        while (caracteres.size() < 20) {
            caracteres.add(ALFABETO_SENHA.charAt(RANDOM.nextInt(ALFABETO_SENHA.length())));
        }
        java.util.Collections.shuffle(caracteres, RANDOM);
        StringBuilder senha = new StringBuilder(caracteres.size());
        caracteres.forEach(senha::append);
        return senha.toString();
    }

    private void validarConfiguracao() {
        if (!StringUtils.hasText(clientSecret)) {
            throw new ProvisionamentoIdentidadeException();
        }
    }

    private record TokenResponse(@JsonProperty("access_token") String accessToken) {
    }

    private record GroupResponse(String id, String name) {
    }

    private record UsuarioKeycloak(String id, String username, String email, Boolean enabled) {
    }

    private record NomeKeycloak(String primeiroNome, String sobrenome) {
    }
}
