package com.integracao.trabalho.donations.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Campanha de arrecadação criada por um usuário EMPRESA.
 * O endereço (logradouro, bairro, cidade, uf, código IBGE) vem da ViaCEP a partir do CEP.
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

    @Column(name = "meta_valor", nullable = false, precision = 12, scale = 2)
    private BigDecimal metaValor;

    @Column(name = "data_inicio", nullable = false)
    private LocalDate dataInicio;

    @Column(name = "data_fim", nullable = false)
    private LocalDate dataFim;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusCampanha status = StatusCampanha.ATIVA;

    /** Username (claim "sub" do JWT) da EMPRESA dona da campanha. */
    @Column(name = "empresa_username", nullable = false, length = 100)
    private String empresaUsername;

    @Column(name = "cep", nullable = false, length = 8)
    private String cep;

    @Column(name = "logradouro", length = 150)
    private String logradouro;

    @Column(name = "bairro", length = 100)
    private String bairro;

    @Column(name = "cidade", nullable = false, length = 100)
    private String cidade;

    @Column(name = "uf", nullable = false, length = 2)
    private String uf;

    @Column(name = "codigo_ibge", length = 10)
    private String codigoIbge;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    protected Campanha() {
    }

    public Campanha(String titulo, String descricao, CategoriaCampanha categoria, BigDecimal metaValor,
                    LocalDate dataInicio, LocalDate dataFim, String empresaUsername) {
        this.titulo = titulo;
        this.descricao = descricao;
        this.categoria = categoria;
        this.metaValor = metaValor;
        this.dataInicio = dataInicio;
        this.dataFim = dataFim;
        this.empresaUsername = empresaUsername;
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

    public void atualizarDados(String titulo, String descricao, CategoriaCampanha categoria, BigDecimal metaValor,
                               LocalDate dataInicio, LocalDate dataFim, StatusCampanha status) {
        this.titulo = titulo;
        this.descricao = descricao;
        this.categoria = categoria;
        this.metaValor = metaValor;
        this.dataInicio = dataInicio;
        this.dataFim = dataFim;
        this.status = status;
    }

    public void definirEndereco(String cep, String logradouro, String bairro, String cidade, String uf,
                                String codigoIbge) {
        this.cep = cep;
        this.logradouro = logradouro;
        this.bairro = bairro;
        this.cidade = cidade;
        this.uf = uf;
        this.codigoIbge = codigoIbge;
    }

    /** Aceita doações apenas se estiver ATIVA e dentro do período. */
    public boolean aceitaDoacoes(LocalDate hoje) {
        return status == StatusCampanha.ATIVA && !hoje.isBefore(dataInicio) && !hoje.isAfter(dataFim);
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

    public BigDecimal getMetaValor() {
        return metaValor;
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public LocalDate getDataFim() {
        return dataFim;
    }

    public StatusCampanha getStatus() {
        return status;
    }

    public String getEmpresaUsername() {
        return empresaUsername;
    }

    public String getCep() {
        return cep;
    }

    public String getLogradouro() {
        return logradouro;
    }

    public String getBairro() {
        return bairro;
    }

    public String getCidade() {
        return cidade;
    }

    public String getUf() {
        return uf;
    }

    public String getCodigoIbge() {
        return codigoIbge;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
