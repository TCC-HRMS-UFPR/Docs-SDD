package br.ufpr.hrms.modulo.admissao.notificacao;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EmailPrimeiroAcessoTemplateTest {

    @Test
    void montaEmailDePrimeiroAcessoComDadosEscapados() {
        String html = EmailPrimeiroAcessoTemplate.html(
                "Ana <Silva>",
                "ana.silva@asgard-cloud.net",
                "senha<&>",
                "https://volsung.asgard-cloud.net"
        );

        assertThat(EmailPrimeiroAcessoTemplate.ASSUNTO)
                .isEqualTo("Seu acesso ao Volsung HRMS foi criado");
        assertThat(html)
                .contains("Volsung HRMS")
                .contains("Asgard Cloud")
                .contains("Ana &lt;Silva&gt;")
                .contains("senha&lt;&amp;&gt;")
                .contains("https://volsung.asgard-cloud.net")
                .doesNotContain("Ana <Silva>");
    }
}
