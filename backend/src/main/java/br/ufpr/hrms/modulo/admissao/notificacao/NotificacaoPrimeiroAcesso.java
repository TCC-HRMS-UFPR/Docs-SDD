package br.ufpr.hrms.modulo.admissao.notificacao;

/** Envia o e-mail de primeiro acesso. A senha temporária não é gravada em lugar nenhum. */
public interface NotificacaoPrimeiroAcesso {

    void enviar(String nomeColaborador, String emailPessoal, String senhaTemporaria);
}
