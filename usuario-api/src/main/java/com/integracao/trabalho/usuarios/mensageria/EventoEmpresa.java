package com.integracao.trabalho.usuarios.mensageria;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Qualquer evento que uma empresa publica na exchange (routing key empresa.{id}.*).
 * Junta os campos do CampanhaPublicadaEvento e do AvisoPublicadoEvento da Donations API:
 * a campanha traz "descricao", o aviso traz "mensagem". Campos desconhecidos são ignorados,
 * então a Donations API pode acrescentar informações sem quebrar este consumidor.
 *
 * @param eventoId único por mensagem; se a mesma mensagem chegar duas vezes, ninguém é avisado de novo
 * @param tipo     "campanha.publicada" ou "aviso.publicado"
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EventoEmpresa(
        UUID eventoId,
        String tipo,
        Instant ocorridoEm,
        Long empresaId,
        String empresaUsername,
        Long campanhaId,
        String titulo,
        String descricao,
        String mensagem,
        String localEntrega,
        String horarioEntrega,
        List<Item> itens) {

    public static final String CAMPANHA_PUBLICADA = "campanha.publicada";
    public static final String AVISO_PUBLICADO = "aviso.publicado";

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(String nome, String unidade, int quantidadeMeta, String observacao) {
    }

    public String texto() {
        return mensagem != null && !mensagem.isBlank() ? mensagem : descricao;
    }
}
