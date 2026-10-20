package com.integracao.trabalho.authdonation.dto;

import com.integracao.trabalho.authdonation.model.TipoPerfil;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegistroUsuarioRequest(


        @NotBlank
        @Size(max = 100)
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "deve conter apenas letras, números, '.', '_' ou '-'")
        String username,

        @NotBlank
        @Email
        @Size(max = 150)
        String email,

        @NotBlank
        @Size(min = 8, max = 72)
        String senha,

        @NotNull
        TipoPerfil perfil
) {
}
