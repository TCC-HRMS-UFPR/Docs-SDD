package br.ufpr.hrms.modulo.admissao.notificacao;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ResendProperties.class)
class NotificacaoPrimeiroAcessoConfiguration {
}
