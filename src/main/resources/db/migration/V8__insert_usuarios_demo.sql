-- Usuários de demonstração. Senha de todos: Doacao@2026 (só para a apresentação).
-- O HA1 é calculado igual ao DigestService.calcularHa1: SHA-256("username:realm:senha") em hexadecimal.
-- O realm precisa ser o mesmo de auth.digest.realm (padrão doacoes@auth-api).
-- Os usernames batem com os donos das campanhas e doações de exemplo da Donations API.
INSERT INTO usuarios (username, email, ha1, realm, perfil_id, ativo)
SELECT u.username,
       u.email,
       encode(sha256(convert_to(u.username || ':doacoes@auth-api:Doacao@2026', 'UTF8')), 'hex'),
       'doacoes@auth-api',
       p.id,
       TRUE
FROM (VALUES
        ('admin',            'admin@doamais.exemplo',            'ADMIN'),
        ('igreja.sao.jose',  'contato@igrejasaojose.exemplo',    'EMPRESA'),
        ('escola.esperanca', 'secretaria@escolaesperanca.exemplo','EMPRESA'),
        ('maria.souza',      'maria.souza@email.exemplo',        'DOADOR'),
        ('joao.lima',        'joao.lima@email.exemplo',          'DOADOR')
     ) AS u (username, email, perfil)
JOIN perfis p ON p.nome = u.perfil
ON CONFLICT DO NOTHING;
