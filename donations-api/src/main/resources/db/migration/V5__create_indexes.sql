CREATE INDEX IF NOT EXISTS idx_campanhas_status ON campanhas (status);
CREATE INDEX IF NOT EXISTS idx_campanhas_empresa_username ON campanhas (empresa_username);

CREATE INDEX IF NOT EXISTS idx_itens_campanha_campanha_id ON itens_campanha (campanha_id);

CREATE INDEX IF NOT EXISTS idx_doacoes_item_id ON doacoes (item_id);
CREATE INDEX IF NOT EXISTS idx_doacoes_doador_username ON doacoes (doador_username);
