package br.ufpr.hrms.modulo.colaboradores.validation;

import java.util.Locale;
import java.util.regex.Pattern;

// CNPJ numérico ou alfanumérico: 12 caracteres [0-9A-Z] seguidos de 2 dígitos verificadores.
// No cálculo do DV cada caractere vale o código ASCII menos 48 (0-9 = 0-9, A = 17 ... Z = 42).
public final class Cnpj {

    private static final Pattern FORMATO = Pattern.compile("[0-9A-Z]{12}[0-9]{2}");
    private static final Pattern SEPARADORES = Pattern.compile("[.\\-/\\s]");
    private static final int[] PESOS_PRIMEIRO_DV = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_SEGUNDO_DV = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private Cnpj() {
    }

    public static String normalizar(String valor) {
        return valor == null ? null : SEPARADORES.matcher(valor).replaceAll("").toUpperCase(Locale.ROOT);
    }

    public static boolean valido(String valor) {
        String cnpj = normalizar(valor);
        if (cnpj == null || !FORMATO.matcher(cnpj).matches() || cnpj.chars().distinct().count() == 1) {
            return false;
        }
        int primeiro = digitoVerificador(cnpj.substring(0, 12), PESOS_PRIMEIRO_DV);
        int segundo = digitoVerificador(cnpj.substring(0, 12) + primeiro, PESOS_SEGUNDO_DV);
        return cnpj.charAt(12) - '0' == primeiro && cnpj.charAt(13) - '0' == segundo;
    }

    private static int digitoVerificador(String base, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += (base.charAt(i) - '0') * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
