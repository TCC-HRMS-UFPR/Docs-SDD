package br.ufpr.hrms.modulo.documentos.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuração do armazenamento privado de documentos no Cloudflare R2.
 *
 * <p>Os valores vêm exclusivamente do ambiente de execução. Esta classe não
 * contém valor de credencial, nome de conta ou de bucket.</p>
 */
@ConfigurationProperties(prefix = "volsung.documentos.r2")
public record R2StorageProperties(
        boolean enabled,
        String endpoint,
        String region,
        String bucket,
        String accessKeyId,
        String secretAccessKey
) {
}
