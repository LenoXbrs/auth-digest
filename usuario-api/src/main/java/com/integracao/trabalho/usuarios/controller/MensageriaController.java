package com.integracao.trabalho.usuarios.controller;

import com.integracao.trabalho.usuarios.exception.IntegracaoExternaException;
import com.integracao.trabalho.usuarios.security.PerfisPermitidos;
import com.integracao.trabalho.usuarios.security.TipoPerfil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.QueueInformation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/** Mostra a fila de eventos no RabbitMQ: útil para ver as mensagens chegando na demonstração. */
@Tag(name = "Mensageria")
@RestController
public class MensageriaController {

    private final AmqpAdmin admin;
    private final String fila;

    public MensageriaController(AmqpAdmin admin, @Value("${mensageria.fila-campanha-publicada}") String fila) {
        this.admin = admin;
        this.fila = fila;
    }

    @Operation(summary = "Situação das filas de eventos no RabbitMQ (ADMIN)")
    @PerfisPermitidos(TipoPerfil.ADMIN)
    @GetMapping("/mensageria/filas")
    public Map<String, Object> filas() {
        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("principal", descrever(fila));
        resposta.put("erros", descrever(fila + ".dlq"));
        return resposta;
    }

    private Map<String, Object> descrever(String nome) {
        QueueInformation info;
        try {
            info = admin.getQueueInfo(nome);
        } catch (AmqpException e) {
            throw new IntegracaoExternaException("RabbitMQ", "Não foi possível consultar o RabbitMQ", e);
        }
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("fila", nome);
        dados.put("existe", info != null);
        dados.put("mensagensAguardando", info == null ? 0 : info.getMessageCount());
        dados.put("consumidores", info == null ? 0 : info.getConsumerCount());
        return dados;
    }
}
