package br.ufpr.hrms.modulo.documentos.storage;

import java.io.InputStream;

/** Armazenamento dos arquivos de documentos (implementado pelo R2). */
public interface ArmazenamentoDocumento {

    void armazenar(String chave, String tipoConteudo, long tamanhoBytes, InputStream conteudo);

    InputStream obter(String chave);

    void remover(String chave);
}
