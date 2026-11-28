package com.integracao.trabalho.usuarios.mensageria;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ do lado de quem consome.
 * <pre>
 * Donations API ──"campanha.publicada"──► exchange doamais.eventos (topic)
 *                                              │ binding "campanha.publicada"
 *                                              ▼
 *                              fila usuario-api.campanha-publicada ──(erro)──► doamais.eventos.dlx
 *                                              │                                     │
 *                                       consumidor (alertas)              fila ...campanha-publicada.dlq
 * </pre>
 * A fila é durável: se a API Usuário estiver fora do ar, as mensagens esperam nela.
 * Mensagens que derem erro ao processar vão para a fila de erros (dead letter queue)
 * em vez de travar a fila principal ou sumir.
 */
@Configuration
public class RabbitConfig {

    /** Mesma exchange que a Donations API usa para publicar (declarar dos dois lados é seguro). */
    @Bean
    public TopicExchange eventosExchange(@Value("${mensageria.exchange}") String nome) {
        return new TopicExchange(nome, true, false);
    }

    /** Exchange que recebe as mensagens que falharam. */
    @Bean
    public DirectExchange deadLetterExchange(@Value("${mensageria.exchange}") String nome) {
        return new DirectExchange(nome + ".dlx", true, false);
    }

    @Bean
    public Queue filaCampanhaPublicada(@Value("${mensageria.fila-campanha-publicada}") String nome,
                                       DirectExchange deadLetterExchange) {
        return QueueBuilder.durable(nome)
                .deadLetterExchange(deadLetterExchange.getName())
                .deadLetterRoutingKey(nome + ".dlq")
                .build();
    }

    @Bean
    public Queue filaCampanhaPublicadaErros(@Value("${mensageria.fila-campanha-publicada}") String nome) {
        return QueueBuilder.durable(nome + ".dlq").build();
    }

    /** "Assina" o evento: tudo o que for publicado com a chave campanha.publicada cai na nossa fila. */
    @Bean
    public Binding bindingCampanhaPublicada(@Qualifier("filaCampanhaPublicada") Queue filaCampanhaPublicada,
                                            TopicExchange eventosExchange) {
        return BindingBuilder.bind(filaCampanhaPublicada).to(eventosExchange).with("campanha.publicada");
    }

    @Bean
    public Binding bindingCampanhaPublicadaErros(
            @Qualifier("filaCampanhaPublicadaErros") Queue filaCampanhaPublicadaErros,
            DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(filaCampanhaPublicadaErros).to(deadLetterExchange)
                .with(filaCampanhaPublicadaErros.getName());
    }

    /** JSON (Jackson 3): o @RabbitListener converte a mensagem direto para CampanhaPublicadaEvento. */
    @Bean
    public MessageConverter conversorJson() {
        return new JacksonJsonMessageConverter();
    }
}
