package com.integracao.trabalho.usuarios.service;

import com.integracao.trabalho.usuarios.dto.NotificacaoResponse;
import com.integracao.trabalho.usuarios.exception.ApiException;
import com.integracao.trabalho.usuarios.mensageria.EventoEmpresa;
import com.integracao.trabalho.usuarios.model.Notificacao;
import com.integracao.trabalho.usuarios.model.TipoNotificacao;
import com.integracao.trabalho.usuarios.repository.NotificacaoRepository;
import com.integracao.trabalho.usuarios.security.UsuarioAutenticado;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/** O "sininho": transforma eventos das instituições em notificações para quem as segue. */
@Service
public class NotificacaoService {

    private static final Logger log = LoggerFactory.getLogger(NotificacaoService.class);
    private static final int TAMANHO_TITULO = 150;

    private final NotificacaoRepository notificacaoRepository;

    public NotificacaoService(NotificacaoRepository notificacaoRepository) {
        this.notificacaoRepository = notificacaoRepository;
    }

    /**
     * Chamado pelo consumidor da fila. Um evento sem os dados mínimos nunca vai dar certo:
     * vai direto para a fila de erros, sem as 3 tentativas.
     *
     * @return quantos seguidores foram avisados
     */
    @Transactional
    public int notificarSeguidores(EventoEmpresa evento) {
        if (evento.eventoId() == null || vazio(evento.empresaUsername()) || vazio(evento.titulo())) {
            throw new AmqpRejectAndDontRequeueException("Evento sem eventoId, empresaUsername ou titulo: " + evento);
        }

        int avisados = notificacaoRepository.notificarSeguidores(
                evento.eventoId(),
                evento.empresaUsername(),
                tipoDe(evento).name(),
                limitar(evento.titulo(), TAMANHO_TITULO),
                evento.texto(),
                evento.campanhaId(),
                evento.localEntrega(),
                evento.horarioEntrega(),
                itens(evento));

        log.info("Evento {} de {}: {} seguidor(es) notificado(s)", evento.eventoId(), evento.empresaUsername(),
                avisados);
        return avisados;
    }

    @Transactional(readOnly = true)
    public List<NotificacaoResponse> minhas(UsuarioAutenticado doador, boolean apenasNaoLidas) {
        List<Notificacao> notificacoes = apenasNaoLidas
                ? notificacaoRepository.findTop100ByDoadorUsernameAndLidaFalseOrderByCriadaEmDesc(doador.username())
                : notificacaoRepository.findTop100ByDoadorUsernameOrderByCriadaEmDesc(doador.username());
        return notificacoes.stream().map(NotificacaoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public long contarNaoLidas(UsuarioAutenticado doador) {
        return notificacaoRepository.countByDoadorUsernameAndLidaFalse(doador.username());
    }

    @Transactional
    public NotificacaoResponse marcarComoLida(Long id, UsuarioAutenticado doador) {
        Notificacao notificacao = notificacaoRepository.findByIdAndDoadorUsername(id, doador.username())
                .orElseThrow(() -> ApiException.naoEncontrado("Notificação " + id + " não encontrada"));
        notificacao.marcarComoLida();
        return NotificacaoResponse.de(notificacao);
    }

    @Transactional
    public int marcarTodasComoLidas(UsuarioAutenticado doador) {
        return notificacaoRepository.marcarTodasComoLidas(doador.username());
    }

    static TipoNotificacao tipoDe(EventoEmpresa evento) {
        return EventoEmpresa.AVISO_PUBLICADO.equals(evento.tipo()) ? TipoNotificacao.AVISO : TipoNotificacao.CAMPANHA;
    }

    /** "50 PACOTE · Arroz 5 kg (Dentro da validade)", um por linha. */
    static String itens(EventoEmpresa evento) {
        if (evento.itens() == null || evento.itens().isEmpty()) {
            return null;
        }
        return evento.itens().stream()
                .map(i -> i.quantidadeMeta() + " " + i.unidade() + " · " + i.nome()
                        + (vazio(i.observacao()) ? "" : " (" + i.observacao() + ")"))
                .map(linha -> linha.replace(Notificacao.SEPARADOR_ITENS, " "))
                .collect(Collectors.joining(Notificacao.SEPARADOR_ITENS));
    }

    private static String limitar(String texto, int tamanho) {
        return texto.length() <= tamanho ? texto : texto.substring(0, tamanho);
    }

    private static boolean vazio(String texto) {
        return texto == null || texto.isBlank();
    }
}
