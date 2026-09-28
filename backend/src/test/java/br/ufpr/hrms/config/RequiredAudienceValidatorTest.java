package br.ufpr.hrms.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class RequiredAudienceValidatorTest {

    private final RequiredAudienceValidator validator = new RequiredAudienceValidator("spring-backend");

    @Test
    void acceptsTokenExplicitlyIssuedForBackend() {
        assertThat(validator.validate(jwtWithAudience("spring-backend")).hasErrors()).isFalse();
    }

    @Test
    void rejectsTokenWithoutBackendAudience() {
        assertThat(validator.validate(jwtWithAudience("another-client")).hasErrors()).isTrue();
    }

    private Jwt jwtWithAudience(String audience) {
        Instant issuedAt = Instant.now();
        return Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plusSeconds(300))
                .claim("iss", "https://volsung.asgard-cloud.net/auth/realms/volsung")
                .claim("aud", List.of(audience))
                .build();
    }
}
