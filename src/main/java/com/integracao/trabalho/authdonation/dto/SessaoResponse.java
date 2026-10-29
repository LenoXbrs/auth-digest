package com.integracao.trabalho.authdonation.dto;

import io.jsonwebtoken.Claims;

import java.time.Instant;

/** Situação do token enviado: quem é o usuário e até quando a sessão vale. */
public record SessaoResponse(boolean ativa, String usuarioId, String username, String perfil, Instant expiraEm) {

    public static SessaoResponse de(Claims claims) {
        return new SessaoResponse(
                true,
                claims.getSubject(),
                claims.get("username", String.class),
                claims.get("role", String.class),
                claims.getExpiration().toInstant());
    }
}
