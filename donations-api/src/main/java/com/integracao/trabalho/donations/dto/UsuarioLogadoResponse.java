package com.integracao.trabalho.donations.dto;

import com.integracao.trabalho.donations.security.TipoPerfil;

import java.time.Instant;
import java.util.List;

/** O que a Donations API sabe sobre quem está chamando (tudo vem do JWT). */
public record UsuarioLogadoResponse(String username, Long id, String email, TipoPerfil perfil,
                                    Instant tokenExpiraEm, List<String> permissoes) {
}
