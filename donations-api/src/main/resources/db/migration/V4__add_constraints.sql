ALTER TABLE campanhas
    ADD CONSTRAINT ck_campanhas_status CHECK (status IN ('ATIVA', 'PAUSADA', 'ENCERRADA')),
    ADD CONSTRAINT ck_campanhas_categoria CHECK (categoria IN
        ('ALIMENTOS', 'ROUPAS', 'HIGIENE', 'MATERIAL_ESCOLAR', 'BRINQUEDOS', 'OUTROS'));

ALTER TABLE itens_campanha
    ADD CONSTRAINT fk_itens_campanha_campanha FOREIGN KEY (campanha_id) REFERENCES campanhas (id),
    ADD CONSTRAINT ck_itens_campanha_meta CHECK (quantidade_meta > 0),
    ADD CONSTRAINT ck_itens_campanha_unidade CHECK (unidade IN ('UNIDADE', 'PACOTE', 'CAIXA', 'KG', 'LITRO'));

ALTER TABLE doacoes
    ADD CONSTRAINT fk_doacoes_item FOREIGN KEY (item_id) REFERENCES itens_campanha (id),
    ADD CONSTRAINT ck_doacoes_quantidade CHECK (quantidade > 0),
    ADD CONSTRAINT ck_doacoes_status CHECK (status IN ('PROMETIDA', 'ENTREGUE', 'CANCELADA'));
