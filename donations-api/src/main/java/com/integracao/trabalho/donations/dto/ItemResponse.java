package com.integracao.trabalho.donations.dto;

import com.integracao.trabalho.donations.model.UnidadeMedida;

/**
 * Item com o progresso calculado a partir das doações.
 * quantidadeRestante = meta - prometida - entregue (nunca negativa).
 */
public record ItemResponse(Long id, String nome, UnidadeMedida unidade, String observacao, int quantidadeMeta,
                           long quantidadePrometida, long quantidadeEntregue, long quantidadeRestante,
                           int percentualEntregue) {
}
