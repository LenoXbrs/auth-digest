ALTER TABLE campanhas
    ADD CONSTRAINT ck_campanhas_meta_valor CHECK (meta_valor > 0),
    ADD CONSTRAINT ck_campanhas_periodo CHECK (data_fim >= data_inicio),
    ADD CONSTRAINT ck_campanhas_status CHECK (status IN ('ATIVA', 'PAUSADA', 'ENCERRADA')),
    ADD CONSTRAINT ck_campanhas_categoria CHECK (categoria IN
        ('ALIMENTACAO', 'EDUCACAO', 'SAUDE', 'MEIO_AMBIENTE', 'ANIMAIS', 'EMERGENCIA'));

ALTER TABLE doacoes
    ADD CONSTRAINT fk_doacoes_campanha FOREIGN KEY (campanha_id) REFERENCES campanhas (id),
    ADD CONSTRAINT ck_doacoes_valor CHECK (valor > 0),
    ADD CONSTRAINT ck_doacoes_status CHECK (status IN ('PENDENTE', 'CONFIRMADA', 'CANCELADA')),
    ADD CONSTRAINT ck_doacoes_forma_pagamento CHECK (forma_pagamento IN ('PIX', 'CARTAO_CREDITO', 'BOLETO'));
