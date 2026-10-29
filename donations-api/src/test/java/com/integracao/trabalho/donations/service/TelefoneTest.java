package com.integracao.trabalho.donations.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TelefoneTest {

    @Test
    void validaCelularEFixoComDdd() {
        assertThat(Telefone.valido("(85) 98888-7777")).isTrue();
        assertThat(Telefone.valido("85988887777")).isTrue();
        assertThat(Telefone.valido("(85) 3333-4444")).isTrue();
        assertThat(Telefone.valido("98888-7777")).isFalse();
        assertThat(Telefone.valido("123")).isFalse();
    }

    @Test
    void formata() {
        assertThat(Telefone.formatar("85988887777")).isEqualTo("(85) 98888-7777");
        assertThat(Telefone.formatar("8533334444")).isEqualTo("(85) 3333-4444");
    }
}
