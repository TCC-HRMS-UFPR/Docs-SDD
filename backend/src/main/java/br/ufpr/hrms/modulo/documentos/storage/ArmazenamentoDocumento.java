package br.ufpr.hrms.modulo.documentos.storage;

import java.io.InputStream;

/** Porta para o armazenamento privado de documentos, sem vazar detalhes do R2 ao domínio. */
public interface ArmazenamentoDocumento {

    void armazenar(String chave, String tipoConteudo, long tamanhoBytes, InputStream conteudo);

    InputStream obter(String chave);

    void remover(String chave);
}
