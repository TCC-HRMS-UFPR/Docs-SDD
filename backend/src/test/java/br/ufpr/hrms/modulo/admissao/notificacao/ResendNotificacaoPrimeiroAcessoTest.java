package br.ufpr.hrms.modulo.admissao.notificacao;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import com.resend.Resend;
import com.resend.services.emails.Emails;
import com.resend.services.emails.model.CreateEmailOptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ResendNotificacaoPrimeiroAcessoTest {

    @Mock
    private Resend resend;

    @Mock
    private Emails emails;

    @Test
    void converteFalhaDeTransporteDoClienteEmFalhaDeEntrega() throws Exception {
        ResendProperties properties = propriedadesHabilitadas();
        when(resend.emails()).thenReturn(emails);
        doThrow(new RuntimeException("timeout de rede")).when(emails).send(any(CreateEmailOptions.class));

        ResendNotificacaoPrimeiroAcesso notificacao = new ResendNotificacaoPrimeiroAcesso(
                properties,
                ignored -> resend
        );

        assertThatThrownBy(() -> notificacao.enviar(
                "Ana de Souza",
                "ana.souza@example.com",
                "senha-temporaria"
        )).isInstanceOf(EntregaPrimeiroAcessoException.class)
                .hasMessage("Não foi possível enviar as instruções de acesso. A admissão não foi efetivada.");
    }

    private ResendProperties propriedadesHabilitadas() {
        ResendProperties properties = new ResendProperties();
        properties.setEnabled(true);
        properties.setApiKey("re_test_key");
        properties.setFromEmail("acesso@example.com");
        properties.setFromName("Volsung HRMS");
        properties.setApplicationUrl("https://app.example.com");
        return properties;
    }
}
