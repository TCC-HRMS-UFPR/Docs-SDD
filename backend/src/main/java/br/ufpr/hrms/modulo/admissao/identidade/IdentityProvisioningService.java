package br.ufpr.hrms.modulo.admissao.identidade;

public interface IdentityProvisioningService {

    IdentidadeProvisionada provisionarFuncionario(Long colaboradorId, String nomeCompleto, String emailPessoal);

    /** Mantém o perfil exibido e o e-mail de acesso sincronizados com o cadastro de RH. */
    void atualizarPerfilFuncionario(Long colaboradorId, String nomeCompleto, String emailPessoal);

    void remover(String identidadeId);
}
