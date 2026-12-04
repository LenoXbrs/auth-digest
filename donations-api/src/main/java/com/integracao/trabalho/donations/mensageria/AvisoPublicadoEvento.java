package com.integracao.trabalho.donations.mensageria;

import com.integracao.trabalho.donations.dto.AvisoRequest;
import com.integracao.trabalho.donations.model.Campanha;
import com.integracao.trabalho.donations.security.UsuarioAutenticado;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Aviso que a EMPRESA manda para quem a segue ("estamos precisando de..."), publicado com a routing key
 * empresa.{id}.aviso. Mesmo formato de campos do CampanhaPublicadaEvento, para a API Usuário ler os dois
 * com um único consumidor.
 *
 * @param campanhaId opcional: a campanha a que o aviso se refere (local e horário de entrega vêm dela)
 */
public record AvisoPublicadoEvento(
        UUID eventoId,
        String tipo,
        Instant ocorridoEm,
        Long campanhaId,
        String titulo,
        String mensagem,
        Long empresaId,
        String empresaUsername,
        String localEntrega,
        String horarioEntrega,
        List<CampanhaPublicadaEvento.Item> itens) {

    public static final String TIPO = "aviso.publicado";

    public static AvisoPublicadoEvento de(AvisoRequest request, UsuarioAutenticado empresa, Campanha campanha) {
        List<CampanhaPublicadaEvento.Item> itens = request.itens() == null ? List.of() : request.itens().stream()
                .map(i -> new CampanhaPublicadaEvento.Item(i.nome(), i.unidade().name(), i.quantidadeMeta(),
                        i.observacao()))
                .toList();
        return new AvisoPublicadoEvento(UUID.randomUUID(), TIPO, Instant.now(),
                campanha == null ? null : campanha.getId(), request.titulo(), request.mensagem(),
                empresa.id(), empresa.username(),
                campanha == null ? null : campanha.getLocalEntrega(),
                campanha == null ? null : campanha.getHorarioEntrega(), itens);
    }

    public String routingKey() {
        return RotasEmpresa.de(empresaId, RotasEmpresa.AVISO);
    }
}
