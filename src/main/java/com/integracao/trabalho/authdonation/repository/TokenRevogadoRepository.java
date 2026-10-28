package com.integracao.trabalho.authdonation.repository;

import com.integracao.trabalho.authdonation.model.TokenRevogado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface TokenRevogadoRepository extends JpaRepository<TokenRevogado, Long> {

    boolean existsByJti(String jti);

    @Modifying
    @Query("delete from TokenRevogado t where t.expiraEm <= :agora")
    int deleteExpirados(@Param("agora") LocalDateTime agora);
}
