package com.integracao.trabalho.donations.dto;

import com.integracao.trabalho.donations.model.UnidadeMedida;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Item pedido pela campanha. Ex.: {"nome": "Arroz 5 kg", "unidade": "PACOTE", "quantidadeMeta": 50} */
public record ItemRequest(
        @NotBlank @Size(max = 100)
        String nome,

        @NotNull
        UnidadeMedida unidade,

        @NotNull @Min(1) @Max(100000)
        Integer quantidadeMeta,

        @Size(max = 255)
        String observacao
) {
}
