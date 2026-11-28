package com.integracao.trabalho.donations.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ do lado de quem publica.
 * <p>
 * A Donations API só conhece a EXCHANGE (o "correio"). Ela não sabe quais filas existem nem quem
 * vai ler: cada serviço interessado cria a sua fila e a liga à exchange pela routing key.
 * A exchange é do tipo topic, então dá para assinar "campanha.publicada" ou "campanha.*".
 */
@Configuration
public class RabbitConfig {

    /** Durável: continua existindo se o RabbitMQ reiniciar. Declarada na primeira conexão. */
    @Bean
    public TopicExchange eventosExchange(@Value("${mensageria.exchange}") String nome) {
        return new TopicExchange(nome, true, false);
    }

    /** As mensagens viajam em JSON (Jackson 3), legíveis por qualquer linguagem. */
    @Bean
    public MessageConverter conversorJson() {
        return new JacksonJsonMessageConverter();
    }
}
