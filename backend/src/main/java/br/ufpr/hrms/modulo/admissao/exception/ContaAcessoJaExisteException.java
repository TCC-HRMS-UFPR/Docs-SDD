package br.ufpr.hrms.modulo.admissao.exception;

// O Keycloak já tem uma conta com o username colaborador-{id}, normalmente sobra de um reset do banco do HRMS.
public class ContaAcessoJaExisteException extends RuntimeException {

    public ContaAcessoJaExisteException(Long colaboradorId) {
        super("Já existe uma conta de acesso com o usuário colaborador-" + colaboradorId
                + ". Ela precisa ser removida no Keycloak antes de efetivar esta admissão.");
    }
}
