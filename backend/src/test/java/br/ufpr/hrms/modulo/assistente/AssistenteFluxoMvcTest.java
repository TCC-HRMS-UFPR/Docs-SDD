package br.ufpr.hrms.modulo.assistente;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import br.ufpr.hrms.config.ApiExceptionHandler;
import br.ufpr.hrms.config.SecurityConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Controller, serviço e limite reais; o catálogo e o provedor são simulados.
@WebMvcTest(AssistenteController.class)
@ImportAutoConfiguration(ServletWebSecurityAutoConfiguration.class)
@Import({SecurityConfiguration.class, ApiExceptionHandler.class, AssistenteService.class,
        LimiteAssistente.class, AssistenteFluxoMvcTest.Config.class})
class AssistenteFluxoMvcTest {
    @TestConfiguration static class Config {
        @Bean AssistenteProperties properties() { return CloudflareAssistenteGatewayTest.properties(); }
    }
    @Autowired MockMvc mvc;
    @MockitoBean ContextoAssistenteService contextos;
    @MockitoBean CloudflareAssistenteGateway gateway;
    private String corpo(String mensagem) {
        return AssistenteJson.MAPPER.writeValueAsString(AssistenteServiceTest.pedido(mensagem, "ADICIONAL"));
    }
    @Test void devolveASugestaoSoDepoisDaValidacaoDoMotor() throws Exception {
        when(contextos.resolver(any())).thenReturn(AssistenteServiceTest.catalogo("ADICIONAL"));
        when(gateway.consultar(any(), any())).thenReturn(AssistenteServiceTest.envelope(
                AssistenteServiceTest.resposta("#SALARIO_BASE * #FATOR", "SALARIO_BASE", "FATOR"), "stop"));
        mvc.perform(post("/api/assistente/mensagens").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_FUNCIONARIO_RH")))
                .contentType(MediaType.APPLICATION_JSON).content(corpo("Sugira uma expressão fictícia")))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.tipo").value("EXPRESSAO"))
                .andExpect(jsonPath("$.expressao").value("#SALARIO_BASE * #FATOR"))
                .andExpect(jsonPath("$.spel").doesNotExist())
                .andExpect(jsonPath("$.variaveis.length()").value(2));
    }
    @Test void saidaNaoEstruturadaProduzProblemDetailSemConteudoExterno() throws Exception {
        when(contextos.resolver(any())).thenReturn(AssistenteServiceTest.catalogo(null));
        when(gateway.consultar(any(), any())).thenReturn(AssistenteServiceTest.envelope("detalhe-interno-ficticio", "stop"));
        mvc.perform(post("/api/assistente/mensagens").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR_RH")))
                .contentType(MediaType.APPLICATION_JSON).content(corpo("Sugira uma expressão fictícia")))
                .andExpect(status().isBadGateway()).andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("detalhe-interno-ficticio"))));
        verify(gateway, times(1)).consultar(any(), any());
    }
}
