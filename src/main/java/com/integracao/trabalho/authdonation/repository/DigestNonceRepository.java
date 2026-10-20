package com.integracao.trabalho.authdonation.repository;

import com.integracao.trabalho.authdonation.model.DigestNonce;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface DigestNonceRepository extends JpaRepository<DigestNonce, Long> {

    /** Bloqueia a linha para que duas requisições não aceitem o mesmo nc ao mesmo tempo. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DigestNonce> findByNonce(String nonce);

    @Modifying
    @Query("delete from DigestNonce n where n.expiraEm <= :agora")
    int deleteExpirados(@Param("agora") LocalDateTime agora);
}
