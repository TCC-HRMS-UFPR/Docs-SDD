package br.ufpr.hrms.modulo.identidade;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

@Component
public class KeycloakAdminClient {
    private final RestClient restClient;
    private final String realm;
    private final String clientId;
    private final String clientSecret;

    public KeycloakAdminClient(
            @Value("${volsung.keycloak.admin.base-url:http://keycloak:8080/auth}") String baseUrl,
            @Value("${volsung.keycloak.admin.realm:volsung}") String realm,
            @Value("${volsung.keycloak.admin.client-id:hrms-admission-service}") String clientId,
            @Value("${volsung.keycloak.admin.client-secret:}") String clientSecret) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
        this.realm = realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public RestClient restClient() { return restClient; }
    public String realm() { return realm; }

    public String token() {
        if (!StringUtils.hasText(clientSecret)) throw new IdentidadeIndisponivelException();
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        TokenResponse response = restClient.post()
                .uri("/realms/{realm}/protocol/openid-connect/token", realm)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form)
                .retrieve().body(TokenResponse.class);
        if (response == null || !StringUtils.hasText(response.accessToken())) {
            throw new IdentidadeIndisponivelException();
        }
        return response.accessToken();
    }

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    private record TokenResponse(@JsonProperty("access_token") String accessToken) { }
}
