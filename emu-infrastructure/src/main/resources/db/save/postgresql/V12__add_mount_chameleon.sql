-- Capacité « caméléone » d'une dragodinde : chevauchée, elle prend les couleurs de son cavalier.
-- Identique sur SQLite et PostgreSQL.
ALTER TABLE mounts ADD COLUMN chameleon BOOLEAN NOT NULL DEFAULT FALSE;
