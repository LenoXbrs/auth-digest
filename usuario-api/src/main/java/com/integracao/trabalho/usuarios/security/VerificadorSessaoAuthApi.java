package com.integracao.trabalho.usuarios.security;

import com.integracao.trabalho.usuarios.exception.NaoAutenticadoException;
import com.integracao.trabalho.usuarios.integration.AuthApiClient;
import org.springframework.stereotype.Component;

/** Pergunta à Auth API (GET /auth/sessao) se o token ainda vale. Requisição externa nº 1. */
@Component
public class VerificadorSessaoAuthApi implements VerificadorSessao {

    private final AuthApiClient authApiClient;

    public VerificadorSessaoAuthApi(AuthApiClient authApiClient) {
        this.authApiClient = authApiClient;
    }

    @Override
    public void verificar(UsuarioAutenticado usuario) {
        if (!authApiClient.sessaoAtiva(usuario.token())) {
            throw new NaoAutenticadoException("invalid_token",
                    "Sessão encerrada na Auth API (logout). Faça login novamente");
        }
    }
}
