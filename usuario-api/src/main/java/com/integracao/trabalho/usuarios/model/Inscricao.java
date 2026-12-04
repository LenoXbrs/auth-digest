package com.integracao.trabalho.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

/**
 * Um doador seguindo uma instituição (usuário com perfil EMPRESA na Auth API).
 * Quando a instituição publica uma campanha, todos os seus seguidores são avisados.
 */
@Entity
@Table(name = "inscricoes",
        uniqueConstraints = @UniqueConstraint(name = "uk_inscricoes_doador_empresa",
                columnNames = {"doador_username", "empresa_username"}))
public class Inscricao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Username do doador (vem do JWT). */
    @Column(name = "doador_username", nullable = false, length = 100)
    private String doadorUsername;

    /** Username da instituição seguida (conferido na Auth API). */
    @Column(name = "empresa_username", nullable = false, length = 100)
    private String empresaUsername;

    @Column(name = "criada_em", nullable = false, updatable = false)
    private LocalDateTime criadaEm;

    protected Inscricao() {
    }

    public Inscricao(String doadorUsername, String empresaUsername) {
        this.doadorUsername = doadorUsername;
        this.empresaUsername = empresaUsername;
    }

    @PrePersist
    void aoCriar() {
        criadaEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getDoadorUsername() {
        return doadorUsername;
    }

    public String getEmpresaUsername() {
        return empresaUsername;
    }

    public LocalDateTime getCriadaEm() {
        return criadaEm;
    }
}
