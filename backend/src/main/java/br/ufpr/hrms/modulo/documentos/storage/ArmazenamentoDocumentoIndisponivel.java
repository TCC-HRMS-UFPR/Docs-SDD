package br.ufpr.hrms.modulo.documentos.storage;

import br.ufpr.hrms.modulo.documentos.exception.ArmazenamentoDocumentosIndisponivelException;
import java.io.InputStream;

/** Usado quando o R2 está desabilitado: toda operação falha com 503. */
public class ArmazenamentoDocumentoIndisponivel implements ArmazenamentoDocumento {

    private ArmazenamentoDocumentosIndisponivelException indisponivel() {
        return new ArmazenamentoDocumentosIndisponivelException();
    }

    @Override
    public void armazenar(String chave, String tipoConteudo, long tamanhoBytes, InputStream conteudo) {
        throw indisponivel();
    }

    @Override
    public InputStream obter(String chave) {
        throw indisponivel();
    }

    @Override
    public void remover(String chave) {
        throw indisponivel();
    }
}
