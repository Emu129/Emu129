-- Capacités des dragodindes : leurs numéros dans le client (1 à 9) séparés par des virgules, vide sans capacité.
-- « Caméléone » (9) n'est plus à part. Identique sur SQLite et PostgreSQL.
ALTER TABLE mounts ADD COLUMN abilities VARCHAR(40) NOT NULL DEFAULT '';
UPDATE mounts SET abilities = '9' WHERE chameleon;
ALTER TABLE mounts DROP COLUMN chameleon;
-- Celles du père d'une portée à naître.
ALTER TABLE mounts ADD COLUMN father_abilities VARCHAR(40) NOT NULL DEFAULT '';
