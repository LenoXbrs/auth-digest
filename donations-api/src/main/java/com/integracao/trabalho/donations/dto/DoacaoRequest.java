package com.integracao.trabalho.donations.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** O doador (username) vem do token; aqui só os dados da doação de um item. */
public record DoacaoRequest(
        @NotNull
        Long itemId,

        @NotNull @Min(1) @Max(100000)
        Integer quantidade,

        @NotBlank @Size(max = 150)
        String nomeCompleto,

        @NotBlank
        @Pattern(regexp = "^\\(?\\d{2}\\)?\\s?9?\\d{4}-?\\d{4}$", message = "deve estar no formato (85) 98888-7777")
        String telefone,

        @Size(max = 500)
        String mensagem,

        boolean anonima
) {
}
