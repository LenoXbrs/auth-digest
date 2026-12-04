INSERT INTO instituicoes (username, nome, telefone, cep, logradouro, numero, bairro, cidade, uf, horario_atendimento)
VALUES
    ('igreja.sao.jose', 'Igreja São José', '8532221100', '60010000', 'Rua das Flores', '120', 'Centro',
     'Fortaleza', 'CE', 'Seg a sex, 8h às 17h'),
    ('escola.esperanca', 'Escola Comunitária Esperança', '8532334455', '60320000', 'Av. Bezerra de Menezes', '900',
     'São Gerardo', 'Fortaleza', 'CE', 'Seg a sex, 7h às 11h')
ON CONFLICT (username) DO NOTHING;
