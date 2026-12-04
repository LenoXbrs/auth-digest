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
 * Donations API ──"empresa.{id}.campanha" / "empresa.{id}.aviso"──► exchange doamais.eventos (topic)
 *                                              │ binding "empresa.#"
 *                                              ▼
 *                              fila usuario-api.notificacoes ──(erro)──► doamais.eventos.dlx
 *                                              │                               │
 *                           ConsumidorNotificacoes                 fila ...notificacoes.dlq
 * </pre>
 * Cada empresa publica no próprio "tópico" (routing key com o id dela), sem criar nada no broker.
 * Uma fila só recebe as mensagens de todas as empresas; quem decide quais doadores são avisados
 * é a tabela de inscrições, não o RabbitMQ.
 * <p>
 * A fila é durável: se a API Usuário estiver fora do ar, as mensagens esperam nela.
 * Mensagens que derem erro ao processar vão para a fila de erros (dead letter queue)
 * em vez de travar a fila principal ou sumir.
 */
@Configuration
public class RabbitConfig {

    /** Todos os eventos de todas as empresas: empresa.1.campanha, empresa.2.aviso... */
    public static final String CHAVE_EVENTOS_EMPRESAS = "empresa.#";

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
    public Queue filaNotificacoes(@Value("${mensageria.fila-notificacoes}") String nome,
                                  DirectExchange deadLetterExchange) {
        return QueueBuilder.durable(nome)
                .deadLetterExchange(deadLetterExchange.getName())
                .deadLetterRoutingKey(nome + ".dlq")
                .build();
    }

    @Bean
    public Queue filaNotificacoesErros(@Value("${mensageria.fila-notificacoes}") String nome) {
        return QueueBuilder.durable(nome + ".dlq").build();
    }

    @Bean
    public Binding bindingNotificacoes(@Qualifier("filaNotificacoes") Queue filaNotificacoes,
                                       TopicExchange eventosExchange) {
        return BindingBuilder.bind(filaNotificacoes).to(eventosExchange).with(CHAVE_EVENTOS_EMPRESAS);
    }

    @Bean
    public Binding bindingNotificacoesErros(@Qualifier("filaNotificacoesErros") Queue filaNotificacoesErros,
                                            DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(filaNotificacoesErros).to(deadLetterExchange)
                .with(filaNotificacoesErros.getName());
    }

    /**
     * JSON (Jackson 3). A mensagem chega com o nome da classe da Donations API no cabeçalho __TypeId__;
     * sempre convertendo para o tipo do parâmetro do @RabbitListener, este serviço não depende dele.
     */
    @Bean
    public MessageConverter conversorJson() {
        JacksonJsonMessageConverter conversor = new JacksonJsonMessageConverter();
        conversor.setAlwaysConvertToInferredType(true);
        return conversor;
    }
}
