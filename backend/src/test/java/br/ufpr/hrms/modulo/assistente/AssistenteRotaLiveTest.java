package br.ufpr.hrms.modulo.assistente;

import static org.assertj.core.api.Assertions.*;
import static br.ufpr.hrms.modulo.assistente.AssistenteDtos.*;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

// Chama a rota real do AI Gateway. Só roda com VOLSUNG_IA_LIVE_TEST=true e usa apenas o catálogo fictício dos testes.
@EnabledIfEnvironmentVariable(named = "VOLSUNG_IA_LIVE_TEST", matches = "true")
class AssistenteRotaLiveTest {
    @Test void rotaDevolveExpressaoAceitaPeloMotor() throws Exception {
        var env = System.getenv();
        var properties = new AssistenteProperties(true,
                env.get("VOLSUNG_IA_CLOUDFLARE_ACCOUNT_ID"), env.get("VOLSUNG_IA_CLOUDFLARE_GATEWAY_ID"),
                env.get("VOLSUNG_IA_CLOUDFLARE_API_TOKEN"), env.get("VOLSUNG_IA_MODEL_ROUTE"),
                Duration.parse(env.getOrDefault("VOLSUNG_IA_REQUEST_TIMEOUT", "PT30S")),
                Integer.parseInt(env.getOrDefault("VOLSUNG_IA_MAX_OUTPUT_TOKENS", "1500")));
        var gateway = new CloudflareAssistenteGateway(new AssistenteConfiguration().assistenteRestClient(properties), properties);
        var catalogo = AssistenteServiceTest.catalogo("ADICIONAL");
        var envelope = gateway.consultar(AssistenteServiceTest.pedido(
                "Sugira para ADICIONAL a expressão que multiplica SALARIO_BASE por FATOR. Não calcule resultados.", "ADICIONAL"), catalogo);
        var resposta = AssistenteService.validarResposta(envelope, catalogo);
        assertThat(resposta.tipo()).isEqualTo(TipoResposta.EXPRESSAO);
        assertThat(resposta.variaveis()).containsExactlyInAnyOrder("SALARIO_BASE", "FATOR");
    }
}
