package br.ufpr.hrms.modulo.folha_pagamento.DTO;

import java.util.List;

public record UploadDetalheResponse(UploadResponse upload, List<EntradaColaboradorResponse> entradasColaborador) {}
