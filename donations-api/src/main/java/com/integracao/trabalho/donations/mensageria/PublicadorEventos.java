package com.integracao.trabalho.donations.mensageria;

import com.integracao.trabalho.donations.exception.IntegracaoExternaException;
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
            rabbitTemplate.convertAndSend(exchange, evento.routingKey(), evento);
            log.info("Evento {} publicado na exchange {} com a chave {} (campanha {})",
                    evento.eventoId(), exchange, evento.routingKey(), evento.campanhaId());
        } catch (AmqpException e) {
            log.error("Não foi possível publicar o evento da campanha {} no RabbitMQ: {}",
                    evento.campanhaId(), e.getMessage());
        }
    }

    /**
     * Diferente da campanha, o aviso só existe para ser entregue: se o RabbitMQ estiver fora do ar,
     * a empresa recebe 503 e pode tentar de novo.
     */
    public void avisoPublicado(AvisoPublicadoEvento evento) {
        try {
            rabbitTemplate.convertAndSend(exchange, evento.routingKey(), evento);
            log.info("Aviso {} publicado na exchange {} com a chave {}", evento.eventoId(), exchange,
                    evento.routingKey());
        } catch (AmqpException e) {
            throw new IntegracaoExternaException("RabbitMQ",
                    "Não foi possível enviar o aviso agora. Tente novamente em instantes", e);
        }
    }
}
