package br.ufpr.hrms.modulo.assistente;

import static org.assertj.core.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ExpressaoAritmeticaTest {
    @Test void geraSpelComPrecedenciaEDependenciasUnicas() {
        var r = ExpressaoAritmetica.validar("salario_base * (fator + -1.50) + fator", Set.of("salario_base", "fator"));
        assertThat(r.spel()).isEqualTo("((#salario_base * (#fator + (-1.5))) + #fator)");
        assertThat(r.dependencias()).containsExactly("salario_base", "fator");
    }
    @ParameterizedTest
    @ValueSource(strings = {"T(java.lang.Runtime).getRuntime()", "#salario_base", "new Object()", "a.b", "1,5", "1e3", "2^3", "a[0]", "a ? 1 : 0", "()", "2 3", "a +", "ausente", "1.123456789", "SALARIO", "NaN", "1..2"})
    void rejeitaCodigoEGramaticaNaoSuportada(String texto) {
        assertThatThrownBy(() -> ExpressaoAritmetica.validar(texto, Set.of("a", "salario_base")))
                .isInstanceOf(IllegalArgumentException.class);
    }
    @Test void limitaTamanhoProfundidadeETokens() {
        for (var texto : List.of("1".repeat(1001), "(".repeat(34) + "1" + ")".repeat(34), "-".repeat(34) + "1", "1+".repeat(130) + "1"))
            assertThatThrownBy(() -> ExpressaoAritmetica.validar(texto, Set.of())).isInstanceOf(IllegalArgumentException.class);
    }
    @Test void detectaCiclosReferenciasAusentesEAutoReferencia() {
        for (var grafo : List.of(Map.of("a", List.of("a")), Map.of("a", List.of("b"), "b", List.of("a")), Map.of("a", List.of("b"))))
            assertThatThrownBy(() -> ExpressaoAritmetica.validarCiclos(grafo)).isInstanceOf(IllegalArgumentException.class);
        ExpressaoAritmetica.validarCiclos(Map.of("a", List.of(), "b", List.of("a")));
    }
    @Test void naoConfundeSintaxeComAvaliacaoFiscalOuDivisaoPorZero() {
        assertThat(ExpressaoAritmetica.validar("1 / 0", Set.of()).spel()).isEqualTo("(1 / 0)");
    }
}
