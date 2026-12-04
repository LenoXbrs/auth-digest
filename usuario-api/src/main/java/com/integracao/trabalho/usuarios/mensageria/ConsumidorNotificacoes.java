package com.integracao.trabalho.usuarios.mensageria;

import com.integracao.trabalho.usuarios.service.NotificacaoService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Lê a fila usuario-api.notificacoes (campanhas e avisos de todas as empresas).
 * Se der erro, o Spring tenta mais 2 vezes e depois manda a mensagem para a fila de erros (.dlq).
 */
@Component
public class ConsumidorNotificacoes {

    private final NotificacaoService notificacaoService;

    public ConsumidorNotificacoes(NotificacaoService notificacaoService) {
        this.notificacaoService = notificacaoService;
    }

    @RabbitListener(queues = "${mensageria.fila-notificacoes}")
    public void receber(EventoEmpresa evento) {
        notificacaoService.notificarSeguidores(evento);
    }
}
