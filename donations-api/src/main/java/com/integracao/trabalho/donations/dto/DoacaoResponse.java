package com.integracao.trabalho.donations.dto;

import com.integracao.trabalho.donations.model.StatusDoacao;
import com.integracao.trabalho.donations.model.UnidadeMedida;

import java.time.LocalDateTime;

public record DoacaoResponse(
        Long id,
        Long campanhaId,
        String campanhaTitulo,
        Long itemId,
        String itemNome,
        int quantidade,
        UnidadeMedida unidade,
        DoadorResponse doador,
        String mensagem,
        boolean anonima,
        StatusDoacao status,
        String localEntrega,
        String horarioEntrega,
        LocalDateTime criadoEm,
        LocalDateTime entregueEm
) {
}
