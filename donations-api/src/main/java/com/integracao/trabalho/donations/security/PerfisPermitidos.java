package com.integracao.trabalho.donations.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Restringe um endpoint a certos perfis. Usuário autenticado com outro perfil recebe 403.
 * Sem esta anotação, qualquer usuário autenticado pode acessar.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface PerfisPermitidos {

    TipoPerfil[] value();
}
