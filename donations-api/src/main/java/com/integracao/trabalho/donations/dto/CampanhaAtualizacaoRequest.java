package com.integracao.trabalho.donations.dto;

import com.integracao.trabalho.donations.model.CategoriaCampanha;
import com.integracao.trabalho.donations.model.StatusCampanha;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Edição dos dados da campanha. Itens são adicionados/removidos por rotas próprias. */
public record CampanhaAtualizacaoRequest(
        @NotBlank @Size(max = 150)
        String titulo,

        @NotBlank @Size(max = 2000)
        String descricao,

        @NotNull
        CategoriaCampanha categoria,

        @NotNull
        StatusCampanha status,

        @NotBlank @Size(max = 255)
        String localEntrega,

        @NotBlank @Size(max = 150)
        String horarioEntrega
) {
}
