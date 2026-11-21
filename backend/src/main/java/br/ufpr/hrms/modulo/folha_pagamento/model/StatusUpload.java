package br.ufpr.hrms.modulo.folha_pagamento.model;

// Persistido como STRING em Upload; CALCULADO e FALHO são finais (recalcular exige novo upload).
public enum StatusUpload {
    CALCULANDO,
    CALCULADO,
    // Upload salvo, cálculos descartados; Upload guarda a mensagem do motivo.
    FALHO
}
