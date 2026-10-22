CREATE INDEX idx_campanhas_status ON campanhas (status);
CREATE INDEX idx_campanhas_empresa_username ON campanhas (empresa_username);

CREATE INDEX idx_doacoes_campanha_id ON doacoes (campanha_id);
CREATE INDEX idx_doacoes_doador_username ON doacoes (doador_username);
