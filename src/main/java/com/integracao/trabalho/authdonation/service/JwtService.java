package com.integracao.trabalho.authdonation.service;

import com.integracao.trabalho.authdonation.dto.TokenResponse;
import com.integracao.trabalho.authdonation.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * Gera e valida JWTs assinados com HMAC-SHA256. A mesma chave é configurada
 * na Donations API, que valida os tokens emitidos aqui.
 */
@Service
public class JwtService {

    public static final String CLAIM_ROLE = "role";

    private final SecretKey chave;
    private final String issuer;
    private final Duration expiracao;

    public JwtService(@Value("${auth.jwt.secret}") String secretBase64,
                      @Value("${auth.jwt.issuer}") String issuer,
                      @Value("${auth.jwt.expiracao}") Duration expiracao) {

        this.chave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretBase64));
        this.issuer = issuer;
        this.expiracao = expiracao;
    }

    public TokenResponse gerarToken(Usuario usuario) {
        Instant agora = Instant.now();

        String token = Jwts.builder()
                .subject(String.valueOf(usuario.getId()))
                .claim(CLAIM_ROLE, usuario.getPerfil().getNome().name())
                .issuer(issuer)
                .issuedAt(Date.from(agora))
                .expiration(Date.from(agora.plus(expiracao)))
                .signWith(chave)
                .compact();

        return TokenResponse.bearer(token, expiracao.toSeconds());
    }


    public Claims validarToken(String token) {
        return Jwts.parser()
                .verifyWith(chave)
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
