package br.ufpr.hrms.modulo.documentos.model;

// Tipos de documento aceitos na admissão. Nenhum é obrigatório; o RH decide o que pedir.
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
