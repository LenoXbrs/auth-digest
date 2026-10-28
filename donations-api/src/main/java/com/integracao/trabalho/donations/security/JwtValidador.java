package com.integracao.trabalho.donations.security;

import com.integracao.trabalho.donations.exception.NaoAutenticadoException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.IncorrectClaimException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MissingClaimException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;

/**
 * Valida o JWT emitido pela Auth API depois do login Digest.
 * <p>
 * O token é assinado com HMAC-SHA256 (HS256) usando um segredo compartilhado entre as duas APIs
 * (variável JWT_SECRET). Aqui conferimos assinatura, expiração (exp), emissor (iss) e os claims
 * "role" e "username". Se o usuário fez logout, quem descobre é o {@link VerificadorSessao}.
 */
@Component
public class JwtValidador {

    private static final long TOLERANCIA_RELOGIO_SEGUNDOS = 30;

    private final SecretKey chave;
    private final String issuerEsperado;

    public JwtValidador(@Value("${auth.jwt.secret}") String segredoBase64,
                        @Value("${auth.jwt.issuer}") String issuerEsperado) {
        this.chave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(segredoBase64));
        this.issuerEsperado = issuerEsperado;
    }

    public UsuarioAutenticado validar(String token) {
        Claims claims;
        try {
            claims = Jwts.parser()
                    .verifyWith(chave)
                    .requireIssuer(issuerEsperado)
                    .clockSkewSeconds(TOLERANCIA_RELOGIO_SEGUNDOS)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            throw traduzir(e);
        }
        return extrairUsuario(claims, token);
    }

    private UsuarioAutenticado extrairUsuario(Claims claims, String token) {
        // A Auth API coloca o id no "sub" e o username num claim próprio.
        String username = texto(claims.get("username"));
        if (username == null) {
            username = claims.getSubject();
        }
        if (username == null || username.isBlank()) {
            throw new NaoAutenticadoException("invalid_token", "Token sem o claim 'username'");
        }

        String perfilClaim = texto(claims.get("role"));
        if (perfilClaim == null) {
            perfilClaim = texto(claims.get("perfil"));
        }
        if (perfilClaim == null) {
            throw new NaoAutenticadoException("invalid_token", "Token sem o perfil do usuário (claim 'role')");
        }
        TipoPerfil perfil;
        try {
            perfil = TipoPerfil.valueOf(perfilClaim.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new NaoAutenticadoException("invalid_token", "Perfil desconhecido no token: " + perfilClaim);
        }

        if (claims.getExpiration() == null) {
            throw new NaoAutenticadoException("invalid_token", "Token sem data de expiração ('exp')");
        }
        Instant expiraEm = claims.getExpiration().toInstant();

        return new UsuarioAutenticado(username, idDoUsuario(claims.getSubject()), texto(claims.get("email")),
                perfil, expiraEm, token);
    }

    private static Long idDoUsuario(String subject) {
        if (subject == null || !subject.matches("\\d+")) {
            return null;
        }
        return Long.valueOf(subject);
    }

    private static String texto(Object valor) {
        return valor instanceof String s && !s.isBlank() ? s : null;
    }

    private static NaoAutenticadoException traduzir(RuntimeException e) {
        String mensagem;
        if (e instanceof ExpiredJwtException) {
            mensagem = "Token expirado. Faça login novamente na Auth API";
        } else if (e instanceof SignatureException) {
            mensagem = "Assinatura do token inválida";
        } else if (e instanceof IncorrectClaimException || e instanceof MissingClaimException) {
            mensagem = "Token não foi emitido pela Auth API (claim 'iss' inválido)";
        } else {
            mensagem = "Token inválido ou malformado";
        }
        return new NaoAutenticadoException("invalid_token", mensagem);
    }
}
