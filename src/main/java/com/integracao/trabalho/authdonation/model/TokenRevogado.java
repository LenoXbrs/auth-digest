package com.integracao.trabalho.authdonation.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/** JWT encerrado por logout, identificado pelo claim "jti". */
@Entity
@Table(name = "tokens_revogados")
public class TokenRevogado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "jti", nullable = false, unique = true, length = 64)
    private String jti;

    /** Depois desta data o token já expiraria sozinho e o registro pode ser apagado. */
    @Column(name = "expira_em", nullable = false)
    private LocalDateTime expiraEm;

    @Column(name = "revogado_em", nullable = false)
    private LocalDateTime revogadoEm;

    protected TokenRevogado() {
    }

    public TokenRevogado(String jti, LocalDateTime expiraEm) {
        this.jti = jti;
        this.expiraEm = expiraEm;
        this.revogadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getJti() {
        return jti;
    }

    public LocalDateTime getExpiraEm() {
        return expiraEm;
    }

    public LocalDateTime getRevogadoEm() {
        return revogadoEm;
    }
}
