package br.ufpr.hrms.modulo.folha_pagamento.motor;

import static org.assertj.core.api.Assertions.assertThat;

import br.ufpr.hrms.modulo.folha_pagamento.model.Calculo;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoRubrica;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import br.ufpr.hrms.modulo.folha_pagamento.model.Variavel;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

// Casos de "doc/simulacoes motor de calculo/", calculados com a configuração real da demonstração: as
// variáveis e fórmulas são lidas do seed congelado (db/demo/02-folha-pagamento.sql), não copiadas para cá.
// Os valores esperados são os registrados nas simulações.
class SimulacoesFolhaDemonstracaoTest {

    private static final Pattern VARIAVEL = Pattern.compile(
            "\\((\\d+), 'FOLHA_PAGAMENTO', '([A-Z0-9_]+)', '([A-Z_]+)', (NULL|'[A-Z]+'), (?:true|false), (NULL|'[^']*')\\)");
    private static final Pattern CALCULO = Pattern.compile("\\((\\d+), '([^']*)'\\)");

    private static List<Variavel> configuracao;

    @BeforeAll
    static void lerSeed() throws IOException {
        String sql;
        try (InputStream entrada = SimulacoesFolhaDemonstracaoTest.class
                .getResourceAsStream("/db/demo/02-folha-pagamento.sql")) {
            sql = new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
        }
        String trechoCalculos = sql.substring(sql.indexOf("INSERT INTO calculo"), sql.indexOf(";", sql.indexOf("INSERT INTO calculo")));
        Map<Long, String> expressoes = new HashMap<>();
        Matcher calculos = CALCULO.matcher(trechoCalculos);
        while (calculos.find()) {
            expressoes.put(Long.valueOf(calculos.group(1)), calculos.group(2));
        }
        configuracao = new ArrayList<>();
        Matcher variaveis = VARIAVEL.matcher(sql);
        while (variaveis.find()) {
            if (!variaveis.group(5).equals("NULL")) {
                continue; // excluída logicamente
            }
            TipoVariavel tipo = TipoVariavel.valueOf(variaveis.group(3));
            Variavel variavel;
            if (tipo == TipoVariavel.CALCULO || tipo == TipoVariavel.CALCULO_CONTRATUAL) {
                Calculo calculo = new Calculo();
                calculo.setExpressao(expressoes.get(Long.valueOf(variaveis.group(1))));
                variavel = calculo;
            } else {
                variavel = new Variavel();
            }
            variavel.setNome(variaveis.group(2));
            variavel.setTipo(tipo);
            if (!variaveis.group(4).equals("NULL")) {
                variavel.setTipoRubrica(TipoRubrica.valueOf(variaveis.group(4).replace("'", "")));
            }
            configuracao.add(variavel);
        }
        assertThat(configuracao).hasSize(29);
    }

    @Test
    void mensalistaComHorasExtrasEFalta() {
        Map<String, BigDecimal> valores = calcular(
                Map.of("HORAS_EXTRAS_50", "12", "FALTAS_DIAS", "1", "DIAS_UTEIS", "25", "DIAS_REPOUSO", "5"),
                contrato("3500.00", "220", "2", "0.08"));

        assertThat(valores.get("SALARIO_MENSALISTA")).isEqualByComparingTo("3383.33");
        assertThat(valores.get("SALARIO_HORISTA")).isEqualByComparingTo("0");
        assertThat(valores.get("VALOR_HORAS_EXTRAS")).isEqualByComparingTo("286.36");
        assertThat(valores.get("DSR")).isEqualByComparingTo("57.27");
        assertThat(valores.get("BASE_INSS")).isEqualByComparingTo("3726.96");
        assertThat(valores.get("INSS")).isEqualByComparingTo("335.84");
        assertThat(valores.get("BASE_IRRF")).isEqualByComparingTo("3011.94");
        assertThat(valores.get("IRRF_TABELA")).isEqualByComparingTo("57.631");
        assertThat(valores.get("IRRF")).isEqualByComparingTo("0.00");
        assertThat(valores.get("FGTS")).isEqualByComparingTo("298.16");
        assertThat(liquido(valores)).isEqualByComparingTo("3391.12");
    }

    @Test
    void horistaComHorasExtrasAdicionalNoturnoEFalta() {
        Map<String, BigDecimal> valores = calcular(
                Map.of("HORAS_TRABALHADAS", "174", "HORAS_EXTRAS_50", "10", "HORAS_ADICIONAL_NOTURNO", "12",
                        "DIAS_UTEIS", "25", "DIAS_REPOUSO", "5"),
                contrato("3960.00", "220", "1", "0.08"));

        assertThat(valores.get("SALARIO_HORA")).isEqualByComparingTo("18");
        assertThat(valores.get("SALARIO_HORISTA")).isEqualByComparingTo("3132.00");
        assertThat(valores.get("SALARIO_MENSALISTA")).isEqualByComparingTo("0");
        assertThat(valores.get("VALOR_HORAS_EXTRAS")).isEqualByComparingTo("270.00");
        assertThat(valores.get("VALOR_ADICIONAL_NOTURNO")).isEqualByComparingTo("43.20");
        assertThat(valores.get("DSR")).isEqualByComparingTo("689.04");
        assertThat(valores.get("BASE_INSS")).isEqualByComparingTo("4134.24");
        assertThat(valores.get("INSS")).isEqualByComparingTo("384.71");
        assertThat(valores.get("BASE_IRRF")).isEqualByComparingTo("3527.04");
        assertThat(valores.get("IRRF")).isEqualByComparingTo("0.00");
        assertThat(valores.get("FGTS")).isEqualByComparingTo("330.74");
        assertThat(liquido(valores)).isEqualByComparingTo("3749.53");
    }

    @Test
    void aprendizPorHoraComFaltaEFgtsDeDoisPorCento() {
        // Hora mínima = salário mínimo / 220 (R$ 1.621,00 / 220).
        Map<String, BigDecimal> valores = calcular(
                Map.of("HORAS_TRABALHADAS", "119", "DIAS_UTEIS", "25", "DIAS_REPOUSO", "5"),
                contrato("1621.00", "220", "0", "0.02"));

        assertThat(valores.get("SALARIO_HORA")).isEqualByComparingTo("7.3681818182");
        assertThat(valores.get("SALARIO_HORISTA")).isEqualByComparingTo("876.81");
        assertThat(valores.get("DSR")).isEqualByComparingTo("175.36");
        assertThat(valores.get("BASE_INSS")).isEqualByComparingTo("1052.17");
        assertThat(valores.get("INSS")).isEqualByComparingTo("78.91");
        assertThat(valores.get("IRRF")).isEqualByComparingTo("0.00");
        assertThat(valores.get("FGTS")).isEqualByComparingTo("21.04");
        assertThat(liquido(valores)).isEqualByComparingTo("973.26");
    }

    private static Map<String, String> contrato(
            String remuneracao, String horasMensais, String dependentes, String aliquotaFgts
    ) {
        return Map.of("REMUNERACAO", remuneracao, "HORAS_MENSAIS", horasMensais, "DEPENDENTES_IRRF", dependentes,
                "PERCENTUAL_INSALUBRIDADE", "0", "ALIQUOTA_FGTS", aliquotaFgts);
    }

    // Entradas não informadas valem 0, como no processamento do upload; com INSS, sem vale-transporte nem auxílio.
    private static Map<String, BigDecimal> calcular(Map<String, String> entradas, Map<String, String> contratuais) {
        Map<String, BigDecimal> todasEntradas = new HashMap<>();
        configuracao.stream().filter(v -> v.getTipo() == TipoVariavel.ENTRADA)
                .forEach(v -> todasEntradas.put(v.getNome(), new BigDecimal(entradas.getOrDefault(v.getNome(), "0"))));
        Map<String, BigDecimal> valoresContrato = new HashMap<>();
        contratuais.forEach((nome, valor) -> valoresContrato.put(nome, new BigDecimal(valor)));
        ResultadoCalculo resultado = GrafoCalculo.construir(configuracao)
                .calcular(new EntradasCalculo(todasEntradas, valoresContrato, Set.of("INSS")));
        Map<String, BigDecimal> porNome = new LinkedHashMap<>();
        resultado.valores().forEach((variavel, valor) -> porNome.put(variavel.getNome(), valor));
        return porNome;
    }

    // Líquido = proventos − descontos (rubricas já em centavos), como em FolhaPagamento.
    private static BigDecimal liquido(Map<String, BigDecimal> valores) {
        BigDecimal liquido = BigDecimal.ZERO;
        for (Variavel variavel : configuracao) {
            BigDecimal valor = valores.get(variavel.getNome());
            if (valor == null || variavel.getTipoRubrica() == null) {
                continue;
            }
            if (variavel.getTipoRubrica() == TipoRubrica.PROVENTO) {
                liquido = liquido.add(valor);
            } else if (variavel.getTipoRubrica() == TipoRubrica.DESCONTO) {
                liquido = liquido.subtract(valor);
            }
        }
        return liquido;
    }
}
