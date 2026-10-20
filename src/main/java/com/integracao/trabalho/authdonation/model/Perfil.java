package com.integracao.trabalho.authdonation.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "perfis")
public class Perfil {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "nome", nullable = false, unique = true, length = 30)
    private TipoPerfil nome;

    protected Perfil() {
    }

    public Perfil(TipoPerfil nome) {
        this.nome = nome;
    }

    public Long getId() {
        return id;
    }

    public TipoPerfil getNome() {
        return nome;
    }
}
