ALTER TABLE perfis
    ADD CONSTRAINT uk_perfis_nome UNIQUE (nome);

ALTER TABLE usuarios
    ADD CONSTRAINT uk_usuarios_username UNIQUE (username),
    ADD CONSTRAINT uk_usuarios_email UNIQUE (email),
    ADD CONSTRAINT fk_usuarios_perfil FOREIGN KEY (perfil_id) REFERENCES perfis (id);

ALTER TABLE digest_nonces
    ADD CONSTRAINT uk_digest_nonces_nonce UNIQUE (nonce),
    ADD CONSTRAINT ck_digest_nonces_ultimo_nc CHECK (ultimo_nc >= 0);
