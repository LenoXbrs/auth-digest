package com.integracao.trabalho.authdonation.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "digest_nonces")
public class DigestNonce {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nonce", nullable = false, unique = true, length = 128)
    private String nonce;

    @Column(name = "expira_em", nullable = false)
    private LocalDateTime expiraEm;

    /** Maior nonce-count (nc) já aceito para este nonce; impede replay. */
    @Column(name = "ultimo_nc", nullable = false)
    private long ultimoNc;

    protected DigestNonce() {
    }

    public DigestNonce(String nonce, LocalDateTime expiraEm) {
        this.nonce = nonce;
        this.expiraEm = expiraEm;
        this.ultimoNc = 0;
    }

    public boolean expirado(LocalDateTime agora) {
        return !agora.isBefore(expiraEm);
    }

    public void registrarNc(long nc) {
        if (nc <= ultimoNc) {
            throw new IllegalArgumentException("nc deve ser maior que o último aceito");
        }
        this.ultimoNc = nc;
    }

    public Long getId() {
        return id;
    }

    public String getNonce() {
        return nonce;
    }

    public LocalDateTime getExpiraEm() {
        return expiraEm;
    }

    public long getUltimoNc() {
        return ultimoNc;
    }
}
