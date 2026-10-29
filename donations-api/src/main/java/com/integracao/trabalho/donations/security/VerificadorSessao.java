package com.integracao.trabalho.donations.security;

/**
 * Confere se a sessão do usuário ainda está aberta. Um JWT válido pode ter sido encerrado
 * por logout antes de expirar; só a Auth API sabe disso.
 */
@FunctionalInterface
public interface VerificadorSessao {

    /** @throws com.integracao.trabalho.donations.exception.NaoAutenticadoException se a sessão foi encerrada */
    void verificar(UsuarioAutenticado usuario);
}
