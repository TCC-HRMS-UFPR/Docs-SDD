package br.ufpr.hrms.modulo.assistente;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import java.util.List;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class CloudflareAssistenteGatewayTest {
    @Test void timeoutAbrangeLeituraDoCorpoEProduzErroSeguro() throws Exception {
        var servidor = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/", exchange -> {
            try {
                exchange.sendResponseHeaders(200, 2);
                Thread.sleep(1800);
                exchange.getResponseBody().write("{}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            } catch (InterruptedException exception) { Thread.currentThread().interrupt();
            } finally { exchange.close(); }
        });
        servidor.start();
        try {
            var factory = new org.springframework.http.client.JdkClientHttpRequestFactory(
                    java.net.http.HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build());
            factory.setReadTimeout(Duration.ofSeconds(1));
            var client = RestClient.builder().baseUrl("http://127.0.0.1:" + servidor.getAddress().getPort()).requestFactory(factory).build();
            var gateway = new CloudflareAssistenteGateway(client, properties());
            var ctx = AssistenteServiceTest.contexto(null);
            assertThatThrownBy(() -> gateway.consultar(new AssistenteDtos.Mensagem("Pergunta fictícia", List.of(), ctx), ctx))
                    .hasMessageContaining("504").hasMessageNotContaining("127.0.0.1");
        } finally { servidor.stop(0); }
    }
    @Test void debugDoRestClientNaoRegistraPromptOuContexto() throws Exception {
        var logger = (ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger("org.springframework.web.client.DefaultRestClient");
        var nivelAnterior = logger.getLevel();
        var appender = new ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent>();
        appender.start(); logger.addAppender(appender); logger.setLevel(ch.qos.logback.classic.Level.DEBUG);
        try {
            var builder = RestClient.builder().baseUrl("https://api.cloudflare.com/client/v4");
            var server = MockRestServiceServer.bindTo(builder).build();
            server.expect(anything()).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
            var gateway = new CloudflareAssistenteGateway(builder.build(), properties());
            var ctx = AssistenteServiceTest.contexto(null);
            gateway.consultar(new AssistenteDtos.Mensagem("marcador-privado-ficticio", List.of(), ctx), ctx);
            assertThat(appender.list).allSatisfy(event -> assertThat(event.getFormattedMessage())
                    .doesNotContain("marcador-privado-ficticio", "salario_base", "token-ficticio"));
            server.verify();
        } finally { logger.detachAppender(appender); logger.setLevel(nivelAnterior); appender.stop(); }
    }
    @Test void enviaSomenteRotaComJsonSchemaHeadersELimites() throws Exception {
        var builder = RestClient.builder().baseUrl("https://api.cloudflare.com/client/v4");
        var server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://api.cloudflare.com/client/v4/accounts/" + "0".repeat(32) + "/ai/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST)).andExpect(header("Authorization", "Bearer token-ficticio"))
                .andExpect(header("cf-aig-gateway-id", "gateway-ficticio"))
                .andExpect(header("cf-aig-collect-log", "false")).andExpect(header("cf-aig-skip-cache", "true"))
                .andExpect(jsonPath("$.model").value("dynamic/teste"))
                .andExpect(jsonPath("$.stream").value(false)).andExpect(jsonPath("$.max_tokens").value(1500))
                .andExpect(jsonPath("$.response_format.type").value("json_schema"))
                .andExpect(jsonPath("$.response_format.json_schema.strict").value(true))
                .andExpect(jsonPath("$.response_format.json_schema.schema.additionalProperties").value(false))
                .andRespond(withSuccess("{\"choices\":[]}", MediaType.APPLICATION_JSON));
        var gateway = new CloudflareAssistenteGateway(builder.build(), properties());
        var ctx = AssistenteServiceTest.contexto(null);
        gateway.consultar(new AssistenteDtos.Mensagem("Use dados fictícios", List.of(), ctx), ctx);
        server.verify();
    }
    @Test void rejeitaIncompatibilidadeSemRemoverSchemaNemRepetirChamada() throws Exception {
        var builder = RestClient.builder().baseUrl("https://api.cloudflare.com/client/v4");
        var server = MockRestServiceServer.bindTo(builder).build();
        server.expect(anything()).andRespond(withStatus(HttpStatus.BAD_REQUEST)
                .body("conteudo-interno-que-nao-deve-vazar"));
        var gateway = new CloudflareAssistenteGateway(builder.build(), properties());
        var ctx = AssistenteServiceTest.contexto(null);
        assertThatThrownBy(() -> gateway.consultar(new AssistenteDtos.Mensagem("Use dados fictícios", List.of(), ctx), ctx))
                .hasMessageContaining("502").hasMessageNotContaining("conteudo-interno");
        server.verify();
    }
    @Test void limitaEnvelopeDoProvedor() throws Exception {
        var builder = RestClient.builder().baseUrl("https://api.cloudflare.com/client/v4");
        var server = MockRestServiceServer.bindTo(builder).build();
        server.expect(anything()).andRespond(withSuccess(" ".repeat(65537), MediaType.APPLICATION_JSON));
        var gateway = new CloudflareAssistenteGateway(builder.build(), properties());
        var ctx = AssistenteServiceTest.contexto(null);
        assertThatThrownBy(() -> gateway.consultar(new AssistenteDtos.Mensagem("Use dados fictícios", List.of(), ctx), ctx)).hasMessageContaining("502");
        server.verify();
    }
    @Test void validaConfiguracaoSemExporValores() {
        assertThatThrownBy(() -> new AssistenteProperties(true, "invalido", "gateway", "segredo-ficticio", "dynamic/teste", null, 1500))
                .hasMessageNotContaining("segredo-ficticio");
        assertThat(properties().toString()).doesNotContain("token-ficticio");
        assertThatThrownBy(() -> new AssistenteProperties(false, null, null, null, null, Duration.ofSeconds(61), 1500)).isInstanceOf(IllegalArgumentException.class);
    }
    static AssistenteProperties properties() { return new AssistenteProperties(true, "0".repeat(32), "gateway-ficticio", "token-ficticio", "dynamic/teste", Duration.ofSeconds(30), 1500); }
}
