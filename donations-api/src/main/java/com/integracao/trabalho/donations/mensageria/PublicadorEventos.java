package com.integracao.trabalho.donations.mensageria;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Envia os eventos da Donations API para o RabbitMQ.
 * <p>
 * Só publica DEPOIS que a transação que salvou a campanha terminou com sucesso (AFTER_COMMIT):
 * assim nunca sai aviso de uma campanha que deu erro e não existe no banco.
 * <p>
 * Se o RabbitMQ estiver fora do ar, a campanha continua criada (a empresa recebe 201) e o erro
 * vai para o log. A Donations API não depende de quem consome os eventos.
 */
@Component
public class PublicadorEventos {

    private static final Logger log = LoggerFactory.getLogger(PublicadorEventos.class);

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;

    public PublicadorEventos(RabbitTemplate rabbitTemplate, @Value("${mensageria.exchange}") String exchange) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void campanhaPublicada(CampanhaPublicadaEvento evento) {
        try {
            rabbitTemplate.convertAndSend(exchange, CampanhaPublicadaEvento.ROUTING_KEY, evento);
            log.info("Evento {} publicado na exchange {} (campanha {}, empresa {})",
                    evento.eventoId(), exchange, evento.campanhaId(), evento.empresaUsername());
        } catch (AmqpException e) {
            log.error("Não foi possível publicar o evento da campanha {} no RabbitMQ: {}",
                    evento.campanhaId(), e.getMessage());
        }
    }
}
