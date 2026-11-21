package br.ufpr.hrms.modulo.admissao.notificacao;

import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ResendNotificacaoPrimeiroAcesso implements NotificacaoPrimeiroAcesso {

    private static final Logger LOGGER = LoggerFactory.getLogger(ResendNotificacaoPrimeiroAcesso.class);
    private final ResendProperties properties;
    private final Function<String, Resend> resendFactory;

    @Autowired
    public ResendNotificacaoPrimeiroAcesso(ResendProperties properties) {
        this(properties, Resend::new);
    }

    ResendNotificacaoPrimeiroAcesso(ResendProperties properties, Function<String, Resend> resendFactory) {
        this.properties = properties;
        this.resendFactory = resendFactory;
    }

    @Override
    public void enviar(String nomeColaborador, String emailPessoal, String senhaTemporaria) {
        validarConfiguracao();
        try {
            resendFactory.apply(properties.getApiKey()).emails().send(CreateEmailOptions.builder()
                    .from("%s <%s>".formatted(properties.getFromName().trim(), properties.getFromEmail().trim()))
                    .to(emailPessoal)
                    .subject(EmailPrimeiroAcessoTemplate.ASSUNTO)
                    .html(EmailPrimeiroAcessoTemplate.html(nomeColaborador, emailPessoal, senhaTemporaria, properties.getApplicationUrl()))
                    .build());
        } catch (ResendException | RuntimeException exception) {
            // O log não leva destinatário, conteúdo nem a senha temporária.
            LOGGER.warn("Não foi possível entregar a instrução de primeiro acesso ({})", exception.getClass().getSimpleName());
            throw new EntregaPrimeiroAcessoException("Não foi possível enviar as instruções de acesso. A admissão não foi efetivada.", exception);
        }
    }

    private void validarConfiguracao() {
        if (!properties.isEnabled() || emBranco(properties.getApiKey()) || emBranco(properties.getFromEmail())
                || emBranco(properties.getFromName()) || !urlHttpsValida(properties.getApplicationUrl())) {
            throw new EntregaPrimeiroAcessoException("O envio de instruções de acesso não está disponível. A admissão não foi efetivada.");
        }
    }

    private boolean emBranco(String value) { return value == null || value.isBlank(); }

    private boolean urlHttpsValida(String value) {
        try {
            URI url = new URI(value);
            return "https".equalsIgnoreCase(url.getScheme()) && url.getHost() != null && url.getUserInfo() == null;
        } catch (URISyntaxException exception) {
            return false;
        }
    }
}
