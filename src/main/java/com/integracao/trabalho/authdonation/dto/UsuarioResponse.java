package com.integracao.trabalho.authdonation.dto;

import com.integracao.trabalho.authdonation.model.TipoPerfil;
import com.integracao.trabalho.authdonation.model.Usuario;

public record UsuarioResponse(Long id, String username, String email, TipoPerfil perfil) {

    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getUsername(),
                usuario.getEmail(),
                usuario.getPerfil().getNome()
        );
    }
}
