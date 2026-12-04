-- Caixa de notificações do doador (mais recentes primeiro) e o contador de não lidas
CREATE INDEX IF NOT EXISTS idx_notificacoes_doador_criada_em ON notificacoes (doador_username, criada_em DESC);

CREATE INDEX IF NOT EXISTS idx_notificacoes_doador_nao_lidas ON notificacoes (doador_username) WHERE lida = FALSE;
