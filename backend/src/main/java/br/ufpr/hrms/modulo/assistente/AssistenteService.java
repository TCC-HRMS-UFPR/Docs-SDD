package br.ufpr.hrms.modulo.assistente;

import static br.ufpr.hrms.modulo.assistente.AssistenteDtos.*;
import br.ufpr.hrms.modulo.folha_pagamento.model.Calculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import br.ufpr.hrms.modulo.folha_pagamento.motor.AutoReferenciaException;
import br.ufpr.hrms.modulo.folha_pagamento.motor.CicloCalculoException;
import br.ufpr.hrms.modulo.folha_pagamento.motor.GrafoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.motor.MotorCalculoException;
import br.ufpr.hrms.modulo.folha_pagamento.motor.NoCalculo;
import br.ufpr.hrms.modulo.folha_pagamento.motor.ReferenciaDesconhecidaException;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

@Service
public class AssistenteService {
    // Nome fora do padrão MAIUSCULAS do motor: não colide com variável cadastrada.
    static final String NOME_SUGESTAO = "_SUGESTAO_ASSISTENTE";
    static final String AVISO_VALIDACAO =
            "A validação do motor confere sintaxe e referências, não a correção trabalhista. Revise regras, CCT e tabelas vigentes.";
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
            validarPrivacidade(pedido.mensagem());
            pedido.historico().forEach(t -> validarPrivacidade(t.conteudo()));
            // Rota fora do open-in-view (AssistenteOpenInViewConfiguration): a conexão volta ao pool antes da chamada ao provedor.
            Catalogo catalogo = contextos.resolver(pedido.contexto());
            return validarResposta(gateway.consultar(pedido, catalogo), catalogo);
        } catch (org.springframework.dao.DataAccessException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Contexto oficial indisponível. Tente novamente.");
        } finally { limite.concluir(usuario); }
    }

    static Resposta validarResposta(JsonNode envelope, Catalogo catalogo) {
        try {
            if (envelope == null || !envelope.path("choices").isArray() || envelope.path("choices").size() != 1) throw CloudflareAssistenteGateway.invalida();
            var choice = envelope.path("choices").get(0);
            var message = choice.path("message");
            if (message.hasNonNull("refusal") || choice.path("finish_reason").asString("").equals("content_filter"))
                return new Resposta(TipoResposta.RECUSA, "O provedor recusou esta solicitação. Reformule a pergunta sem dados pessoais.",
                        null, List.of(), List.of("A recusa não altera cadastros."), List.of());
            if (!choice.path("finish_reason").asString("").equals("stop") || !message.path("content").isString())
                throw CloudflareAssistenteGateway.invalida();
            var json = AssistenteJson.MAPPER.readTree(message.path("content").asString());
            var campos = Set.of("tipo", "mensagem", "expressao", "variaveis", "avisos", "pendencias");
            if (!json.isObject() || json.size() != campos.size() || !json.propertyNames().containsAll(campos)) throw CloudflareAssistenteGateway.invalida();
            TipoResposta tipo = TipoResposta.valueOf(texto(json.path("tipo"), 20));
            String mensagem = texto(json.path("mensagem"), 4000);
            String expressao = json.path("expressao").isNull() ? null : texto(json.path("expressao"), 1000);
            var variaveis = lista(json.path("variaveis"), 100, 100);
            var avisos = new ArrayList<>(lista(json.path("avisos"), 20, 300));
            var pendencias = lista(json.path("pendencias"), 20, 300);
            if (tipo == TipoResposta.EXPRESSAO) {
                if (expressao == null) throw CloudflareAssistenteGateway.invalida();
                try {
                    // As referências vêm do grafo do motor, não da lista declarada pelo modelo.
                    variaveis = validarSugestao(expressao.trim(), catalogo);
                    expressao = expressao.trim();
                } catch (SugestaoRecusada recusa) {
                    return new Resposta(TipoResposta.PENDENCIA,
                            "O assistente sugeriu uma expressão que o motor recusou. Reformule o pedido ou escreva a expressão no editor.",
                            null, List.of(), List.of(AVISO_VALIDACAO), List.of(recusa.getMessage()));
                }
            } else if (expressao != null || !variaveis.isEmpty()) throw CloudflareAssistenteGateway.invalida();
            avisos.add(AVISO_VALIDACAO);
            return new Resposta(tipo, mensagem, expressao, variaveis, avisos, pendencias);
        } catch (RuntimeException exception) { throw CloudflareAssistenteGateway.invalida(); }
    }

    /**
     * Monta uma cópia transitória da configuração ativa com a sugestão (na variável alvo ou numa variável
     * temporária) e aplica as mesmas checagens do motor ao salvar: lista de permissão da AST, referências,
     * ciclos e avaliação de teste. Nada é persistido.
     */
    static List<String> validarSugestao(String expressao, Catalogo catalogo) {
        String alvo = catalogo.variavelAlvo() == null ? NOME_SUGESTAO : catalogo.variavelAlvo();
        var candidatas = new ArrayList<Variavel>();
        for (var v : catalogo.variaveis())
            candidatas.add(copia(v.nome(), TipoVariavel.valueOf(v.tipo()), v.nome().equals(alvo) ? expressao : v.expressao()));
        if (catalogo.variavelAlvo() == null) candidatas.add(copia(NOME_SUGESTAO, TipoVariavel.CALCULO, expressao));
        GrafoCalculo grafo;
        try {
            grafo = GrafoCalculo.construir(candidatas);
            grafo.validarAvaliacao();
        } catch (ReferenciaDesconhecidaException e) {
            throw new SugestaoRecusada("A expressão usa uma variável que não existe no motor.");
        } catch (CicloCalculoException | AutoReferenciaException e) {
            throw new SugestaoRecusada("A expressão criaria uma dependência circular entre variáveis.");
        } catch (MotorCalculoException | IllegalArgumentException e) {
            throw new SugestaoRecusada("A expressão não é aceita pelo motor: use só a sintaxe permitida e um resultado numérico.");
        }
        // Referências diretas do alvo = variáveis das quais o alvo é dependente direto.
        var referencias = new ArrayList<String>();
        for (var v : catalogo.variaveis())
            if (grafo.getDependentesDiretos(v.nome()).stream().map(NoCalculo::getNome).anyMatch(alvo::equals))
                referencias.add(v.nome());
        return List.copyOf(referencias);
    }

    private static Variavel copia(String nome, TipoVariavel tipo, String expressao) {
        Variavel variavel;
        if (tipo == TipoVariavel.CALCULO || tipo == TipoVariavel.CALCULO_CONTRATUAL) {
            var calculo = new Calculo();
            calculo.setExpressao(expressao);
            variavel = calculo;
        } else variavel = new Variavel();
        variavel.setNome(nome);
        variavel.setTipo(tipo);
        return variavel;
    }

    static final class SugestaoRecusada extends RuntimeException {
        SugestaoRecusada(String motivo) { super(motivo, null, false, false); }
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
        // Barra CPF, e-mail e telefone. Nomes de pessoas não são detectados.
        if (texto.matches("(?s).*\\b[0-9]{3}\\.?[0-9]{3}\\.?[0-9]{3}-?[0-9]{2}\\b.*")
                || texto.matches("(?s).*[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}.*")
                || texto.matches("(?s).*\\(?[0-9]{2}\\)?[ -]?[0-9]{4,5}[ -][0-9]{4}\\b.*"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Remova CPF, documentos e contatos antes de consultar o assistente.");
    }
}
