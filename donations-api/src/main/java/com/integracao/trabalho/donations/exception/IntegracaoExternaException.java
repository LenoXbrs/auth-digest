package com.integracao.trabalho.donations.exception;

/** Falha ao falar com uma API externa (Auth API): vira 503. */
public class IntegracaoExternaException extends RuntimeException {

    private final String servico;

    public IntegracaoExternaException(String servico, String mensagem, Throwable causa) {
        super(mensagem, causa);
        this.servico = servico;
    }

    public String getServico() {
        return servico;
    }
}
