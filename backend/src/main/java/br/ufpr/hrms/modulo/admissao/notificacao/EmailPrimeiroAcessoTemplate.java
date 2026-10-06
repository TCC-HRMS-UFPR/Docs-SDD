package br.ufpr.hrms.modulo.admissao.notificacao;

final class EmailPrimeiroAcessoTemplate {

    static final String ASSUNTO = "Seu acesso ao Volsung HRMS foi criado";

    private EmailPrimeiroAcessoTemplate() {
    }

    static String html(String nome, String email, String senhaTemporaria, String urlAplicacao) {
        return """
                <!doctype html>
                <html lang="pt-BR"><body style="margin:0;background:#f4f7fb;color:#1f2937;font-family:Arial,sans-serif;line-height:1.5">
                <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="padding:32px 16px"><tr><td align="center">
                <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:600px;background:#ffffff;border:1px solid #dbe3ef;border-radius:16px;overflow:hidden">
                <tr><td style="padding:28px 32px;background:#1e4fd8;color:#ffffff"><strong style="font-size:20px">Volsung HRMS</strong><br><span style="font-size:13px">Asgard Cloud</span></td></tr>
                <tr><td style="padding:32px"><p>Olá, %s.</p><p>Sua conta foi criada no Volsung HRMS. Use as credenciais abaixo para seu primeiro acesso:</p>
                <p><strong>Usuário:</strong> %s<br><strong>Senha temporária:</strong> <span style="font-family:monospace">%s</span></p>
                <p>Por segurança, a alteração desta senha será obrigatória no primeiro acesso.</p>
                <p style="margin:28px 0"><a href="%s" style="display:inline-block;background:#1e4fd8;color:#ffffff;padding:12px 20px;border-radius:8px;text-decoration:none;font-weight:bold">Acessar o Volsung HRMS</a></p>
                <p style="font-size:13px;color:#64748b">Se você não reconhece este cadastro, ignore esta mensagem e entre em contato com o responsável de RH.</p></td></tr>
                </table></td></tr></table></body></html>
                """.formatted(escape(nome), escape(email), escape(senhaTemporaria), escape(urlAplicacao));
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
