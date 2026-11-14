package br.ufpr.hrms.modulo.folha_pagamento.motor;

import br.ufpr.hrms.modulo.folha_pagamento.model.Calculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.DirectedAcyclicGraph;
import org.springframework.expression.ParseException;
import org.springframework.expression.spel.SpelNode;
import org.springframework.expression.spel.ast.FloatLiteral;
import org.springframework.expression.spel.ast.IntLiteral;
import org.springframework.expression.spel.ast.LongLiteral;
import org.springframework.expression.spel.ast.OpAnd;
import org.springframework.expression.spel.ast.OpDivide;
import org.springframework.expression.spel.ast.OpEQ;
import org.springframework.expression.spel.ast.OpGE;
import org.springframework.expression.spel.ast.OpGT;
import org.springframework.expression.spel.ast.OpLE;
import org.springframework.expression.spel.ast.OpLT;
import org.springframework.expression.spel.ast.OpMinus;
import org.springframework.expression.spel.ast.OpModulus;
import org.springframework.expression.spel.ast.OpMultiply;
import org.springframework.expression.spel.ast.OpNE;
import org.springframework.expression.spel.ast.OpOr;
import org.springframework.expression.spel.ast.OpPlus;
import org.springframework.expression.spel.ast.OperatorNot;
import org.springframework.expression.spel.ast.RealLiteral;
import org.springframework.expression.spel.ast.Ternary;
import org.springframework.expression.spel.ast.VariableReference;
import org.springframework.expression.spel.standard.SpelExpression;
import org.springframework.expression.spel.standard.SpelExpressionParser;

// DAG de um fluxo, reconstruído a cada execução/validação (sem cache).
// Aresta dependente -> dependência; calcula-se na ordem topológica reversa.
public final class GrafoCalculo {

    private static final SpelExpressionParser PARSER = new SpelExpressionParser();

    // Lista de permissão: só aritmética, comparação, lógica, ternário, literais numéricos e #VARIAVEL.
    private static final Set<Class<? extends SpelNode>> NOS_PERMITIDOS = Set.of(
            IntLiteral.class, LongLiteral.class, RealLiteral.class, FloatLiteral.class,
            VariableReference.class,
            OpPlus.class, OpMinus.class, OpMultiply.class, OpDivide.class, OpModulus.class,
            OpLT.class, OpLE.class, OpGT.class, OpGE.class, OpEQ.class, OpNE.class,
            OpAnd.class, OpOr.class, OperatorNot.class,
            Ternary.class
    );

    private final DirectedAcyclicGraph<NoCalculo, DefaultEdge> grafo;
    private final Map<String, NoCalculo> nosPorNome;
    private final List<NoCalculo> ordemCalculo;

    private GrafoCalculo(DirectedAcyclicGraph<NoCalculo, DefaultEdge> grafo, Map<String, NoCalculo> nosPorNome) {
        this.grafo = grafo;
        this.nosPorNome = Collections.unmodifiableMap(nosPorNome);
        List<NoCalculo> topologica = new ArrayList<>();
        grafo.iterator().forEachRemaining(topologica::add);
        Collections.reverse(topologica);
        this.ordemCalculo = List.copyOf(topologica);
    }

    // Aceita entidades transitórias: o service valida a configuração candidata antes de salvar.
    public static GrafoCalculo construir(Collection<? extends Variavel> variaveis) {
        Map<String, NoCalculo> nosPorNome = new LinkedHashMap<>();
        for (Variavel variavel : variaveis) {
            if (nosPorNome.put(variavel.getNome(), criarNo(variavel)) != null) {
                throw new IllegalArgumentException("Variável duplicada no fluxo: " + variavel.getNome());
            }
        }

        DirectedAcyclicGraph<NoCalculo, DefaultEdge> grafo = new DirectedAcyclicGraph<>(DefaultEdge.class);
        nosPorNome.values().forEach(grafo::addVertex);
        for (NoCalculo no : nosPorNome.values()) {
            for (String referencia : no.getReferencias()) {
                if (referencia.equals(no.getNome())) {
                    throw new AutoReferenciaException(no.getNome());
                }
                NoCalculo dependencia = nosPorNome.get(referencia);
                if (dependencia == null) {
                    throw new ReferenciaDesconhecidaException(no.getNome(), referencia);
                }
                try {
                    grafo.addEdge(no, dependencia);
                } catch (IllegalArgumentException cicloDetectado) {
                    // O DirectedAcyclicGraph recusa a aresta que fecharia um ciclo.
                    throw new CicloCalculoException(no.getNome(), referencia);
                }
            }
        }
        return new GrafoCalculo(grafo, nosPorNome);
    }

    public ResultadoCalculo calcular(EntradasCalculo entradas) {
        ContextoCalculo contexto = new ContextoCalculo();
        Set<NoCalculo> pulados = new HashSet<>();
        Map<Variavel, BigDecimal> valores = new LinkedHashMap<>();

        for (NoCalculo no : ordemCalculo) {
            if (pulados.contains(no)) {
                continue;
            }
            switch (no.getTipo()) {
                case ENTRADA -> {
                    BigDecimal valor = entradas.entradas().get(no.getNome());
                    if (valor == null) {
                        throw new EntradaAusenteException(no.getNome());
                    }
                    no.setSaida(contexto, valor);
                }
                case CONTRATUAL -> {
                    BigDecimal valor = entradas.contratuais().get(no.getNome());
                    if (valor == null) {
                        pular(no, pulados);
                        continue;
                    }
                    no.setSaida(contexto, valor);
                }
                case CALCULO_CONTRATUAL -> {
                    if (!entradas.calculosContratuaisHabilitados().contains(no.getNome())) {
                        pular(no, pulados);
                        continue;
                    }
                    no.calcular(contexto);
                }
                case CALCULO -> no.calcular(contexto);
            }
            valores.put(no.getVariavel(), no.getSaida(contexto));
        }

        Set<Variavel> variaveisPuladas = new LinkedHashSet<>();
        ordemCalculo.stream().filter(pulados::contains).forEach(no -> variaveisPuladas.add(no.getVariavel()));
        return new ResultadoCalculo(valores, variaveisPuladas);
    }

    // Avaliação de teste, com todas as entradas = 1, ao salvar variáveis: barra resultado não numérico ou infinito.
    // Erro aritmético (divisão por zero) é tolerado: pode ser só efeito do valor 1.
    public void validarAvaliacao() {
        ContextoCalculo contexto = new ContextoCalculo();
        for (NoCalculo no : ordemCalculo) {
            if (!no.ehCalculado()) {
                no.setSaida(contexto, BigDecimal.ONE);
                continue;
            }
            try {
                no.calcular(contexto);
            } catch (AvaliacaoExpressaoException excecao) {
                if (!causadaPorErroAritmetico(excecao)) {
                    throw new ExpressaoInvalidaException(no.getNome(), excecao.getMessage(), excecao);
                }
                contexto.definir(no.getNome(), BigDecimal.ONE);
            }
        }
    }

    public List<NoCalculo> getOrdemCalculo() {
        return ordemCalculo;
    }

    public Optional<NoCalculo> getNo(String nome) {
        return Optional.ofNullable(nosPorNome.get(nome));
    }

    // Quem referencia diretamente a variável (bloqueio de exclusão, propagação de renomeação).
    public Set<NoCalculo> getDependentesDiretos(String nome) {
        NoCalculo no = nosPorNome.get(nome);
        if (no == null) {
            return Set.of();
        }
        Set<NoCalculo> dependentes = new LinkedHashSet<>();
        grafo.incomingEdgesOf(no).forEach(aresta -> dependentes.add(grafo.getEdgeSource(aresta)));
        return dependentes;
    }

    // Ancestrais no DAG = dependentes diretos e indiretos (a aresta aponta para a dependência).
    private void pular(NoCalculo no, Set<NoCalculo> pulados) {
        pulados.add(no);
        pulados.addAll(grafo.getAncestors(no));
    }

    private static boolean causadaPorErroAritmetico(Throwable excecao) {
        for (Throwable causa = excecao; causa != null; causa = causa.getCause()) {
            if (causa instanceof ArithmeticException) {
                return true;
            }
        }
        return false;
    }

    private static NoCalculo criarNo(Variavel variavel) {
        if (!NoCalculo.ehTipoCalculado(variavel.getTipo())) {
            return new NoCalculo(variavel, null, Set.of());
        }
        if (!(variavel instanceof Calculo calculo)) {
            throw new IllegalStateException("A variável " + variavel.getNome() + " é calculada mas não é um Calculo.");
        }
        String texto = calculo.getExpressao();
        if (texto == null || texto.isBlank()) {
            throw new ExpressaoInvalidaException(variavel.getNome(), "expressão vazia");
        }
        SpelExpression expressao;
        try {
            expressao = PARSER.parseRaw(texto);
        } catch (ParseException excecao) {
            throw new ExpressaoInvalidaException(variavel.getNome(), excecao.getSimpleMessage(), excecao);
        }
        Set<String> referencias = new LinkedHashSet<>();
        inspecionar(variavel.getNome(), expressao.getAST(), referencias);
        return new NoCalculo(variavel, expressao, referencias);
    }

    private static void inspecionar(String nomeVariavel, SpelNode no, Set<String> referencias) {
        if (!NOS_PERMITIDOS.contains(no.getClass())) {
            throw new ExpressaoInvalidaException(nomeVariavel, "construção não permitida: " + no.toStringAST());
        }
        if (no instanceof VariableReference) {
            // toStringAST() devolve "#NOME".
            referencias.add(no.toStringAST().substring(1));
        }
        for (int indice = 0; indice < no.getChildCount(); indice++) {
            inspecionar(nomeVariavel, no.getChild(indice), referencias);
        }
    }
}
