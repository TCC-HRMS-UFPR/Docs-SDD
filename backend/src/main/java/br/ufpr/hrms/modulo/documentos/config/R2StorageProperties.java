package br.ufpr.hrms.modulo.documentos.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

// Bucket privado do R2 para os documentos da admissão. Valores lidos do ambiente (VOLSUNG_DOCUMENTOS_R2_*).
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
