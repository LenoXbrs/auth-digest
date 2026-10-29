-- O PostgreSQL não tem ADD CONSTRAINT IF NOT EXISTS: DROP IF EXISTS + ADD deixa o script idempotente.
ALTER TABLE campanhas
    DROP CONSTRAINT IF EXISTS ck_campanhas_status,
    DROP CONSTRAINT IF EXISTS ck_campanhas_categoria,
    ADD CONSTRAINT ck_campanhas_status CHECK (status IN ('ATIVA', 'PAUSADA', 'ENCERRADA')),
    ADD CONSTRAINT ck_campanhas_categoria CHECK (categoria IN
        ('ALIMENTOS', 'ROUPAS', 'HIGIENE', 'MATERIAL_ESCOLAR', 'BRINQUEDOS', 'OUTROS'));

ALTER TABLE itens_campanha
    DROP CONSTRAINT IF EXISTS fk_itens_campanha_campanha,
    DROP CONSTRAINT IF EXISTS ck_itens_campanha_meta,
    DROP CONSTRAINT IF EXISTS ck_itens_campanha_unidade,
    ADD CONSTRAINT fk_itens_campanha_campanha FOREIGN KEY (campanha_id) REFERENCES campanhas (id),
    ADD CONSTRAINT ck_itens_campanha_meta CHECK (quantidade_meta > 0),
    ADD CONSTRAINT ck_itens_campanha_unidade CHECK (unidade IN ('UNIDADE', 'PACOTE', 'CAIXA', 'KG', 'LITRO'));

ALTER TABLE doacoes
    DROP CONSTRAINT IF EXISTS fk_doacoes_item,
    DROP CONSTRAINT IF EXISTS ck_doacoes_quantidade,
    DROP CONSTRAINT IF EXISTS ck_doacoes_status,
    ADD CONSTRAINT fk_doacoes_item FOREIGN KEY (item_id) REFERENCES itens_campanha (id),
    ADD CONSTRAINT ck_doacoes_quantidade CHECK (quantidade > 0),
    ADD CONSTRAINT ck_doacoes_status CHECK (status IN ('PROMETIDA', 'ENTREGUE', 'CANCELADA'));
