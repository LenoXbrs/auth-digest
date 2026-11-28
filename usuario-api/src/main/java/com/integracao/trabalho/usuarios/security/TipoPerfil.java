package com.integracao.trabalho.usuarios.security;

/** Mesmos perfis da Auth API; chegam no claim "perfil" do JWT. */
public enum TipoPerfil {
    ADMIN,
    EMPRESA,
    DOADOR
}
