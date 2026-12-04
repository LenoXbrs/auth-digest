package com.integracao.trabalho.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Pedido para seguir uma instituição. */
public record InscricaoRequest(
        @Schema(description = "Username da instituição (perfil EMPRESA na Auth API)", example = "igreja.sao.jose")
        @NotBlank @Size(max = 100) String empresaUsername) {
}
