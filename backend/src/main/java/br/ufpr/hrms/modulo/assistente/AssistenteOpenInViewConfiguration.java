package br.ufpr.hrms.modulo.assistente;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// Substitui o registro padrão do open-in-view do Spring Boot, que vale para todas as rotas, pelo mesmo
// interceptor sem /api/assistente/**. Com ele, a conexão lida no catálogo ficava presa durante toda a
// consulta ao provedor (até 55 s); as demais rotas continuam como antes.
@Configuration(proxyBeanMethods = false)
public class AssistenteOpenInViewConfiguration {
    @Bean
    OpenEntityManagerInViewInterceptor openEntityManagerInViewInterceptor() {
        return new OpenEntityManagerInViewInterceptor();
    }

    @Bean
    WebMvcConfigurer openEntityManagerInViewForaDoAssistente(OpenEntityManagerInViewInterceptor interceptor) {
        return new WebMvcConfigurer() {
            @Override
            public void addInterceptors(InterceptorRegistry registry) {
                registry.addWebRequestInterceptor(interceptor).excludePathPatterns("/api/assistente/**");
            }
        };
    }
}
