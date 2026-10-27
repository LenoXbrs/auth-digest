package com.integracao.trabalho.donations.exception;

/** Token ausente, malformado, expirado ou com assinatura inválida: vira 401. */
public class NaoAutenticadoException extends RuntimeException {

    /** Código de erro do cabeçalho WWW-Authenticate (RFC 6750): invalid_request ou invalid_token. */
    private final String codigoErro;

    public NaoAutenticadoException(String codigoErro, String mensagem) {
        super(mensagem);
        this.codigoErro = codigoErro;
    }

    public String getCodigoErro() {
        return codigoErro;
    }
}
