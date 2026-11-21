package br.ufpr.hrms.modulo.folha_pagamento.motor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufpr.hrms.modulo.folha_pagamento.model.Calculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoRubrica;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GrafoCalculoTest {

    @Test
    void calculatesInDependencyOrderWithTenDecimalPlacesAndTernaryBands() {
        // Ordem da lista propositalmente invertida: a ordem de cálculo vem do DAG.
        GrafoCalculo grafo = GrafoCalculo.construir(List.of(
                calculo("INSS", "#BRUTO * (#BRUTO <= 1500 ? 0.075 : (#BRUTO <= 3000 ? 0.09 : 0.12))"),
                calculo("BRUTO", "#SALARIO_BASE + #VALOR_HORAS_EXTRAS"),
                calculo("VALOR_HORAS_EXTRAS", "#VALOR_HORA * #HORAS_EXTRAS * 1.5"),
                calculo("VALOR_HORA", "#SALARIO_BASE / 220"),
                variavel("HORAS_EXTRAS", TipoVariavel.ENTRADA),
                variavel("SALARIO_BASE", TipoVariavel.CONTRATUAL)));

        ResultadoCalculo resultado = grafo.calcular(new EntradasCalculo(
                Map.of("HORAS_EXTRAS", new BigDecimal("10")),
                Map.of("SALARIO_BASE", new BigDecimal("3000.00")),
                Set.of()));

        Map<String, BigDecimal> valores = porNome(resultado);
        assertThat(valores.get("VALOR_HORA")).isEqualByComparingTo("13.6363636364");
        assertThat(valores.get("VALOR_HORAS_EXTRAS")).isEqualByComparingTo("204.5454545460");
        assertThat(valores.get("BRUTO")).isEqualByComparingTo("3204.5454545460");
        // Faixa > 3000: 3204.5454545460 * 0.12, sem arredondar a 2 casas no meio do cálculo.
        assertThat(valores.get("INSS")).isEqualByComparingTo("384.5454545455");
        assertThat(valores.keySet()).containsSubsequence("SALARIO_BASE", "VALOR_HORA", "BRUTO", "INSS");
        assertThat(resultado.pulados()).isEmpty();
    }

    @Test
    void skipsMissingContractualValuesAndDisabledContractualCalculationsWithTheirDependents() {
        GrafoCalculo grafo = GrafoCalculo.construir(List.of(
                variavel("SALARIO_BASE", TipoVariavel.CONTRATUAL),
                variavel("ADICIONAL_FIXO", TipoVariavel.CONTRATUAL),
                calculo("INSALUBRIDADE", TipoVariavel.CALCULO_CONTRATUAL, "#SALARIO_BASE * 0.2"),
                calculo("PERICULOSIDADE", TipoVariavel.CALCULO_CONTRATUAL, "#SALARIO_BASE * 0.3"),
                calculo("TOTAL_ADICIONAIS", "#INSALUBRIDADE + 1"),
                calculo("FIXO_DOBRADO", "#ADICIONAL_FIXO * 2"),
                calculo("BRUTO", "#SALARIO_BASE + 0")));

        ResultadoCalculo resultado = grafo.calcular(new EntradasCalculo(
                Map.of(),
                Map.of("SALARIO_BASE", new BigDecimal("1000")),
                Set.of("INSALUBRIDADE")));

        assertThat(porNome(resultado))
                .containsOnlyKeys("SALARIO_BASE", "INSALUBRIDADE", "TOTAL_ADICIONAIS", "BRUTO");
        assertThat(porNome(resultado).get("TOTAL_ADICIONAIS")).isEqualByComparingTo("201");
        assertThat(resultado.pulados()).extracting(Variavel::getNome)
                .containsExactlyInAnyOrder("ADICIONAL_FIXO", "FIXO_DOBRADO", "PERICULOSIDADE");
    }

    @Test
    void roundsRubricasToCentsBeforeDependentsUseThem() {
        Calculo inss = calculo("INSS", "#BASE * 0.075");
        inss.setTipoRubrica(TipoRubrica.DESCONTO);
        GrafoCalculo grafo = GrafoCalculo.construir(List.of(
                variavel("BASE", TipoVariavel.ENTRADA),
                inss,
                // Não rubrica: mantém 10 casas.
                calculo("FATOR", "#BASE / 3"),
                calculo("BASE_IRRF", "#BASE - #INSS")));

        Map<String, BigDecimal> valores = porNome(grafo.calcular(new EntradasCalculo(
                Map.of("BASE", new BigDecimal("1000.07")), Map.of(), Set.of())));

        // 1000.07 * 0.075 = 75.00525 -> 75.01 (rubrica); a base do IRRF usa o valor em centavos.
        assertThat(valores.get("INSS")).isEqualByComparingTo("75.01");
        assertThat(valores.get("BASE_IRRF")).isEqualByComparingTo("925.06");
        assertThat(valores.get("FATOR")).isEqualByComparingTo("333.3566666667");
    }

    @Test
    void failsWhenAnInputValueIsMissing() {
        GrafoCalculo grafo = GrafoCalculo.construir(List.of(variavel("FALTAS", TipoVariavel.ENTRADA)));

        assertThatThrownBy(() -> grafo.calcular(new EntradasCalculo(Map.of(), Map.of(), Set.of())))
                .isInstanceOf(EntradaAusenteException.class)
                .extracting("nomeVariavel").isEqualTo("FALTAS");
    }

    @Test
    void rejectsSelfReferenceSeparatelyFromCycles() {
        assertThatThrownBy(() -> GrafoCalculo.construir(List.of(calculo("A", "#A + 1"))))
                .isInstanceOf(AutoReferenciaException.class);

        assertThatThrownBy(() -> GrafoCalculo.construir(List.of(
                calculo("A", "#B + 1"),
                calculo("B", "#C + 1"),
                calculo("C", "#A + 1"))))
                .isInstanceOf(CicloCalculoException.class);
    }

    @Test
    void rejectsUnknownReferencesAndInvalidSyntax() {
        assertThatThrownBy(() -> GrafoCalculo.construir(List.of(calculo("A", "#NAO_EXISTE * 2"))))
                .isInstanceOf(ReferenciaDesconhecidaException.class)
                .extracting("referencia").isEqualTo("NAO_EXISTE");

        assertThatThrownBy(() -> GrafoCalculo.construir(List.of(calculo("A", "1 +"))))
                .isInstanceOf(ExpressaoInvalidaException.class);
        assertThatThrownBy(() -> GrafoCalculo.construir(List.of(calculo("A", "  "))))
                .isInstanceOf(ExpressaoInvalidaException.class);
    }

    @Test
    void rejectsConstructsOutsideTheAllowList() {
        List<String> proibidas = List.of(
                "T(java.lang.Runtime).getRuntime().exec('calc')",
                "new java.math.BigDecimal(1)",
                "#B.toString()",
                "#B = 5",
                "'texto'",
                "{1, 2}");
        for (String expressao : proibidas) {
            assertThatThrownBy(() -> GrafoCalculo.construir(List.of(
                    calculo("A", expressao), variavel("B", TipoVariavel.ENTRADA))))
                    .as(expressao)
                    .isInstanceOf(ExpressaoInvalidaException.class);
        }
    }

    @Test
    void wrapsRuntimeErrorsSuchAsDivisionByZero() {
        GrafoCalculo grafo = GrafoCalculo.construir(List.of(
                variavel("DIAS", TipoVariavel.ENTRADA),
                calculo("MEDIA", "100 / #DIAS")));

        assertThatThrownBy(() -> grafo.calcular(new EntradasCalculo(
                Map.of("DIAS", BigDecimal.ZERO), Map.of(), Set.of())))
                .isInstanceOf(AvaliacaoExpressaoException.class)
                .extracting("nomeVariavel").isEqualTo("MEDIA");
    }

    @Test
    void refusesToAssignTheOutputOfACalculatedNodeAndListsDirectDependents() {
        GrafoCalculo grafo = GrafoCalculo.construir(List.of(
                variavel("SALARIO_BASE", TipoVariavel.CONTRATUAL),
                calculo("BRUTO", "#SALARIO_BASE * 1"),
                calculo("INSS", "#BRUTO * 0.1"),
                calculo("FGTS", "#SALARIO_BASE * 0.08")));

        NoCalculo bruto = grafo.getNo("BRUTO").orElseThrow();
        assertThatThrownBy(() -> bruto.setSaida(new ContextoCalculo(), BigDecimal.ONE))
                .isInstanceOf(IllegalStateException.class);
        assertThat(grafo.getDependentesDiretos("SALARIO_BASE")).extracting(NoCalculo::getNome)
                .containsExactlyInAnyOrder("BRUTO", "FGTS");
        assertThat(grafo.getDependentesDiretos("INSS")).isEmpty();
    }

    private static Map<String, BigDecimal> porNome(ResultadoCalculo resultado) {
        Map<String, BigDecimal> valores = new java.util.LinkedHashMap<>();
        resultado.valores().forEach((variavel, valor) -> valores.put(variavel.getNome(), valor));
        return valores;
    }

    private static Variavel variavel(String nome, TipoVariavel tipo) {
        Variavel variavel = new Variavel();
        variavel.setNome(nome);
        variavel.setTipo(tipo);
        return variavel;
    }

    private static Calculo calculo(String nome, String expressao) {
        return calculo(nome, TipoVariavel.CALCULO, expressao);
    }

    private static Calculo calculo(String nome, TipoVariavel tipo, String expressao) {
        Calculo calculo = new Calculo();
        calculo.setNome(nome);
        calculo.setTipo(tipo);
        calculo.setExpressao(expressao);
        return calculo;
    }
}
