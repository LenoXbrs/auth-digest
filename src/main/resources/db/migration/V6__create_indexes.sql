CREATE INDEX IF NOT EXISTS idx_usuarios_perfil_id ON usuarios (perfil_id);

CREATE INDEX IF NOT EXISTS idx_digest_nonces_expira_em ON digest_nonces (expira_em);

CREATE INDEX IF NOT EXISTS idx_tokens_revogados_expira_em ON tokens_revogados (expira_em);
