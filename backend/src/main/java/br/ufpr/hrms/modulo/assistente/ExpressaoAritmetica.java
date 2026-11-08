package br.ufpr.hrms.modulo.assistente;

import java.math.BigDecimal;
import java.util.*;

/** Gramática temporária. Gera SpEL controlado; nunca avalia expressões. */
public final class ExpressaoAritmetica {
    private ExpressaoAritmetica() { }
    public record Resultado(String spel, List<String> dependencias) { }

    public static Resultado validar(String texto, Set<String> identificadores) {
        if (texto == null || texto.isBlank() || texto.length() > 1000)
            throw new IllegalArgumentException("Expressão deve ter entre 1 e 1000 caracteres.");
        var parser = new Parser(texto, identificadores);
        String spel = parser.expressao(0);
        parser.espacos();
        if (parser.pos != texto.length()) throw erro();
        return new Resultado(spel, List.copyOf(parser.dependencias));
    }

    public static void validarCiclos(Map<String, List<String>> grafo) {
        if (grafo.size() > 100) throw new IllegalArgumentException("Catálogo limitado a 100 variáveis.");
        var visitados = new HashSet<String>();
        for (String id : grafo.keySet()) visitar(id, grafo, visitados, new HashSet<>());
    }

    private static void visitar(String id, Map<String, List<String>> grafo, Set<String> vistos, Set<String> pilha) {
        if (pilha.contains(id)) throw new IllegalArgumentException("As expressões contêm um ciclo.");
        if (vistos.contains(id)) return;
        if (!grafo.containsKey(id)) throw new IllegalArgumentException("Referência não cadastrada.");
        pilha.add(id);
        for (String dep : grafo.get(id)) visitar(dep, grafo, vistos, pilha);
        pilha.remove(id);
        vistos.add(id);
    }

    private static IllegalArgumentException erro() {
        return new IllegalArgumentException("Sintaxe inválida. Use identificadores cadastrados, ponto decimal, + - * / e parênteses.");
    }

    private static final class Parser {
        final String texto;
        final Set<String> ids;
        final Set<String> dependencias = new LinkedHashSet<>();
        int pos;
        int tokens;
        Parser(String texto, Set<String> ids) { this.texto = texto; this.ids = ids; }
        void espacos() { while (pos < texto.length() && Character.isWhitespace(texto.charAt(pos))) pos++; }
        boolean aceitar(char c) {
            espacos();
            if (pos < texto.length() && texto.charAt(pos) == c) {
                pos++;
                if (++tokens > 256) throw new IllegalArgumentException("Expressão excede 256 tokens.");
                return true;
            }
            return false;
        }
        String expressao(int nivel) {
            String esquerda = produto(nivel);
            while (true) {
                if (aceitar('+')) esquerda = "(" + esquerda + " + " + produto(nivel) + ")";
                else if (aceitar('-')) esquerda = "(" + esquerda + " - " + produto(nivel) + ")";
                else return esquerda;
            }
        }
        String produto(int nivel) {
            String esquerda = unario(nivel);
            while (true) {
                if (aceitar('*')) esquerda = "(" + esquerda + " * " + unario(nivel) + ")";
                else if (aceitar('/')) esquerda = "(" + esquerda + " / " + unario(nivel) + ")";
                else return esquerda;
            }
        }
        String unario(int nivel) {
            if (nivel > 32) throw new IllegalArgumentException("Expressão excede 32 níveis.");
            if (aceitar('+')) return "(+" + unario(nivel + 1) + ")";
            if (aceitar('-')) return "(-" + unario(nivel + 1) + ")";
            if (aceitar('(')) {
                String valor = expressao(nivel + 1);
                if (!aceitar(')')) throw erro();
                return valor;
            }
            espacos();
            int inicio = pos;
            while (pos < texto.length() && (Character.isLetterOrDigit(texto.charAt(pos)) || texto.charAt(pos) == '_' || texto.charAt(pos) == '.')) pos++;
            String token = texto.substring(inicio, pos);
            if (++tokens > 256) throw new IllegalArgumentException("Expressão excede 256 tokens.");
            if (token.matches("[a-z][a-z0-9_]{0,63}")) {
                if (!ids.contains(token)) throw new IllegalArgumentException("Referência não cadastrada.");
                dependencias.add(token);
                return "#" + token;
            }
            if (!token.matches("[0-9]{1,16}(\\.[0-9]{1,8})?")) throw erro();
            return new BigDecimal(token).stripTrailingZeros().toPlainString();
        }
    }
}
