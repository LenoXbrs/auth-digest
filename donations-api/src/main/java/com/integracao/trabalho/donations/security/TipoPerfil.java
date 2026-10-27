package com.integracao.trabalho.donations.security;

/** Mesmos perfis da Auth API; chegam no claim "perfil" do JWT. */
public enum TipoPerfil {
    ADMIN,
    EMPRESA,
    DOADOR
}
