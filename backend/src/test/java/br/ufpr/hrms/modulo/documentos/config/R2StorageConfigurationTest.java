package br.ufpr.hrms.modulo.documentos.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.s3.S3Client;

class R2StorageConfigurationTest {

    private final R2StorageConfiguration configuration = new R2StorageConfiguration();

    @Test
    void createsTheS3CompatibleClientOnlyFromCompletePrivateConfiguration() {
        R2StorageProperties properties = new R2StorageProperties(
                true,
                "https://account-id.r2.cloudflarestorage.com",
                "auto",
                "hrms-documentos",
                "access-key-id",
                "secret-access-key"
        );

        try (S3Client client = configuration.documentosR2Client(properties)) {
            assertThat(client).isNotNull();
        }
    }

    @Test
    void rejectsAnInsecureEndpointBeforeAnyStorageRequest() {
        R2StorageProperties properties = new R2StorageProperties(
                true,
                "http://account-id.r2.cloudflarestorage.com",
                "auto",
                "hrms-documentos",
                "access-key-id",
                "secret-access-key"
        );

        assertThatThrownBy(() -> configuration.documentosR2Client(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("VOLSUNG_DOCUMENTOS_R2_ENDPOINT deve ser uma URI HTTPS válida.");
    }

    @Test
    void rejectsMissingCredentialsWithoutIncludingTheirValuesInTheError() {
        R2StorageProperties properties = new R2StorageProperties(
                true,
                "https://account-id.r2.cloudflarestorage.com",
                "auto",
                "hrms-documentos",
                "",
                ""
        );

        assertThatThrownBy(() -> configuration.documentosR2Client(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("VOLSUNG_DOCUMENTOS_R2_ACCESS_KEY_ID deve estar definido quando R2 estiver ativo.");
    }
}
