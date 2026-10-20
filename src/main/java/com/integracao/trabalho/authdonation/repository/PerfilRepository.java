package com.integracao.trabalho.authdonation.repository;

import com.integracao.trabalho.authdonation.model.Perfil;
import com.integracao.trabalho.authdonation.model.TipoPerfil;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PerfilRepository extends JpaRepository<Perfil, Long> {

    Optional<Perfil> findByNome(TipoPerfil nome);
}
