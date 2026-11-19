package br.ufpr.hrms.modulo.folha_pagamento.service;

// Publicado ao gravar um upload válido; o cálculo só começa depois do commit (ExecutorCalculoUpload).
public record UploadRegistradoEvent(Long idUpload, String identificadorResponsavel) {}
