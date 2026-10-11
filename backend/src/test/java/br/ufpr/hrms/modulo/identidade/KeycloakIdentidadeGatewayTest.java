package br.ufpr.hrms.modulo.identidade;

import static org.junit.jupiter.api.Assertions.*;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class KeycloakIdentidadeGatewayTest {
    @Test
    void desserializaRespostasOficiaisSemPropagarDadosPrivados() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicBoolean bearer = new AtomicBoolean();
        server.createContext("/auth/realms/volsung/protocol/openid-connect/token", exchange -> {
            exchange.getRequestBody().readAllBytes();
            byte[] body = "{\"access_token\":\"synthetic-token\",\"expires_in\":300,\"token_type\":\"Bearer\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length); exchange.getResponseBody().write(body); exchange.close();
        });
        server.createContext("/auth/admin/realms/volsung/users/test-id/credentials", exchange -> {
            bearer.set("Bearer synthetic-token".equals(exchange.getRequestHeaders().getFirst("Authorization")));
            byte[] body = "[{\"id\":\"otp-id\",\"type\":\"otp\",\"userLabel\":\"Telefone\",\"createdDate\":1,\"secretData\":\"private-fixture\",\"credentialData\":\"private-metadata\"}]".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length); exchange.getResponseBody().write(body); exchange.close();
        });
        server.start();
        try {
            var client = new KeycloakAdminClient("http://127.0.0.1:" + server.getAddress().getPort() + "/auth", "volsung", "service", "synthetic-secret");
            var credentials = new KeycloakIdentidadeGateway(client).credenciais("test-id");
            assertTrue(bearer.get()); assertEquals("Telefone", credentials.getFirst().userLabel());
            assertFalse(credentials.toString().contains("private-fixture")); assertFalse(credentials.toString().contains("private-metadata"));
        } finally { server.stop(0); }
    }
}
