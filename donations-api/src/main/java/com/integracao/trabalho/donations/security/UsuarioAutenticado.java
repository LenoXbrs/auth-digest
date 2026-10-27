package com.integracao.trabalho.donations.security;

import java.time.Instant;

/**
 * Usuário extraído de um JWT válido. Não vem do banco da Donations API:
 * todos os dados chegam assinados pela Auth API.
 *
 * @param username claim "sub"
 * @param id       claim "uid" (id do usuário no auth_db; pode faltar)
 * @param email    claim "email" (pode faltar)
 * @param perfil   claim "perfil"
 * @param expiraEm claim "exp"
 * @param token    o JWT original, repassado à Auth API quando a Donations API consulta dados de usuários
 */
public record UsuarioAutenticado(String username, Long id, String email, TipoPerfil perfil, Instant expiraEm,
                                 String token) {

    /** Não imprime o token em logs. */
    @Override
    public String toString() {
        return "UsuarioAutenticado[username=" + username + ", perfil=" + perfil + "]";
    }

    public boolean is(TipoPerfil outro) {
        return perfil == outro;
    }

    public boolean isAdmin() {
        return perfil == TipoPerfil.ADMIN;
    }
}
