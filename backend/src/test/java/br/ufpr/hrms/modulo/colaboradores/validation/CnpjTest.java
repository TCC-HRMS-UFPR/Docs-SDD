package br.ufpr.hrms.modulo.colaboradores.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CnpjTest {

    @ParameterizedTest
    @ValueSource(strings = {"11222333000181", "11.222.333/0001-81", "12ABC34501DE35", "12.ABC.345/01DE-35", "12abc34501de35"})
    void aceitaCnpjNumericoEAlfanumerico(String cnpj) {
        assertThat(Cnpj.valido(cnpj)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"11222333000182", "12ABC34501DE36", "12ABC34501DEAB", "00000000000000", "1122233300018", "", "12ABC34501DE3!"})
    void recusaCnpjInvalido(String cnpj) {
        assertThat(Cnpj.valido(cnpj)).isFalse();
    }

    @Test
    void normalizaRemovendoPontuacaoEColocandoEmMaiusculas() {
        assertThat(Cnpj.normalizar("12.abc.345/01de-35")).isEqualTo("12ABC34501DE35");
    }
}
