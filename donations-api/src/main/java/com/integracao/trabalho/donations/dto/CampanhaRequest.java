package com.integracao.trabalho.donations.dto;

import com.integracao.trabalho.donations.model.CategoriaCampanha;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Criação de campanha, já com a lista de itens pedidos (pelo menos um). */
public record CampanhaRequest(
        @NotBlank @Size(max = 150)
        String titulo,

        @NotBlank @Size(max = 2000)
        String descricao,

        @NotNull
        CategoriaCampanha categoria,

        @NotBlank @Size(max = 255)
        String localEntrega,

        @NotBlank @Size(max = 150)
        String horarioEntrega,

        @NotEmpty @Size(max = 30)
        List<@Valid ItemRequest> itens
) {
}
