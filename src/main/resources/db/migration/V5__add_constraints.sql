-- O PostgreSQL não tem ADD CONSTRAINT IF NOT EXISTS: DROP IF EXISTS + ADD deixa o script idempotente.
ALTER TABLE perfis
    DROP CONSTRAINT IF EXISTS uk_perfis_nome,
    ADD CONSTRAINT uk_perfis_nome UNIQUE (nome);

ALTER TABLE usuarios
    DROP CONSTRAINT IF EXISTS uk_usuarios_username,
    DROP CONSTRAINT IF EXISTS uk_usuarios_email,
    DROP CONSTRAINT IF EXISTS fk_usuarios_perfil,
    ADD CONSTRAINT uk_usuarios_username UNIQUE (username),
    ADD CONSTRAINT uk_usuarios_email UNIQUE (email),
    ADD CONSTRAINT fk_usuarios_perfil FOREIGN KEY (perfil_id) REFERENCES perfis (id);

ALTER TABLE digest_nonces
    DROP CONSTRAINT IF EXISTS uk_digest_nonces_nonce,
    DROP CONSTRAINT IF EXISTS ck_digest_nonces_ultimo_nc,
    ADD CONSTRAINT uk_digest_nonces_nonce UNIQUE (nonce),
    ADD CONSTRAINT ck_digest_nonces_ultimo_nc CHECK (ultimo_nc >= 0);

ALTER TABLE tokens_revogados
    DROP CONSTRAINT IF EXISTS uk_tokens_revogados_jti,
    ADD CONSTRAINT uk_tokens_revogados_jti UNIQUE (jti);
