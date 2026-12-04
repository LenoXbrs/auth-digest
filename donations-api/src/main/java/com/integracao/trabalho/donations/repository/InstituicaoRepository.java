package com.integracao.trabalho.donations.repository;

import com.integracao.trabalho.donations.model.Instituicao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InstituicaoRepository extends JpaRepository<Instituicao, Long> {

    Optional<Instituicao> findByUsername(String username);
}
