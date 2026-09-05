package br.ufpr.hrms.modulo.admissao.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CpfValidoValidatorTest {

    @Test
    void acceptsCpfWithValidDigits() {
        assertThat(DocumentoNormalizador.cpfValido("111.444.777-35")).isTrue();
    }

    @Test
    void rejectsCpfWithRepeatedDigits() {
        assertThat(DocumentoNormalizador.cpfValido("111.111.111-11")).isFalse();
    }

    @Test
    void rejectsCpfWithInvalidCheckDigits() {
        assertThat(DocumentoNormalizador.cpfValido("11144477734")).isFalse();
    }

    @Test
    void rejectsCpfWithArbitraryCharactersEvenWhenItsDigitsAreValid() {
        assertThat(DocumentoNormalizador.cpfValido("111a444b777-35")).isFalse();
    }
}
