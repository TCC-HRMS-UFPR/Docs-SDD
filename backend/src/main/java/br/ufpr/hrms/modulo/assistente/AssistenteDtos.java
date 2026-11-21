package br.ufpr.hrms.modulo.assistente;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public final class AssistenteDtos {
    private AssistenteDtos() { }
    public enum TipoResposta { EXPLICACAO, EXPRESSAO, PENDENCIA, RECUSA }
    public enum Papel { user, assistant }
    public record Mensagem(@NotBlank @Size(max = 4000) String mensagem,
            @NotNull @Size(max = 12) List<@NotNull @Valid Turno> historico,
            @NotNull @Valid Contexto contexto) { }
    public record Turno(@NotNull Papel papel, @NotBlank @Size(max = 4000) String conteudo) { }
    // O navegador só escolhe o contrato e a variável em edição; o catálogo é sempre lido do servidor.
    public record Contexto(@Positive Long contratoId,
            @Pattern(regexp = "[A-Z][A-Z0-9_]{0,99}") String variavelAlvo) { }
    // Enviado ao provedor: configuração ativa do motor, sem IDs de banco nem dados do colaborador.
    public record Catalogo(String variavelAlvo, boolean contratoSelecionado, List<VariavelCatalogo> variaveis) { }
    // valorContrato e aplicavelAoContrato só existem com contrato selecionado.
    public record VariavelCatalogo(String nome, String tipo, String tipoRubrica, String expressao,
            BigDecimal valorContrato, Boolean aplicavelAoContrato) { }
    // Mesmos campos de assistente/resposta.schema.json.
    public record Resposta(TipoResposta tipo, String mensagem, String expressao,
            List<String> variaveis, List<String> avisos, List<String> pendencias) { }
}
