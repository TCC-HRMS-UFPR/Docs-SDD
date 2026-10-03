package br.ufpr.hrms.modulo.documentos.storage;

import br.ufpr.hrms.modulo.documentos.config.R2StorageProperties;
import br.ufpr.hrms.modulo.documentos.exception.ArmazenamentoDocumentosIndisponivelException;
import java.io.InputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

/** Adaptador S3 compatível para o bucket privado Cloudflare R2. */
public class R2ArmazenamentoDocumento implements ArmazenamentoDocumento {

    private final S3Client s3Client;
    private final String bucket;

    public R2ArmazenamentoDocumento(S3Client s3Client, R2StorageProperties properties) {
        this.s3Client = s3Client;
        this.bucket = properties.bucket();
    }

    @Override
    public void armazenar(String chave, String tipoConteudo, long tamanhoBytes, InputStream conteudo) {
        try {
            s3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(chave)
                            .contentType(tipoConteudo)
                            .contentLength(tamanhoBytes)
                            .build(),
                    RequestBody.fromInputStream(conteudo, tamanhoBytes)
            );
        } catch (RuntimeException exception) {
            throw new ArmazenamentoDocumentosIndisponivelException(exception);
        }
    }

    @Override
    public InputStream obter(String chave) {
        try {
            return s3Client.getObject(GetObjectRequest.builder().bucket(bucket).key(chave).build());
        } catch (RuntimeException exception) {
            throw new ArmazenamentoDocumentosIndisponivelException(exception);
        }
    }

    @Override
    public void remover(String chave) {
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(chave).build());
        } catch (RuntimeException exception) {
            throw new ArmazenamentoDocumentosIndisponivelException(exception);
        }
    }
}
