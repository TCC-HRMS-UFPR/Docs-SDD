package br.ufpr.hrms.modulo.assistente;

import static br.ufpr.hrms.modulo.assistente.AssistenteDtos.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

@Service
public class AssistenteService {
    private final AssistenteProperties properties;
    private final ContextoAssistenteService contextos;
    private final CloudflareAssistenteGateway gateway;
    private final LimiteAssistente limite;
    public AssistenteService(AssistenteProperties properties, ContextoAssistenteService contextos,
            CloudflareAssistenteGateway gateway, LimiteAssistente limite) {
        this.properties = properties; this.contextos = contextos; this.gateway = gateway; this.limite = limite;
    }

    public Resposta responder(String usuario, Mensagem pedido) {
        if (!properties.enabled()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Assistente desabilitado neste ambiente.");
        limite.iniciar(usuario);
        try {
            Contexto contexto = contextos.resolver(pedido.contexto());
            validarPrivacidade(pedido.mensagem());
            pedido.historico().forEach(t -> validarPrivacidade(t.conteudo()));
            contexto.rubricas().forEach(r -> {
                validarPrivacidade(r.id()); validarPrivacidade(r.descricao());
                validarPrivacidade(r.tipo()); validarPrivacidade(r.expressao());
                validarPrivacidade(r.tipoValor());
            });
            Map<String, List<String>> grafo;
            try { grafo = grafo(contexto);
            } catch (IllegalArgumentException exception) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage());
            }
            return validarResposta(gateway.consultar(pedido, contexto), contexto, grafo);
        } catch (org.springframework.dao.DataAccessException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Contexto oficial indisponível. Tente novamente.");
        } finally { limite.concluir(usuario); }
    }

    static Map<String, List<String>> grafo(Contexto contexto) {
        var ids = new HashSet<String>();
        for (var v : contexto.variaveis()) if (!ids.add(v.id())) throw new IllegalArgumentException("Identificadores duplicados no catálogo.");
        if (contexto.variavelAlvo() != null && !ids.contains(contexto.variavelAlvo()))
            throw new IllegalArgumentException("Selecione uma variável alvo cadastrada.");
        var grafo = new LinkedHashMap<String, List<String>>();
        for (var v : contexto.variaveis()) grafo.put(v.id(), v.expressao().isBlank() ? List.of()
                : ExpressaoAritmetica.validar(v.expressao(), ids).dependencias());
        ExpressaoAritmetica.validarCiclos(grafo);
        return grafo;
    }

    static Resposta validarResposta(JsonNode envelope, Contexto contexto, Map<String, List<String>> grafo) {
        try {
            if (envelope == null || !envelope.path("choices").isArray() || envelope.path("choices").size() != 1) throw CloudflareAssistenteGateway.invalida();
            var choice = envelope.path("choices").get(0);
            var message = choice.path("message");
            if (message.hasNonNull("refusal") || choice.path("finish_reason").asString("").equals("content_filter"))
                return new Resposta(TipoResposta.RECUSA, "O provedor recusou esta solicitação. Reformule a pergunta sem dados pessoais.",
                        null, List.of(), List.of("A recusa não altera cadastros."), List.of(), null);
            if (!choice.path("finish_reason").asString("").equals("stop") || !message.path("content").isString())
                throw CloudflareAssistenteGateway.invalida();
            var json = AssistenteJson.MAPPER.readTree(message.path("content").asString());
            var campos = Set.of("tipo", "mensagem", "expressao", "variaveis", "avisos", "pendencias");
            if (!json.isObject() || json.size() != campos.size() || !json.propertyNames().containsAll(campos)) throw CloudflareAssistenteGateway.invalida();
            TipoResposta tipo = TipoResposta.valueOf(texto(json.path("tipo"), 20));
            String mensagem = texto(json.path("mensagem"), 4000);
            String expressao = json.path("expressao").isNull() ? null : texto(json.path("expressao"), 1000);
            var variaveis = lista(json.path("variaveis"), 100, 64);
            var avisos = new ArrayList<>(lista(json.path("avisos"), 20, 300));
            var pendencias = lista(json.path("pendencias"), 20, 300);
            String spel = null;
            if (tipo == TipoResposta.EXPRESSAO) {
                var parsed = ExpressaoAritmetica.validar(expressao, grafo.keySet());
                if (variaveis.size() != new HashSet<>(variaveis).size()
                        || !new HashSet<>(variaveis).equals(new HashSet<>(parsed.dependencias()))) throw CloudflareAssistenteGateway.invalida();
                if (contexto.variavelAlvo() != null) {
                    var candidato = new LinkedHashMap<>(grafo);
                    candidato.put(contexto.variavelAlvo(), parsed.dependencias());
                    ExpressaoAritmetica.validarCiclos(candidato);
                }
                spel = parsed.spel();
                variaveis = parsed.dependencias();
            } else if (expressao != null || !variaveis.isEmpty()) throw CloudflareAssistenteGateway.invalida();
            avisos.add("Validação sintática não comprova correção trabalhista. Revise regras, CCT e tabelas vigentes.");
            if (contexto.origem() != Origem.SERVIDOR) avisos.add("Contexto local de demonstração/rascunho; não representa dados oficiais.");
            return new Resposta(tipo, mensagem, expressao, variaveis, avisos, pendencias, spel);
        } catch (RuntimeException exception) { throw CloudflareAssistenteGateway.invalida(); }
    }
    private static String texto(JsonNode node, int max) {
        if (!node.isString() || node.asString().isBlank() || node.asString().length() > max) throw CloudflareAssistenteGateway.invalida();
        validarPrivacidade(node.asString());
        return node.asString();
    }
    private static List<String> lista(JsonNode node, int max, int tamanho) {
        if (!node.isArray() || node.size() > max) throw CloudflareAssistenteGateway.invalida();
        var itens = new ArrayList<String>();
        node.forEach(n -> itens.add(texto(n, tamanho)));
        return List.copyOf(itens);
    }
    static void validarPrivacidade(String texto) {
        // Defesa adicional para identificadores comuns; nomes livres exigem cuidado do operador.
        if (texto.matches("(?s).*\\b[0-9]{3}\\.?[0-9]{3}\\.?[0-9]{3}-?[0-9]{2}\\b.*")
                || texto.matches("(?s).*[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}.*")
                || texto.matches("(?s).*\\(?[0-9]{2}\\)?[ -]?[0-9]{4,5}[ -][0-9]{4}\\b.*"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Remova CPF, documentos e contatos antes de consultar o assistente.");
    }
}
