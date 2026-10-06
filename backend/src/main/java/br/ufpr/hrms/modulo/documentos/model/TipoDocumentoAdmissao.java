package br.ufpr.hrms.modulo.documentos.model;

/**
 * Catálogo inicial de anexos possíveis na admissão. Nenhum tipo é obrigatório:
 * a definição do que solicitar é responsabilidade do RH para cada caso.
 */
public enum TipoDocumentoAdmissao {
    DOCUMENTO_IDENTIFICACAO,
    CPF,
    COMPROVANTE_RESIDENCIA,
    CTPS,
    PIS_PASEP,
    TITULO_ELEITOR,
    CERTIFICADO_RESERVISTA,
    CERTIDAO_CIVIL,
    COMPROVANTE_ESCOLARIDADE,
    DADOS_BANCARIOS,
    EXAME_ADMISSIONAL,
    OUTRO
}
