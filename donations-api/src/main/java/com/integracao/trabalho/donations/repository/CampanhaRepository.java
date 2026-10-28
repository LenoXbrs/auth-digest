package com.integracao.trabalho.donations.repository;

import com.integracao.trabalho.donations.model.Campanha;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CampanhaRepository extends JpaRepository<Campanha, Long> {

    List<Campanha> findAllByOrderByIdAsc();
}
