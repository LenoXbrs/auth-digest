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

/** Item que a campanha está pedindo, ex.: "Arroz 5 kg", meta de 50 pacotes. */
@Entity
@Table(name = "itens_campanha")
public class ItemCampanha {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campanha_id", nullable = false)
    private Campanha campanha;

    @Column(name = "nome", nullable = false, length = 100)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(name = "unidade", nullable = false, length = 20)
    private UnidadeMedida unidade;

    @Column(name = "quantidade_meta", nullable = false)
    private int quantidadeMeta;

    /** Ex.: "Dentro da validade", "Lavado e sem rasgos". */
    @Column(name = "observacao", length = 255)
    private String observacao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    protected ItemCampanha() {
    }

    ItemCampanha(Campanha campanha, String nome, UnidadeMedida unidade, int quantidadeMeta, String observacao) {
        this.campanha = campanha;
        this.nome = nome;
        this.unidade = unidade;
        this.quantidadeMeta = quantidadeMeta;
        this.observacao = observacao;
    }

    @PrePersist
    void aoCriar() {
        criadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Campanha getCampanha() {
        return campanha;
    }

    public String getNome() {
        return nome;
    }

    public UnidadeMedida getUnidade() {
        return unidade;
    }

    public int getQuantidadeMeta() {
        return quantidadeMeta;
    }

    public String getObservacao() {
        return observacao;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }
}
