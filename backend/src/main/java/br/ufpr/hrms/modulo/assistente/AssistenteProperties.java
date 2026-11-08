package br.ufpr.hrms.modulo.assistente;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("volsung.ia")
public record AssistenteProperties(boolean enabled, String cloudflareAccountId, String cloudflareGatewayId,
        String cloudflareApiToken, String modelRoute, Duration requestTimeout, int maxOutputTokens) {
    public AssistenteProperties {
        requestTimeout = requestTimeout == null ? Duration.ofSeconds(30) : requestTimeout;
        if (requestTimeout.compareTo(Duration.ofSeconds(1)) < 0 || requestTimeout.compareTo(Duration.ofSeconds(60)) > 0)
            throw new IllegalArgumentException("Timeout da IA deve estar entre 1 e 60 segundos.");
        if (maxOutputTokens == 0) maxOutputTokens = 1500;
        if (maxOutputTokens < 128 || maxOutputTokens > 4096)
            throw new IllegalArgumentException("Limite de saída da IA deve estar entre 128 e 4096 tokens.");
        if (enabled && (cloudflareAccountId == null || !cloudflareAccountId.matches("[a-fA-F0-9]{32}")
                || cloudflareGatewayId == null || !cloudflareGatewayId.matches("[a-zA-Z0-9_-]{1,64}")
                || cloudflareApiToken == null || cloudflareApiToken.isBlank()
                || modelRoute == null || !modelRoute.matches("dynamic/[a-zA-Z0-9_-]{1,64}")))
            throw new IllegalArgumentException("Configuração obrigatória da IA ausente ou inválida.");
    }
    @Override public String toString() { return "AssistenteProperties[configuração protegida]"; }
}
