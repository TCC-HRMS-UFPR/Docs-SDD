package br.ufpr.hrms.modulo.admissao.validation;

import java.util.Locale;
import java.util.regex.Pattern;

public final class DocumentoNormalizador {

    public static final String UF_PATTERN = "(?i)(AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO)";
    public static final String TELEFONE_PATTERN = "(?:\\+55 ?)?(?:\\([1-9]\\d\\) ?|[1-9]\\d)[2-9]\\d{3,4}-?\\d{4}";

    private static final Pattern CPF_NUMERICO = Pattern.compile("\\d{11}");
    private static final Pattern CPF_COM_MASCARA = Pattern.compile("\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}");

    private DocumentoNormalizador() {
    }

    public static String apenasDigitos(String value) {
        return value == null ? "" : value.replaceAll("\\D", "");
    }

    public static String uf(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    public static boolean cpfValido(String value) {
        if (value == null || !cpfPossuiFormatoPermitido(value)) {
            return false;
        }

        String cpf = apenasDigitos(value);

        if (cpf.length() != 11 || cpf.chars().distinct().count() == 1) {
            return false;
        }

        return digitoValido(cpf, 9) && digitoValido(cpf, 10);
    }

    private static boolean cpfPossuiFormatoPermitido(String value) {
        return CPF_NUMERICO.matcher(value).matches() || CPF_COM_MASCARA.matcher(value).matches();
    }

    private static boolean digitoValido(String cpf, int position) {
        int sum = 0;
        int weight = position + 1;

        for (int index = 0; index < position; index++) {
            sum += Character.digit(cpf.charAt(index), 10) * weight--;
        }

        int remainder = (sum * 10) % 11;
        int expected = remainder == 10 ? 0 : remainder;
        return Character.digit(cpf.charAt(position), 10) == expected;
    }
}
