package com.integracao.trabalho.donations.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

/** Gera tokens do mesmo jeito que o JwtService da Auth API, para testar sem ela no ar. */
final class TokensDeTeste {

    static final SecretKey SEGREDO_AUTH_API = Jwts.SIG.HS256.key().build();
    static final SecretKey OUTRO_SEGREDO = Jwts.SIG.HS256.key().build();

    private TokensDeTeste() {
    }

    static JwtValidador validador() {
        return new JwtValidador(Encoders.BASE64.encode(SEGREDO_AUTH_API.getEncoded()), "auth-api");
    }

    static String token(String username, String perfil) {
        return token(username, perfil, "auth-api", Instant.now().plus(15, ChronoUnit.MINUTES), SEGREDO_AUTH_API);
    }

    static String token(String username, String perfil, String issuer, Instant expiracao, SecretKey segredo) {
        var builder = Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject("7")
                .issuer(issuer)
                .issuedAt(Date.from(Instant.now().minus(1, ChronoUnit.MINUTES)))
                .expiration(Date.from(expiracao))
                .claim("username", username)
                .claim("email", username + "@exemplo.com");
        if (perfil != null) {
            builder.claim("role", perfil);
        }
        return builder.signWith(segredo).compact();
    }
}
