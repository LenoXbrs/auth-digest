package com.integracao.trabalho.donations.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Campanha de arrecadação de itens criada por um usuário EMPRESA (igreja, ONG, escola...).
 * Os itens pedidos ficam em {@link ItemCampanha}.
 */
@Entity
@Table(name = "campanhas")
public class Campanha {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "titulo", nullable = false, length = 150)
    private String titulo;

    @Column(name = "descricao", nullable = false, columnDefinition = "TEXT")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(name = "categoria", nullable = false, length = 30)
    private CategoriaCampanha categoria;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusCampanha status = StatusCampanha.ATIVA;

    /** Username (claim "sub" do JWT) da EMPRESA responsável pela campanha. */
    @Column(name = "empresa_username", nullable = false, length = 100)
    private String empresaUsername;

    /** Endereço em texto livre, ex.: "Igreja São José, Rua das Flores 120, Centro". */
    @Column(name = "local_entrega", nullable = false, length = 255)
    private String localEntrega;

    /** Ex.: "Seg a sex, 8h às 17h". */
    @Column(name = "horario_entrega", nullable = false, length = 150)
    private String horarioEntrega;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    @OneToMany(mappedBy = "campanha", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ItemCampanha> itens = new ArrayList<>();

    protected Campanha() {
    }

    public Campanha(String titulo, String descricao, CategoriaCampanha categoria, String empresaUsername,
                    String localEntrega, String horarioEntrega) {
        this.titulo = titulo;
        this.descricao = descricao;
        this.categoria = categoria;
        this.empresaUsername = empresaUsername;
        this.localEntrega = localEntrega;
        this.horarioEntrega = horarioEntrega;
    }

    @PrePersist
    void aoCriar() {
        criadoEm = LocalDateTime.now();
        atualizadoEm = criadoEm;
    }

    @PreUpdate
    void aoAtualizar() {
        atualizadoEm = LocalDateTime.now();
    }

    public void atualizarDados(String titulo, String descricao, CategoriaCampanha categoria, StatusCampanha status,
                               String localEntrega, String horarioEntrega) {
        this.titulo = titulo;
        this.descricao = descricao;
        this.categoria = categoria;
        this.status = status;
        this.localEntrega = localEntrega;
        this.horarioEntrega = horarioEntrega;
    }

    public ItemCampanha adicionarItem(String nome, UnidadeMedida unidade, int quantidadeMeta, String observacao) {
        ItemCampanha item = new ItemCampanha(this, nome, unidade, quantidadeMeta, observacao);
        itens.add(item);
        return item;
    }

    public boolean aceitaDoacoes() {
        return status == StatusCampanha.ATIVA;
    }

    public boolean pertenceA(String username) {
        return empresaUsername.equals(username);
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public CategoriaCampanha getCategoria() {
        return categoria;
    }

    public StatusCampanha getStatus() {
        return status;
    }

    public String getEmpresaUsername() {
        return empresaUsername;
    }

    public String getLocalEntrega() {
        return localEntrega;
    }

    public String getHorarioEntrega() {
        return horarioEntrega;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    public List<ItemCampanha> getItens() {
        return itens;
    }
}
