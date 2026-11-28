package com.integracao.trabalho.usuarios.mensageria;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Mensagem que a Donations API publica quando uma instituição cria uma campanha
 * (routing key "campanha.publicada"). Mesmos campos do record de mesmo nome na Donations API.
 * <p>
 * Campos desconhecidos são ignorados: a Donations API pode acrescentar informações sem quebrar
 * este consumidor.
 *
 * @param eventoId     único por mensagem; use para não processar a mesma mensagem duas vezes
 * @param localEntrega endereço em texto, para transformar em coordenadas no Google Maps
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CampanhaPublicadaEvento(
        UUID eventoId,
        String tipo,
        Instant ocorridoEm,
        Long campanhaId,
        String titulo,
        String descricao,
        String categoria,
        String empresaUsername,
        String localEntrega,
        String horarioEntrega,
        List<Item> itens) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(String nome, String unidade, int quantidadeMeta, String observacao) {
    }
}
