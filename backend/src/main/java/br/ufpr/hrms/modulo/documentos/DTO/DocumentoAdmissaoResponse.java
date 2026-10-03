package br.ufpr.hrms.modulo.documentos.DTO;

import br.ufpr.hrms.modulo.documentos.model.TipoDocumentoAdmissao;
import java.time.Instant;

/** Resposta sem chave de objeto, checksum ou URL do bucket. */
public record DocumentoAdmissaoResponse(
        Long id,
        TipoDocumentoAdmissao tipo,
        String nomeOriginal,
        String tipoConteudo,
        long tamanhoBytes,
        Instant enviadoEm,
        String enviadoPor
) {
}
