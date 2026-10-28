package com.integracao.trabalho.donations.dto;

import com.integracao.trabalho.donations.model.CategoriaCampanha;
import com.integracao.trabalho.donations.model.StatusCampanha;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Combina duas fontes: dados locais (donations_db: campanha, itens e progresso das doações)
 * e dados do responsável vindos da Auth API.
 */
public record CampanhaResponse(
        Long id,
        String titulo,
        String descricao,
        CategoriaCampanha categoria,
        StatusCampanha status,
        boolean aceitandoDoacoes,
        String localEntrega,
        String horarioEntrega,
        ResponsavelResponse responsavel,
        List<ItemResponse> itens,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
}
