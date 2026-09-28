package br.ufpr.hrms.modulo.admissao.identidade;

public interface IdentityProvisioningService {

    IdentidadeProvisionada provisionarFuncionario(Long colaboradorId, String nomeCompleto, String emailCorporativo);

    void remover(String identidadeId);
}
