package com.integracao.trabalho.authdonation.exception;


public class AutenticacaoDigestException extends RuntimeException {

    private final boolean stale;

    public AutenticacaoDigestException(String mensagem) {
        this(mensagem, false);
    }

    public AutenticacaoDigestException(String mensagem, boolean stale) {
        super(mensagem);
        this.stale = stale;
    }

    public boolean isStale() {
        return stale;
    }
}
