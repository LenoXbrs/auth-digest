package com.integracao.trabalho.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Aviso que um doador recebeu porque segue a instituição. As linhas são criadas pelo
 * NotificacaoRepository.notificarSeguidores, direto no banco, uma por seguidor.
 */
@Entity
@Table(name = "notificacoes")
public class Notificacao {

    public static final String SEPARADOR_ITENS = "\n";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "evento_id", nullable = false, updatable = false)
    private UUID eventoId;

    @Column(name = "doador_username", nullable = false, updatable = false, length = 100)
    private String doadorUsername;

    @Column(name = "empresa_username", nullable = false, updatable = false, length = 100)
    private String empresaUsername;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, updatable = false, length = 20)
    private TipoNotificacao tipo;

    @Column(name = "titulo", nullable = false, updatable = false, length = 150)
    private String titulo;

    @Column(name = "mensagem", updatable = false)
    private String mensagem;

    @Column(name = "campanha_id", updatable = false)
    private Long campanhaId;

    @Column(name = "local_entrega", updatable = false)
    private String localEntrega;

    @Column(name = "horario_entrega", updatable = false, length = 150)
    private String horarioEntrega;

    /** Itens pedidos, um por linha ("50 PACOTE · Arroz 5 kg"). */
    @Column(name = "itens", updatable = false)
    private String itens;

    @Column(name = "lida", nullable = false)
    private boolean lida;

    @Column(name = "criada_em", nullable = false, updatable = false, insertable = false)
    private LocalDateTime criadaEm;

    protected Notificacao() {
    }

    public void marcarComoLida() {
        this.lida = true;
    }

    public List<String> listaDeItens() {
        if (itens == null || itens.isBlank()) {
            return List.of();
        }
        return Arrays.asList(itens.split(SEPARADOR_ITENS));
    }

    public Long getId() {
        return id;
    }

    public UUID getEventoId() {
        return eventoId;
    }

    public String getDoadorUsername() {
        return doadorUsername;
    }

    public String getEmpresaUsername() {
        return empresaUsername;
    }

    public TipoNotificacao getTipo() {
        return tipo;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getMensagem() {
        return mensagem;
    }

    public Long getCampanhaId() {
        return campanhaId;
    }

    public String getLocalEntrega() {
        return localEntrega;
    }

    public String getHorarioEntrega() {
        return horarioEntrega;
    }

    public boolean isLida() {
        return lida;
    }

    public LocalDateTime getCriadaEm() {
        return criadaEm;
    }
}
