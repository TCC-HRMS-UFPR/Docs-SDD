package br.ufpr.hrms.modulo.assistente;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public final class AssistenteDtos {
    private AssistenteDtos() { }
    public enum Origem { DEMONSTRACAO, RASCUNHO, SERVIDOR }
    public enum TipoVariavel { CONTRATUAL, ENTRADA, CALCULO }
    public enum TipoResposta { EXPLICACAO, EXPRESSAO, PENDENCIA, RECUSA }
    public enum Papel { user, assistant }
    public record Mensagem(@NotBlank @Size(max = 4000) String mensagem,
            @NotNull @Size(max = 12) List<@NotNull @Valid Turno> historico,
            @NotNull @Valid Contexto contexto) { }
    public record Turno(@NotNull Papel papel, @NotBlank @Size(max = 4000) String conteudo) { }
    public record Contexto(@NotNull Origem origem, @Positive Long contratoId,
            @Pattern(regexp = "[a-z][a-z0-9_]{0,63}") String variavelAlvo,
            @NotNull @Size(max = 100) List<@NotNull @Valid Variavel> variaveis,
            @NotNull @Size(max = 100) List<@NotNull @Valid RubricaContexto> rubricas) { }
    public record Variavel(@NotBlank @Pattern(regexp = "[a-z][a-z0-9_]{0,63}") String id,
            @NotNull TipoVariavel tipo, @NotNull @Size(max = 1000) String expressao,
            @DecimalMin("-999999999999.99999999") @DecimalMax("999999999999.99999999")
            @Digits(integer = 12, fraction = 8) BigDecimal valor) { }
    public record RubricaContexto(@NotBlank @Size(max = 64) String id,
            @NotBlank @Size(max = 200) String descricao, @NotBlank @Size(max = 40) String tipo,
            @NotBlank @Size(max = 40) String tipoValor,
            @NotNull @Size(max = 2000) String expressao,
            @DecimalMin("-999999999999.99999999") @DecimalMax("999999999999.99999999") BigDecimal valor,
            @DecimalMin("-999999999999.99999999") @DecimalMax("999999999999.99999999") BigDecimal valorAplicado) { }
    // Todos os campos existem no JSON Schema; expressão é nullable.
    public record Resposta(TipoResposta tipo, String mensagem, String expressao,
            List<String> variaveis, List<String> avisos, List<String> pendencias, String spel) { }
}
