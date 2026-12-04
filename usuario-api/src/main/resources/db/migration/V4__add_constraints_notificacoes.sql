-- O PostgreSQL não tem ADD CONSTRAINT IF NOT EXISTS: DROP IF EXISTS + ADD deixa o script idempotente.
-- uk_notificacoes_evento_doador é a idempotência do consumidor: a mesma mensagem entregue duas vezes
-- não avisa o mesmo doador de novo.
ALTER TABLE notificacoes
    DROP CONSTRAINT IF EXISTS uk_notificacoes_evento_doador,
    DROP CONSTRAINT IF EXISTS ck_notificacoes_tipo,
    ADD CONSTRAINT uk_notificacoes_evento_doador UNIQUE (evento_id, doador_username),
    ADD CONSTRAINT ck_notificacoes_tipo CHECK (tipo IN ('CAMPANHA', 'AVISO'));
