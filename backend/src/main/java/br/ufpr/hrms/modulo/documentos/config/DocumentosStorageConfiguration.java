package br.ufpr.hrms.modulo.documentos.config;

import br.ufpr.hrms.modulo.documentos.storage.ArmazenamentoDocumento;
import br.ufpr.hrms.modulo.documentos.storage.ArmazenamentoDocumentoIndisponivel;
import br.ufpr.hrms.modulo.documentos.storage.R2ArmazenamentoDocumento;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import software.amazon.awssdk.services.s3.S3Client;

@Configuration
@EnableScheduling
public class DocumentosStorageConfiguration {

    @Bean
    @ConditionalOnProperty(prefix = "volsung.documentos.r2", name = "enabled", havingValue = "true")
    ArmazenamentoDocumento armazenamentoDocumentoR2(S3Client documentosR2Client, R2StorageProperties properties) {
        return new R2ArmazenamentoDocumento(documentosR2Client, properties);
    }

    @Bean
    @ConditionalOnProperty(prefix = "volsung.documentos.r2", name = "enabled", havingValue = "false", matchIfMissing = true)
    ArmazenamentoDocumento armazenamentoDocumentoIndisponivel() {
        return new ArmazenamentoDocumentoIndisponivel();
    }
}
