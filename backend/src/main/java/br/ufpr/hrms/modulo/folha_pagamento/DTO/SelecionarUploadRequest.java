package br.ufpr.hrms.modulo.folha_pagamento.DTO;

import jakarta.validation.constraints.NotNull;

public record SelecionarUploadRequest(
        @NotNull(message = "O upload é obrigatório")
        Long idUpload
) {
}
