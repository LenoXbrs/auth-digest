package com.integracao.trabalho.donations.repository;

import com.integracao.trabalho.donations.model.ItemCampanha;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ItemCampanhaRepository extends JpaRepository<ItemCampanha, Long> {

    @EntityGraph(attributePaths = "campanha")
    @Query("select i from ItemCampanha i where i.id = :id")
    Optional<ItemCampanha> buscarComCampanha(@Param("id") Long id);
}
