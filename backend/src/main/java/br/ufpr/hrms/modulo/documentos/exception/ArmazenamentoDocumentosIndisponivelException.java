package br.ufpr.hrms.modulo.documentos.exception;

public class ArmazenamentoDocumentosIndisponivelException extends RuntimeException {

    public ArmazenamentoDocumentosIndisponivelException() {
        super("O armazenamento de documentos está indisponível no momento.");
    }

    public ArmazenamentoDocumentosIndisponivelException(Throwable cause) {
        super("O armazenamento de documentos está indisponível no momento.", cause);
    }
}
