package com.integracao.trabalho.donations.dto;

import java.time.Instant;
import java.util.UUID;

/** O aviso foi entregue ao RabbitMQ; os seguidores recebem a notificação pela API Usuário. */
public record AvisoResponse(UUID eventoId, String routingKey, Instant publicadoEm) {
}
