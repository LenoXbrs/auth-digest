package com.integracao.trabalho.usuarios.mensageria;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Cria exchange, filas e bindings assim que a API sobe, para a fila já existir e guardar
 * as mensagens mesmo antes de alguém consumi-las.
 * <p>
 * Se o RabbitMQ estiver fora do ar, a API sobe do mesmo jeito (inscrições continuam funcionando)
 * e o Spring declara tudo de novo quando a conexão voltar.
 */
@Component
public class DeclaracaoFilas implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DeclaracaoFilas.class);

    private final AmqpAdmin admin;
    private final TopicExchange eventosExchange;
    private final DirectExchange deadLetterExchange;
    private final Queue filaCampanhaPublicada;
    private final Queue filaCampanhaPublicadaErros;
    private final Binding bindingCampanhaPublicada;
    private final Binding bindingCampanhaPublicadaErros;

    public DeclaracaoFilas(AmqpAdmin admin, TopicExchange eventosExchange, DirectExchange deadLetterExchange,
                           @Qualifier("filaCampanhaPublicada") Queue filaCampanhaPublicada,
                           @Qualifier("filaCampanhaPublicadaErros") Queue filaCampanhaPublicadaErros,
                           @Qualifier("bindingCampanhaPublicada") Binding bindingCampanhaPublicada,
                           @Qualifier("bindingCampanhaPublicadaErros") Binding bindingCampanhaPublicadaErros) {
        this.admin = admin;
        this.eventosExchange = eventosExchange;
        this.deadLetterExchange = deadLetterExchange;
        this.filaCampanhaPublicada = filaCampanhaPublicada;
        this.filaCampanhaPublicadaErros = filaCampanhaPublicadaErros;
        this.bindingCampanhaPublicada = bindingCampanhaPublicada;
        this.bindingCampanhaPublicadaErros = bindingCampanhaPublicadaErros;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            admin.declareExchange(eventosExchange);
            admin.declareExchange(deadLetterExchange);
            admin.declareQueue(filaCampanhaPublicadaErros);
            admin.declareQueue(filaCampanhaPublicada);
            admin.declareBinding(bindingCampanhaPublicadaErros);
            admin.declareBinding(bindingCampanhaPublicada);
            log.info("RabbitMQ pronto: fila {} ligada à exchange {}", filaCampanhaPublicada.getName(),
                    eventosExchange.getName());
        } catch (AmqpException e) {
            log.warn("RabbitMQ indisponível na inicialização ({}). As filas serão criadas quando a conexão voltar",
                    e.getMessage());
        }
    }
}
