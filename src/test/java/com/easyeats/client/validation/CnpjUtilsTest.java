package com.easyeats.client.validation;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CnpjUtilsTest {

    @Test
    void aceitaCnpjNumericoComMascara() {
        assertThat(CnpjUtils.isValid("11.222.333/0001-81")).isTrue();
    }

    @Test
    void aceitaCnpjNumericoSemMascara() {
        assertThat(CnpjUtils.isValid("11222333000181")).isTrue();
    }

    @Test
    void aceitaCnpjAlfanumericoDoExemploDaReceita() {
        assertThat(CnpjUtils.isValid("12.ABC.345/01DE-35")).isTrue();
        assertThat(CnpjUtils.isValid("12abc34501de35")).isTrue();
    }

    @Test
    void rejeitaDigitoVerificadorIncorreto() {
        assertThat(CnpjUtils.isValid("11.222.333/0001-82")).isFalse();
        assertThat(CnpjUtils.isValid("12.ABC.345/01DE-36")).isFalse();
    }

    @Test
    void rejeitaTamanhoOuFormatoInvalido() {
        assertThat(CnpjUtils.isValid("1122233300018")).isFalse();
        assertThat(CnpjUtils.isValid("11222333000AB1")).isFalse();
        assertThat(CnpjUtils.isValid("")).isFalse();
        assertThat(CnpjUtils.isValid(null)).isFalse();
    }

    @Test
    void rejeitaSequenciaDeCaracteresIguais() {
        assertThat(CnpjUtils.isValid("00000000000000")).isFalse();
    }

    @Test
    void normalizaRemovendoMascaraEPadronizandoMaiusculas() {
        assertThat(CnpjUtils.normalize("12.abc.345/01de-35")).isEqualTo("12ABC34501DE35");
        assertThat(CnpjUtils.normalize(null)).isNull();
    }
}
