package com.integracao.trabalho.donations.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Promessa de doação de um item de uma campanha, feita por um DOADOR.
 * Nome e telefone do doador são dados pessoais: o local só os vê se a doação não for anônima.
 */
@Entity
@Table(name = "doacoes")
public class Doacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private ItemCampanha item;

    /** Username (claim "sub" do JWT) de quem doou. */
    @Column(name = "doador_username", nullable = false, length = 100)
    private String doadorUsername;

    @Column(name = "doador_nome", nullable = false, length = 150)
    private String doadorNome;

    /** Só dígitos, com DDD: 85988887777. */
    @Column(name = "doador_telefone", nullable = false, length = 11)
    private String doadorTelefone;

    @Column(name = "quantidade", nullable = false)
    private int quantidade;

    @Column(name = "mensagem", length = 500)
    private String mensagem;

    @Column(name = "anonima", nullable = false)
    private boolean anonima;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusDoacao status = StatusDoacao.PROMETIDA;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "entregue_em")
    private LocalDateTime entregueEm;

    protected Doacao() {
    }

    public Doacao(ItemCampanha item, String doadorUsername, String doadorNome, String doadorTelefone,
                  int quantidade, String mensagem, boolean anonima) {
        this.item = item;
        this.doadorUsername = doadorUsername;
        this.doadorNome = doadorNome;
        this.doadorTelefone = doadorTelefone;
        this.quantidade = quantidade;
        this.mensagem = mensagem;
        this.anonima = anonima;
    }

    @PrePersist
    void aoCriar() {
        criadoEm = LocalDateTime.now();
    }

    /** O local confirma que recebeu os itens. */
    public void marcarEntregue() {
        if (status != StatusDoacao.PROMETIDA) {
            throw new IllegalStateException("Só doações PROMETIDAS podem ser marcadas como entregues");
        }
        status = StatusDoacao.ENTREGUE;
        entregueEm = LocalDateTime.now();
    }

    public void cancelar() {
        if (status != StatusDoacao.PROMETIDA) {
            throw new IllegalStateException("Só doações PROMETIDAS podem ser canceladas");
        }
        status = StatusDoacao.CANCELADA;
    }

    public boolean pertenceA(String username) {
        return doadorUsername.equals(username);
    }

    public Campanha getCampanha() {
        return item.getCampanha();
    }

    public Long getId() {
        return id;
    }

    public ItemCampanha getItem() {
        return item;
    }

    public String getDoadorUsername() {
        return doadorUsername;
    }

    public String getDoadorNome() {
        return doadorNome;
    }

    public String getDoadorTelefone() {
        return doadorTelefone;
    }

    public int getQuantidade() {
        return quantidade;
    }

    public String getMensagem() {
        return mensagem;
    }

    public boolean isAnonima() {
        return anonima;
    }

    public StatusDoacao getStatus() {
        return status;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getEntregueEm() {
        return entregueEm;
    }
}
