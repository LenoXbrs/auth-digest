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

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Doação feita por um usuário DOADOR para uma campanha.
 * Nome e CPF do doador são dados pessoais: só o próprio doador e o ADMIN os veem por completo.
 */
@Entity
@Table(name = "doacoes")
public class Doacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campanha_id", nullable = false)
    private Campanha campanha;

    /** Username (claim "sub" do JWT) de quem doou. */
    @Column(name = "doador_username", nullable = false, length = 100)
    private String doadorUsername;

    @Column(name = "doador_nome", nullable = false, length = 150)
    private String doadorNome;

    @Column(name = "doador_cpf", nullable = false, length = 11)
    private String doadorCpf;

    @Column(name = "valor", nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(name = "forma_pagamento", nullable = false, length = 20)
    private FormaPagamento formaPagamento;

    @Column(name = "mensagem", length = 500)
    private String mensagem;

    @Column(name = "anonima", nullable = false)
    private boolean anonima;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusDoacao status = StatusDoacao.PENDENTE;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "confirmado_em")
    private LocalDateTime confirmadoEm;

    protected Doacao() {
    }

    public Doacao(Campanha campanha, String doadorUsername, String doadorNome, String doadorCpf, BigDecimal valor,
                  FormaPagamento formaPagamento, String mensagem, boolean anonima) {
        this.campanha = campanha;
        this.doadorUsername = doadorUsername;
        this.doadorNome = doadorNome;
        this.doadorCpf = doadorCpf;
        this.valor = valor;
        this.formaPagamento = formaPagamento;
        this.mensagem = mensagem;
        this.anonima = anonima;
    }

    @PrePersist
    void aoCriar() {
        criadoEm = LocalDateTime.now();
    }

    public void confirmar() {
        if (status != StatusDoacao.PENDENTE) {
            throw new IllegalStateException("Só doações PENDENTES podem ser confirmadas");
        }
        status = StatusDoacao.CONFIRMADA;
        confirmadoEm = LocalDateTime.now();
    }

    public void cancelar() {
        if (status != StatusDoacao.PENDENTE) {
            throw new IllegalStateException("Só doações PENDENTES podem ser canceladas");
        }
        status = StatusDoacao.CANCELADA;
    }

    public boolean pertenceA(String username) {
        return doadorUsername.equals(username);
    }

    public Long getId() {
        return id;
    }

    public Campanha getCampanha() {
        return campanha;
    }

    public String getDoadorUsername() {
        return doadorUsername;
    }

    public String getDoadorNome() {
        return doadorNome;
    }

    public String getDoadorCpf() {
        return doadorCpf;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public FormaPagamento getFormaPagamento() {
        return formaPagamento;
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

    public LocalDateTime getConfirmadoEm() {
        return confirmadoEm;
    }
}
