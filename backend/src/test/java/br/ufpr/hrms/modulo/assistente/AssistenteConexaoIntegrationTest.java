package br.ufpr.hrms.modulo.assistente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.concurrent.atomic.AtomicReference;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewInterceptor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Pool com uma conexão: se a requisição do assistente ainda a segurasse, o provedor simulado não conseguiria outra.
@SpringBootTest(properties = {"spring.datasource.hikari.maximum-pool-size=1", "spring.datasource.hikari.connection-timeout=500",
        "volsung.ia.enabled=true", "volsung.ia.cloudflare-account-id=00000000000000000000000000000000",
        "volsung.ia.cloudflare-api-token=token-ficticio"})
@AutoConfigureMockMvc
class AssistenteConexaoIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired DataSource dataSource;
    @Autowired org.springframework.context.ApplicationContext contexto;
    @MockitoBean CloudflareAssistenteGateway gateway;

    @Test void conexaoDoCatalogoEstaLivreDuranteAConsultaAoProvedor() throws Exception {
        var conexao = new AtomicReference<String>("não consultado");
        when(gateway.consultar(any(), any())).thenAnswer(invocacao -> {
            try (var c = dataSource.getConnection()) { conexao.set("livre"); }
            catch (java.sql.SQLException e) { conexao.set("presa"); }
            return AssistenteServiceTest.envelope("""
                {"tipo":"EXPLICACAO","mensagem":"Explicação fictícia.","expressao":null,"variaveis":[],"avisos":[],"pendencias":[]}
                """, "stop");
        });
        mvc.perform(post("/api/assistente/mensagens").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR_RH")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"mensagem\":\"Explique o catálogo\",\"historico\":[],\"contexto\":{\"contratoId\":null,\"variavelAlvo\":null}}"))
                .andExpect(status().isOk());
        assertThat(conexao.get()).isEqualTo("livre");
    }

    @Test void demaisRotasContinuamComOpenInView() throws Exception {
        assertThat(contexto.getBeansOfType(OpenEntityManagerInViewInterceptor.class)).hasSize(1);
        assertThat(interceptoresOpenInView("GET", "/api/organograma")).isEqualTo(1);
        assertThat(interceptoresOpenInView("GET", "/api/fluxos-calculo/FOLHA_PAGAMENTO/competencias")).isEqualTo(1);
        assertThat(interceptoresOpenInView("POST", "/api/assistente/mensagens")).isZero();
    }

    private long interceptoresOpenInView(String metodo, String caminho) throws Exception {
        var mapping = contexto.getBean("requestMappingHandlerMapping", org.springframework.web.servlet.HandlerMapping.class);
        var requisicao = new org.springframework.mock.web.MockHttpServletRequest(metodo, caminho);
        requisicao.setContentType(MediaType.APPLICATION_JSON_VALUE);
        var cadeia = mapping.getHandler(requisicao);
        return cadeia.getInterceptorList().stream()
                .filter(org.springframework.web.servlet.handler.WebRequestHandlerInterceptorAdapter.class::isInstance).count();
    }
}
