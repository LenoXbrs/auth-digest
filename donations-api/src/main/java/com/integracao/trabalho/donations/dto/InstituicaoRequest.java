package com.integracao.trabalho.donations.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record InstituicaoRequest(
        @NotBlank @Size(max = 150)
        String nome,

        @Pattern(regexp = "\\d{2}\\.?\\d{3}\\.?\\d{3}/?\\d{4}-?\\d{2}", message = "CNPJ inválido")
        String cnpj,

        @Size(max = 20)
        String telefone,

        @NotBlank @Pattern(regexp = "\\d{5}-?\\d{3}", message = "CEP deve ter 8 dígitos")
        String cep,

        @NotBlank @Size(max = 150)
        String logradouro,

        @NotBlank @Size(max = 10)
        String numero,

        @Size(max = 60)
        String complemento,

        @NotBlank @Size(max = 80)
        String bairro,

        @NotBlank @Size(max = 80)
        String cidade,

        @NotBlank @Pattern(regexp = "[A-Za-z]{2}", message = "UF deve ter 2 letras")
        String uf,

        @Size(max = 150)
        String horarioAtendimento
) {
}
