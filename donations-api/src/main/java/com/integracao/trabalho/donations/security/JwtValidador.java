package com.integracao.trabalho.donations.security;

import com.integracao.trabalho.donations.exception.NaoAutenticadoException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.IncorrectClaimException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MissingClaimException;
import io.jsonwebtoken.security.SignatureException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.PublicKey;
import java.time.Instant;

/**
 * Valida o JWT emitido pela Auth API depois do login Digest.
 * <p>
 * Verificações: assinatura RS256 com a chave pública da Auth API, expiração (exp),
 * emissor (iss) e presença dos claims "sub" e "perfil".
 * A Donations API nunca vê senha nem HA1: só confia no que a Auth API assinou.
 */
@Component
public class JwtValidador {

    private static final long TOLERANCIA_RELOGIO_SEGUNDOS = 30;

    private final ChavePublicaProvider chavePublicaProvider;
    private final String issuerEsperado;

    public JwtValidador(ChavePublicaProvider chavePublicaProvider,
                        @Value("${auth.jwt.issuer}") String issuerEsperado) {
        this.chavePublicaProvider = chavePublicaProvider;
        this.issuerEsperado = issuerEsperado;
    }

    public UsuarioAutenticado validar(String token) {
        try {
            return extrairUsuario(lerClaims(token, chavePublicaProvider.obter()), token);
        } catch (SignatureException e) {
            // A Auth API pode ter gerado um novo par de chaves; tenta mais uma vez com a chave atualizada.
            if (chavePublicaProvider.recarregarSePossivel()) {
                try {
                    return extrairUsuario(lerClaims(token, chavePublicaProvider.obter()), token);
                } catch (JwtException segundaFalha) {
                    throw traduzir(segundaFalha);
                }
            }
            throw traduzir(e);
        } catch (JwtException e) {
            throw traduzir(e);
        }
    }

    private Claims lerClaims(String token, PublicKey chave) {
        return Jwts.parser()
                .verifyWith(chave)
                .requireIssuer(issuerEsperado)
                .clockSkewSeconds(TOLERANCIA_RELOGIO_SEGUNDOS)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private UsuarioAutenticado extrairUsuario(Claims claims, String token) {
        String username = claims.getSubject();
        if (username == null || username.isBlank()) {
            throw new NaoAutenticadoException("invalid_token", "Token sem o claim 'sub'");
        }

        Object perfilClaim = claims.get("perfil");
        if (perfilClaim == null) {
            throw new NaoAutenticadoException("invalid_token", "Token sem o claim 'perfil'");
        }
        TipoPerfil perfil;
        try {
            perfil = TipoPerfil.valueOf(perfilClaim.toString().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new NaoAutenticadoException("invalid_token", "Perfil desconhecido no token: " + perfilClaim);
        }

        Long id = claims.get("uid") instanceof Number numero ? numero.longValue() : null;
        String email = claims.get("email") instanceof String texto ? texto : null;
        Instant expiraEm = claims.getExpiration() == null ? null : claims.getExpiration().toInstant();
        if (expiraEm == null) {
            throw new NaoAutenticadoException("invalid_token", "Token sem data de expiração ('exp')");
        }

        return new UsuarioAutenticado(username, id, email, perfil, expiraEm, token);
    }

    private static NaoAutenticadoException traduzir(JwtException e) {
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
