-- Dados de demonstração. Os usernames precisam existir na Auth API
-- (igreja.sao.jose e escola.esperanca = EMPRESA; maria.souza e joao.lima = DOADOR).
-- Só insere se o banco ainda estiver vazio: os itens e doações usam os ids 1..4 das campanhas.

DO $$
BEGIN
IF NOT EXISTS (SELECT 1 FROM campanhas) THEN

INSERT INTO campanhas (titulo, descricao, categoria, status, empresa_username, local_entrega, horario_entrega) VALUES
    ('Cestas básicas de Natal',
     'Alimentos não perecíveis para montar cestas para famílias da comunidade.',
     'ALIMENTOS', 'ATIVA', 'igreja.sao.jose',
     'Igreja São José, Rua das Flores 120, Centro, Fortaleza-CE', 'Seg a sex, 8h às 17h'),
    ('Agasalho solidário',
     'Cobertores e roupas de frio em bom estado para pessoas em situação de rua.',
     'ROUPAS', 'ATIVA', 'igreja.sao.jose',
     'Igreja São José, Rua das Flores 120, Centro, Fortaleza-CE', 'Sábados, 9h às 12h'),
    ('Volta às aulas',
     'Material escolar para os alunos da escola comunitária.',
     'MATERIAL_ESCOLAR', 'ATIVA', 'escola.esperanca',
     'Escola Comunitária Esperança, Av. Bezerra de Menezes 900, São Gerardo, Fortaleza-CE', 'Seg a sex, 7h às 11h'),
    ('Kits de higiene',
     'Kits de higiene pessoal para o abrigo municipal.',
     'HIGIENE', 'ENCERRADA', 'escola.esperanca',
     'Escola Comunitária Esperança, Av. Bezerra de Menezes 900, São Gerardo, Fortaleza-CE', 'Seg a sex, 7h às 11h');

INSERT INTO itens_campanha (campanha_id, nome, unidade, quantidade_meta, observacao) VALUES
    (1, 'Arroz 5 kg',         'PACOTE',  50, 'Dentro da validade'),
    (1, 'Feijão 1 kg',        'PACOTE',  80, NULL),
    (1, 'Óleo de soja 900 ml','UNIDADE', 40, NULL),
    (2, 'Cobertor',           'UNIDADE', 30, 'Novo ou em bom estado'),
    (2, 'Casaco adulto',      'UNIDADE', 50, 'Lavado e sem rasgos'),
    (3, 'Caderno 10 matérias','UNIDADE', 100, NULL),
    (3, 'Kit de lápis e borracha', 'UNIDADE', 100, NULL),
    (4, 'Sabonete',           'UNIDADE', 200, NULL),
    (4, 'Creme dental',       'UNIDADE', 200, NULL);

INSERT INTO doacoes (item_id, doador_username, doador_nome, doador_telefone, quantidade, mensagem, anonima,
                     status, criado_em, entregue_em) VALUES
    (1, 'maria.souza', 'Maria Souza', '85988887777', 5,  'Feliz Natal!', FALSE, 'ENTREGUE',
     '2026-10-05 10:15:00', '2026-10-06 09:30:00'),
    (2, 'joao.lima',   'João Lima',   '85999991234', 10, NULL,           TRUE,  'PROMETIDA',
     '2026-10-08 19:40:00', NULL),
    (4, 'maria.souza', 'Maria Souza', '85988887777', 2,  'São novos, ainda na embalagem.', FALSE, 'PROMETIDA',
     '2026-10-18 08:00:00', NULL),
    (6, 'joao.lima',   'João Lima',   '85999991234', 20, 'Bons estudos!', FALSE, 'ENTREGUE',
     '2026-10-12 14:30:00', '2026-10-13 08:10:00'),
    (8, 'maria.souza', 'Maria Souza', '85988887777', 12, NULL,           FALSE, 'CANCELADA',
     '2026-07-02 09:00:00', NULL);

END IF;
END $$;
