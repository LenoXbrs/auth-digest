INSERT INTO perfis (nome) VALUES
    ('ADMIN'),
    ('EMPRESA'),
    ('DOADOR')
ON CONFLICT (nome) DO NOTHING;
