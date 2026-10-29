package com.integracao.trabalho.authdonation.service;

import com.integracao.trabalho.authdonation.exception.RegraNegocioException;
import com.integracao.trabalho.authdonation.model.TokenRevogado;
import com.integracao.trabalho.authdonation.repository.TokenRevogadoRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Controla a sessão aberta pelo JWT: confere o token recebido em "Authorization: Bearer"
 * e faz o logout guardando o jti do token na lista de revogados.
 */
@Service
public class SessaoService {

    private static final String PREFIXO = "Bearer ";

    private final JwtService jwtService;
    private final TokenRevogadoRepository tokenRevogadoRepository;

    public SessaoService(JwtService jwtService, TokenRevogadoRepository tokenRevogadoRepository) {
        this.jwtService = jwtService;
        this.tokenRevogadoRepository = tokenRevogadoRepository;
    }

    /** Valida assinatura, emissor e expiração, e recusa tokens encerrados por logout. */
    @Transactional(readOnly = true)
    public Claims validar(String authorization) {
        if (authorization == null || !authorization.regionMatches(true, 0, PREFIXO, 0, PREFIXO.length())) {
            throw new RegraNegocioException(HttpStatus.UNAUTHORIZED, "Envie o token no cabeçalho Authorization: Bearer <token>");
        }
        Claims claims;
        try {
            claims = jwtService.validarToken(authorization.substring(PREFIXO.length()).trim());
        } catch (JwtException | IllegalArgumentException e) {
            throw new RegraNegocioException(HttpStatus.UNAUTHORIZED, "Token inválido ou expirado");
        }
        if (claims.getId() == null || tokenRevogadoRepository.existsByJti(claims.getId())) {
            throw new RegraNegocioException(HttpStatus.UNAUTHORIZED, "Sessão encerrada. Faça login novamente");
        }
        return claims;
    }

    /** Logout: o token deixa de valer aqui e na Donations API, que consulta GET /auth/sessao. */
    @Transactional
    public void encerrar(String authorization) {
        Claims claims = validar(authorization);
        LocalDateTime expiraEm = LocalDateTime.ofInstant(claims.getExpiration().toInstant(), ZoneId.systemDefault());
        tokenRevogadoRepository.save(new TokenRevogado(claims.getId(), expiraEm));
    }

    /** Tokens revogados que já expirariam sozinhos não precisam mais ficar guardados. */
    @Scheduled(fixedDelayString = "PT30M")
    @Transactional
    public void limparRevogadosExpirados() {
        tokenRevogadoRepository.deleteExpirados(LocalDateTime.now());
    }
}
