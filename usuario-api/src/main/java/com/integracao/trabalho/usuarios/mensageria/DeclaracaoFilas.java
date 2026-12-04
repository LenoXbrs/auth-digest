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
    private final Queue filaNotificacoes;
    private final Queue filaNotificacoesErros;
    private final Binding bindingNotificacoes;
    private final Binding bindingNotificacoesErros;

    public DeclaracaoFilas(AmqpAdmin admin, TopicExchange eventosExchange, DirectExchange deadLetterExchange,
                           @Qualifier("filaNotificacoes") Queue filaNotificacoes,
                           @Qualifier("filaNotificacoesErros") Queue filaNotificacoesErros,
                           @Qualifier("bindingNotificacoes") Binding bindingNotificacoes,
                           @Qualifier("bindingNotificacoesErros") Binding bindingNotificacoesErros) {
        this.admin = admin;
        this.eventosExchange = eventosExchange;
        this.deadLetterExchange = deadLetterExchange;
        this.filaNotificacoes = filaNotificacoes;
        this.filaNotificacoesErros = filaNotificacoesErros;
        this.bindingNotificacoes = bindingNotificacoes;
        this.bindingNotificacoesErros = bindingNotificacoesErros;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            admin.declareExchange(eventosExchange);
            admin.declareExchange(deadLetterExchange);
            admin.declareQueue(filaNotificacoesErros);
            admin.declareQueue(filaNotificacoes);
            admin.declareBinding(bindingNotificacoesErros);
            admin.declareBinding(bindingNotificacoes);
            log.info("RabbitMQ pronto: fila {} ligada à exchange {}", filaNotificacoes.getName(),
                    eventosExchange.getName());
        } catch (AmqpException e) {
            log.warn("RabbitMQ indisponível na inicialização ({}). As filas serão criadas quando a conexão voltar",
                    e.getMessage());
        }
    }
}
