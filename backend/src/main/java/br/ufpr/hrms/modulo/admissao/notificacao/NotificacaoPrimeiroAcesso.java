package br.ufpr.hrms.modulo.admissao.notificacao;

/** Entrega as instruções de primeiro acesso sem persistir a senha temporária. */
public interface NotificacaoPrimeiroAcesso {

    void enviar(String nomeColaborador, String emailPessoal, String senhaTemporaria);
}
