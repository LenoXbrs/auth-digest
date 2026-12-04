package com.integracao.trabalho.donations.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Aviso da empresa para os seguidores. Ex.:
 * {"titulo": "Faltam cobertores", "mensagem": "A noite vai ser fria...", "campanhaId": 2,
 *  "itens": [{"nome": "Cobertor", "unidade": "UNIDADE", "quantidadeMeta": 20}]}
 *
 * @param campanhaId opcional; se vier, precisa ser uma campanha da própria empresa
 * @param itens      opcional; o que a empresa está precisando
 */
public record AvisoRequest(
        @NotBlank @Size(max = 150)
        String titulo,
        @NotBlank @Size(max = 1000)
        String mensagem,
        Long campanhaId,
        @Size(max = 30)
        List<@Valid ItemRequest> itens
) {
}
