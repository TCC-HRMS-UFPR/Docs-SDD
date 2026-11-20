package br.ufpr.hrms.modulo.assistente;

import static org.assertj.core.api.Assertions.*;
import static br.ufpr.hrms.modulo.assistente.AssistenteDtos.*;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** Opt-in, sem Spring/JPA, somente contexto fictício. Nunca força o fallback. */
@EnabledIfEnvironmentVariable(named = "VOLSUNG_IA_LIVE_TEST", matches = "true")
class AssistenteRotaLiveTest {
    @Test void rotaEntregaJsonSchemaValidadoComContextoFicticio() throws Exception {
        var env = System.getenv();
        var properties = new AssistenteProperties(true,
                env.get("VOLSUNG_IA_CLOUDFLARE_ACCOUNT_ID"), env.get("VOLSUNG_IA_CLOUDFLARE_GATEWAY_ID"),
                env.get("VOLSUNG_IA_CLOUDFLARE_API_TOKEN"), env.get("VOLSUNG_IA_MODEL_ROUTE"),
                Duration.parse(env.getOrDefault("VOLSUNG_IA_REQUEST_TIMEOUT", "PT30S")),
                Integer.parseInt(env.getOrDefault("VOLSUNG_IA_MAX_OUTPUT_TOKENS", "1500")));
        var gateway = new CloudflareAssistenteGateway(new AssistenteConfiguration().assistenteRestClient(properties), properties);
        var ctx = new Contexto(Origem.DEMONSTRACAO, null, "adicional", List.of(
                new Variavel("salario_base", TipoVariavel.CONTRATUAL, "", new java.math.BigDecimal("3000")),
                new Variavel("fator", TipoVariavel.ENTRADA, "", new java.math.BigDecimal("0.1")),
                new Variavel("adicional", TipoVariavel.CALCULO, "", null)), List.of());
        var envelope = gateway.consultar(new Mensagem("Com dados inteiramente fictícios, sugira a expressão salario_base * fator para adicional. Não calcule resultados.", List.of(), ctx), ctx);
        var resposta = AssistenteService.validarResposta(envelope, ctx, AssistenteService.grafo(ctx));
        assertThat(resposta.tipo()).isEqualTo(TipoResposta.EXPRESSAO);
        assertThat(resposta.variaveis()).containsExactlyInAnyOrder("salario_base", "fator");
        assertThat(resposta.spel()).isNotBlank();
        // Não registrar modelo/provedor como prova de fallback: o envelope sozinho não prova o caminho da rota.
    }
}
