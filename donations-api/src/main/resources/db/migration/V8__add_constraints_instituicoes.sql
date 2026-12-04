ALTER TABLE instituicoes
    DROP CONSTRAINT IF EXISTS uk_instituicoes_username,
    DROP CONSTRAINT IF EXISTS ck_instituicoes_cep,
    DROP CONSTRAINT IF EXISTS ck_instituicoes_uf,
    DROP CONSTRAINT IF EXISTS ck_instituicoes_cnpj,
    DROP CONSTRAINT IF EXISTS ck_instituicoes_telefone,
    ADD CONSTRAINT uk_instituicoes_username UNIQUE (username),
    ADD CONSTRAINT ck_instituicoes_cep CHECK (cep ~ '^[0-9]{8}$'),
    ADD CONSTRAINT ck_instituicoes_uf CHECK (uf ~ '^[A-Z]{2}$'),
    ADD CONSTRAINT ck_instituicoes_cnpj CHECK (cnpj IS NULL OR cnpj ~ '^[0-9]{14}$'),
    ADD CONSTRAINT ck_instituicoes_telefone CHECK (telefone IS NULL OR telefone ~ '^[0-9]{10,11}$');
