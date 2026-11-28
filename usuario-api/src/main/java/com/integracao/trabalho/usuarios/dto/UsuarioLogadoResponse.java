package com.integracao.trabalho.usuarios.dto;

import com.integracao.trabalho.usuarios.security.TipoPerfil;

import java.time.Instant;
import java.util.List;

/** O que a API Usuário sabe sobre quem está chamando (tudo vem do JWT). */
public record UsuarioLogadoResponse(String username, Long id, String email, TipoPerfil perfil,
                                    Instant tokenExpiraEm, List<String> permissoes) {
}
