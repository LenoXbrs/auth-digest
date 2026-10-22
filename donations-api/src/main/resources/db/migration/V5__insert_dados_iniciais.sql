-- Dados de demonstração. Os usernames precisam existir na Auth API
-- (ong.esperanca e instituto.verde = EMPRESA; maria.souza e joao.lima = DOADOR).
-- Os endereços abaixo foram preenchidos como a ViaCEP os devolve.

INSERT INTO campanhas (titulo, descricao, categoria, meta_valor, data_inicio, data_fim, status,
                       empresa_username, cep, logradouro, bairro, cidade, uf, codigo_ibge) VALUES
    ('Cestas básicas para o Natal',
     'Arrecadação para montar 500 cestas básicas para famílias do Pirambu.',
     'ALIMENTACAO', 25000.00, '2026-10-01', '2026-12-20', 'ATIVA',
     'ong.esperanca', '60010000', 'Avenida Monsenhor Tabosa', 'Praia de Iracema', 'Fortaleza', 'CE', '2304400'),
    ('Material escolar 2027',
     'Kits de material escolar para 300 crianças de escolas públicas.',
     'EDUCACAO', 15000.00, '2026-10-15', '2027-02-10', 'ATIVA',
     'ong.esperanca', '60125100', 'Rua Padre Valdevino', 'Aldeota', 'Fortaleza', 'CE', '2304400'),
    ('Reflorestamento da Serra de Maranguape',
     'Compra e plantio de 2.000 mudas nativas da caatinga e mata atlântica.',
     'MEIO_AMBIENTE', 40000.00, '2026-09-01', '2027-03-31', 'ATIVA',
     'instituto.verde', '61940000', NULL, NULL, 'Maranguape', 'CE', '2307700'),
    ('Castração solidária',
     'Mutirão de castração de cães e gatos em situação de rua.',
     'ANIMAIS', 8000.00, '2026-06-01', '2026-09-30', 'ENCERRADA',
     'instituto.verde', '60810000', 'Avenida Washington Soares', 'Edson Queiroz', 'Fortaleza', 'CE', '2304400');

INSERT INTO doacoes (campanha_id, doador_username, doador_nome, doador_cpf, valor, forma_pagamento,
                     mensagem, anonima, status, criado_em, confirmado_em) VALUES
    (1, 'maria.souza', 'Maria Souza',   '52998224725', 150.00, 'PIX',
     'Feliz Natal a todas as famílias!', FALSE, 'CONFIRMADA', '2026-10-05 10:15:00', '2026-10-05 10:16:00'),
    (1, 'joao.lima',   'João Lima',     '11144477735', 300.00, 'CARTAO_CREDITO',
     NULL, TRUE, 'CONFIRMADA', '2026-10-08 19:40:00', '2026-10-08 19:41:00'),
    (2, 'maria.souza', 'Maria Souza',   '52998224725',  80.00, 'BOLETO',
     'Para os pequenos estudarem com tudo novo.', FALSE, 'PENDENTE', '2026-10-18 08:00:00', NULL),
    (3, 'joao.lima',   'João Lima',     '11144477735', 500.00, 'PIX',
     'Pela serra!', FALSE, 'CONFIRMADA', '2026-10-12 14:30:00', '2026-10-12 14:31:00'),
    (4, 'maria.souza', 'Maria Souza',   '52998224725',  50.00, 'PIX',
     NULL, FALSE, 'CANCELADA', '2026-07-02 09:00:00', NULL);
