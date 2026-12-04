ALTER TABLE instituicoes
    ADD COLUMN IF NOT EXISTS latitude  DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS longitude DOUBLE PRECISION;

ALTER TABLE instituicoes
    DROP CONSTRAINT IF EXISTS ck_instituicoes_coordenadas,
    ADD CONSTRAINT ck_instituicoes_coordenadas CHECK (
        (latitude IS NULL AND longitude IS NULL)
        OR (latitude BETWEEN -90 AND 90 AND longitude BETWEEN -180 AND 180));

UPDATE instituicoes SET latitude = -3.7275, longitude = -38.5275
 WHERE username = 'igreja.sao.jose' AND latitude IS NULL;
UPDATE instituicoes SET latitude = -3.7320, longitude = -38.5560
 WHERE username = 'escola.esperanca' AND latitude IS NULL;
