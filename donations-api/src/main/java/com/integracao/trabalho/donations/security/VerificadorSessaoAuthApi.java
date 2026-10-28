package com.integracao.trabalho.donations.security;

import com.integracao.trabalho.donations.exception.NaoAutenticadoException;
import com.integracao.trabalho.donations.integration.AuthApiClient;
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
