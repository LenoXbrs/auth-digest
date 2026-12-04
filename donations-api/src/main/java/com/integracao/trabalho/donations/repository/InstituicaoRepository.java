package com.integracao.trabalho.donations.repository;

import com.integracao.trabalho.donations.model.Instituicao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InstituicaoRepository extends JpaRepository<Instituicao, Long> {

    String DISTANCIA_KM = """
            2 * 6371 * ASIN(LEAST(1, SQRT(
                POWER(SIN(RADIANS(latitude - :latitude) / 2), 2)
              + COS(RADIANS(:latitude)) * COS(RADIANS(latitude))
              * POWER(SIN(RADIANS(longitude - :longitude) / 2), 2))))
            """;

    Optional<Instituicao> findByUsername(String username);

    @Query(nativeQuery = true, value = "SELECT * FROM instituicoes"
            + " WHERE latitude IS NOT NULL AND longitude IS NOT NULL"
            + " AND " + DISTANCIA_KM + " <= :raioKm"
            + " ORDER BY " + DISTANCIA_KM
            + " LIMIT :limite")
    List<Instituicao> buscarProximas(@Param("latitude") double latitude, @Param("longitude") double longitude,
                                     @Param("raioKm") double raioKm, @Param("limite") int limite);
}
