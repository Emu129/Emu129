-- Prismes (EMU129-23). Seul le type des identifiants et des dates diffère de la version PostgreSQL.
-- Un prisme par zone ; ceux des villages y restent toujours, neutres (0) tant qu'aucune cité ne les a pris.
CREATE TABLE prisms (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    sub_area_id INTEGER NOT NULL UNIQUE,
    alignment   INTEGER NOT NULL CHECK (alignment IN (0, 1, 2)),
    map_id      INTEGER NOT NULL,
    cell_id     INTEGER NOT NULL,
    honour      INTEGER NOT NULL DEFAULT 0 CHECK (honour >= 0),
    placed_at   INTEGER  NOT NULL
);
