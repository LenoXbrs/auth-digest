package com.integracao.trabalho.donations.mensageria;

import com.integracao.trabalho.donations.model.Campanha;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Mensagem publicada no RabbitMQ quando uma EMPRESA cria uma campanha.
 * <p>
 * É o "contrato" entre a Donations API (quem publica) e a API Usuário (quem consome):
 * os dois lados usam os mesmos nomes de campos, em JSON. Os enums vão como texto para
 * o consumidor não depender das classes da Donations API.
 *
 * @param eventoId        identificador único da mensagem; o consumidor usa para não processar duas vezes
 * @param tipo            sempre "campanha.publicada" (também é a routing key)
 * @param ocorridoEm      quando a campanha foi salva
 * @param localEntrega    endereço em texto, que o consumidor transforma em coordenadas no Google Maps
 */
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

    /** Routing key usada na exchange de eventos (topic). */
    public static final String ROUTING_KEY = "campanha.publicada";

    /** Um item pedido na campanha. */
    public record Item(String nome, String unidade, int quantidadeMeta, String observacao) {
    }

    public static CampanhaPublicadaEvento de(Campanha campanha) {
        List<Item> itens = campanha.getItens().stream()
                .map(i -> new Item(i.getNome(), i.getUnidade().name(), i.getQuantidadeMeta(), i.getObservacao()))
                .toList();
        return new CampanhaPublicadaEvento(UUID.randomUUID(), ROUTING_KEY, Instant.now(), campanha.getId(),
                campanha.getTitulo(), campanha.getDescricao(), campanha.getCategoria().name(),
                campanha.getEmpresaUsername(), campanha.getLocalEntrega(), campanha.getHorarioEntrega(), itens);
    }
}
