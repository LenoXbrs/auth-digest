package com.integracao.trabalho.donations.repository;

import com.integracao.trabalho.donations.model.StatusDoacao;

/** Soma das quantidades doadas de um item em um status (resultado de consulta agregada). */
public record TotalPorItem(Long itemId, StatusDoacao status, Long quantidade) {
}
