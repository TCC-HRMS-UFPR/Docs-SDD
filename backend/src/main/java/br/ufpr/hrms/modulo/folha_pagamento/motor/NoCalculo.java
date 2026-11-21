package br.ufpr.hrms.modulo.folha_pagamento.motor;

import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;
import lombok.Getter;
import org.springframework.expression.Expression;

// Vértice do DAG (NoMotorCalculo no diagrama). A saída fica no ContextoCalculo, não no nó,
// para o mesmo grafo servir a vários contratos.
@Getter
public class NoCalculo {

    private static final int CASAS_RUBRICA = 2;

    private final Variavel variavel;

    // Null quando a variável não é calculada.
    private final Expression expressao;

    // Nomes referenciados como #NOME na expressão.
    private final Set<String> referencias;

    NoCalculo(Variavel variavel, Expression expressao, Set<String> referencias) {
        this.variavel = variavel;
        this.expressao = expressao;
        this.referencias = Set.copyOf(referencias);
    }

    public String getNome() {
        return variavel.getNome();
    }

    public TipoVariavel getTipo() {
        return variavel.getTipo();
    }

    public boolean ehCalculado() {
        return ehTipoCalculado(variavel.getTipo());
    }

    public BigDecimal getSaida(ContextoCalculo contexto) {
        return contexto.obter(getNome());
    }

    public void setSaida(ContextoCalculo contexto, BigDecimal valor) {
        if (ehCalculado()) {
            throw new IllegalStateException("A saída de " + getNome() + " vem da expressão e não pode ser atribuída.");
        }
        contexto.definir(getNome(), valor);
    }

    void calcular(ContextoCalculo contexto) {
        Object resultado;
        try {
            resultado = expressao.getValue(contexto.spel());
        } catch (RuntimeException excecao) {
            // EvaluationException do SpEL ou ArithmeticException do BigDecimal (ex.: divisão por zero).
            throw new AvaliacaoExpressaoException(getNome(), excecao.getMessage(), excecao);
        }
        BigDecimal valor = paraBigDecimal(resultado);
        // Rubrica é valor pago/descontado: entra no contexto já em centavos, e é esse valor que os
        // dependentes usam (ex.: a base do IRRF deduz o INSS efetivamente retido). Demais seguem com 10 casas.
        if (variavel.ehRubrica()) {
            valor = valor.setScale(CASAS_RUBRICA, RoundingMode.HALF_EVEN);
        }
        contexto.definir(getNome(), valor);
    }

    private BigDecimal paraBigDecimal(Object resultado) {
        if (resultado instanceof BigDecimal decimal) {
            return decimal;
        }
        if (resultado instanceof Double || resultado instanceof Float) {
            double valor = ((Number) resultado).doubleValue();
            if (!Double.isFinite(valor)) {
                throw new AvaliacaoExpressaoException(getNome(), "resultado não finito (" + valor + ")", null);
            }
        }
        if (resultado instanceof Number numero) {
            // toString evita a imprecisão binária de new BigDecimal(double).
            return new BigDecimal(numero.toString());
        }
        throw new AvaliacaoExpressaoException(getNome(), "o resultado deve ser numérico, mas foi "
                + (resultado == null ? "nulo" : resultado.getClass().getSimpleName()), null);
    }

    static boolean ehTipoCalculado(TipoVariavel tipo) {
        return tipo == TipoVariavel.CALCULO || tipo == TipoVariavel.CALCULO_CONTRATUAL;
    }
}
