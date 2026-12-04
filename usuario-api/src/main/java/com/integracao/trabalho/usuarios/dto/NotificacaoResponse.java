package com.integracao.trabalho.usuarios.dto;

import com.integracao.trabalho.usuarios.model.Notificacao;
import com.integracao.trabalho.usuarios.model.TipoNotificacao;

import java.time.LocalDateTime;
import java.util.List;

public record NotificacaoResponse(
        Long id,
        TipoNotificacao tipo,
        String empresaUsername,
        String titulo,
        String mensagem,
        Long campanhaId,
        List<String> itens,
        String localEntrega,
        String horarioEntrega,
        boolean lida,
        LocalDateTime criadaEm) {

    public static NotificacaoResponse de(Notificacao n) {
        return new NotificacaoResponse(n.getId(), n.getTipo(), n.getEmpresaUsername(), n.getTitulo(),
                n.getMensagem(), n.getCampanhaId(), n.listaDeItens(), n.getLocalEntrega(), n.getHorarioEntrega(),
                n.isLida(), n.getCriadaEm());
    }
}
