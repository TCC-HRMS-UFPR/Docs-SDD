package br.ufpr.hrms.modulo.documentos.config;

import java.net.URI;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

/**
 * Adapta o cliente S3 compatível ao Cloudflare R2 quando o fluxo de documentos
 * estiver explicitamente ativado no ambiente.
 */
@Configuration
@EnableConfigurationProperties(R2StorageProperties.class)
@ConditionalOnProperty(prefix = "volsung.documentos.r2", name = "enabled", havingValue = "true")
public class R2StorageConfiguration {

    @Bean(destroyMethod = "close")
    S3Client documentosR2Client(R2StorageProperties properties) {
        URI endpoint = endpointHttps(properties.endpoint());
        String region = obrigatorio(properties.region(), "VOLSUNG_DOCUMENTOS_R2_REGION");
        obrigatorio(properties.bucket(), "VOLSUNG_DOCUMENTOS_R2_BUCKET");
        String accessKeyId = obrigatorio(properties.accessKeyId(), "VOLSUNG_DOCUMENTOS_R2_ACCESS_KEY_ID");
        String secretAccessKey = obrigatorio(properties.secretAccessKey(), "VOLSUNG_DOCUMENTOS_R2_SECRET_ACCESS_KEY");

        return S3Client.builder()
                .endpointOverride(endpoint)
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKeyId, secretAccessKey)))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        // O R2 rejeita a assinatura streaming/chunked padrão do SDK Java v2 em PutObject.
                        .chunkedEncodingEnabled(false)
                        .build())
                .build();
    }

    private URI endpointHttps(String value) {
        String endpoint = obrigatorio(value, "VOLSUNG_DOCUMENTOS_R2_ENDPOINT");
        URI uri;
        try {
            uri = URI.create(endpoint);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("VOLSUNG_DOCUMENTOS_R2_ENDPOINT deve ser uma URI HTTPS válida.", exception);
        }

        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null) {
            throw new IllegalStateException("VOLSUNG_DOCUMENTOS_R2_ENDPOINT deve ser uma URI HTTPS válida.");
        }
        return uri;
    }

    private String obrigatorio(String value, String nomeDaVariavel) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(nomeDaVariavel + " deve estar definido quando R2 estiver ativo.");
        }
        return value.trim();
    }
}
