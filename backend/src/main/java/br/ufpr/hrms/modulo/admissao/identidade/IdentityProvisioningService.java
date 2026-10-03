package br.ufpr.hrms.modulo.admissao.identidade;

public interface IdentityProvisioningService {

    IdentidadeProvisionada provisionarFuncionario(Long colaboradorId, String nomeCompleto, String emailCorporativo);

    /** Mantém o nome exibido na identidade sincronizado com o cadastro de RH. */
    void atualizarNomeFuncionario(Long colaboradorId, String nomeCompleto);

    void remover(String identidadeId);
}
