package com.integracao.trabalho.donations.exception;

/** Usuário passou do limite de requisições por minuto: vira 429. */
public class LimiteRequisicoesException extends RuntimeException {

    private final long segundosParaLiberar;

    public LimiteRequisicoesException(long segundosParaLiberar) {
        super("Limite de requisições por minuto excedido. Tente novamente em " + segundosParaLiberar + "s");
        this.segundosParaLiberar = segundosParaLiberar;
    }

    public long getSegundosParaLiberar() {
        return segundosParaLiberar;
    }
}
