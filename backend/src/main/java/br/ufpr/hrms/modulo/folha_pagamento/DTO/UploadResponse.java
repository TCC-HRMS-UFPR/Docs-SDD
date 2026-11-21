package br.ufpr.hrms.modulo.folha_pagamento.DTO;

import br.ufpr.hrms.modulo.folha_pagamento.model.StatusUpload;
import br.ufpr.hrms.modulo.folha_pagamento.model.Upload;
import java.time.OffsetDateTime;
import java.util.List;

public record UploadResponse(
        Long id,
        OffsetDateTime horario,
        Long idColaboradorResponsavel,
        String nomeResponsavel,
        StatusUpload status,
        String mensagemFalha,
        List<String> contratosAusentes
) {

    public static UploadResponse de(Upload upload) {
        return new UploadResponse(upload.getId(), upload.getHorario(),
                upload.getColaboradorResponsavel().getId(), upload.getColaboradorResponsavel().getNomeCompleto(),
                upload.getStatus(), upload.getMensagemFalha(), upload.getListaContratosAusentes());
    }
}
