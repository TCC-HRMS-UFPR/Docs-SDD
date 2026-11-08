package br.ufpr.hrms.modulo.assistente;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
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

/** Integra HTTP/JWT, DTO, serviço, limites e validação, com fronteiras externas simuladas. */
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
        return AssistenteJson.MAPPER.writeValueAsString(new AssistenteDtos.Mensagem(
                mensagem, java.util.List.of(), AssistenteServiceTest.contexto("adicional")));
    }
    @Test void devolveSugestaoSomenteAposValidarSchemaEExpressao() throws Exception {
        when(contextos.resolver(any())).thenAnswer(inv -> inv.getArgument(0));
        when(gateway.consultar(any(), any())).thenReturn(AssistenteServiceTest.envelope(
                AssistenteServiceTest.resposta("salario_base * fator"), "stop"));
        mvc.perform(post("/api/assistente/mensagens").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_FUNCIONARIO_RH")))
                .contentType(MediaType.APPLICATION_JSON).content(corpo("Sugira uma expressão fictícia")))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.tipo").value("EXPRESSAO"))
                .andExpect(jsonPath("$.expressao").value("salario_base * fator"))
                .andExpect(jsonPath("$.spel").value("(#salario_base * #fator)"))
                .andExpect(jsonPath("$.variaveis.length()").value(2));
    }
    @Test void saidaNaoEstruturadaProduzProblemDetailSemConteudoExterno() throws Exception {
        when(contextos.resolver(any())).thenAnswer(inv -> inv.getArgument(0));
        when(gateway.consultar(any(), any())).thenReturn(AssistenteServiceTest.envelope("detalhe-interno-ficticio", "stop"));
        mvc.perform(post("/api/assistente/mensagens").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR_RH")))
                .contentType(MediaType.APPLICATION_JSON).content(corpo("Sugira uma expressão fictícia")))
                .andExpect(status().isBadGateway()).andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("detalhe-interno-ficticio"))));
        verify(gateway, times(1)).consultar(any(), any());
    }
}
