package br.ufpr.hrms.modulo.assistente;

import java.net.http.HttpClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.*;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(AssistenteProperties.class)
public class AssistenteConfiguration {
    @Bean("assistenteRestClient")
    RestClient assistenteRestClient(AssistenteProperties properties) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(properties.requestTimeout()).build());
        factory.setReadTimeout(properties.requestTimeout());
        return RestClient.builder().baseUrl("https://api.cloudflare.com/client/v4")
                .requestFactory(factory).build();
    }
}
