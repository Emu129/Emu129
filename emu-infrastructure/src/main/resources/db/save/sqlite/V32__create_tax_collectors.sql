-- Percepteurs de guilde (EMU129-17). Seul le type des identifiants diffère de la version PostgreSQL.
-- first_name, last_name : numéros du fichier lang « names » du client.
-- owner_id, owner_name : qui l'a posé ; il garde ce nom même si ce personnage est supprimé.
-- hired_at : en millisecondes depuis 1970. experience, kamas : récoltés, pas encore relevés.
CREATE TABLE tax_collectors (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    guild_id   INTEGER NOT NULL REFERENCES guilds (id) ON DELETE CASCADE,
    first_name INTEGER NOT NULL,
    last_name  INTEGER NOT NULL,
    owner_id   INTEGER NOT NULL,
    owner_name TEXT    NOT NULL,
    map_id     INTEGER NOT NULL UNIQUE,
    cell_id    INTEGER NOT NULL,
    hired_at   BIGINT  NOT NULL,
    experience BIGINT  NOT NULL DEFAULT 0 CHECK (experience >= 0),
    kamas      BIGINT  NOT NULL DEFAULT 0 CHECK (kamas >= 0)
);

CREATE INDEX idx_tax_collectors_guild ON tax_collectors (guild_id);

-- Objets récoltés.
CREATE TABLE tax_collector_items (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    tax_collector_id INTEGER NOT NULL REFERENCES tax_collectors (id) ON DELETE CASCADE,
    template_id      INTEGER NOT NULL,
    quantity         INTEGER NOT NULL CHECK (quantity > 0)
);

CREATE INDEX idx_tax_collector_items_collector ON tax_collector_items (tax_collector_id);

-- Effets d'un objet récolté, dans l'ordre du client.
CREATE TABLE tax_collector_item_effects (
    item_id    INTEGER NOT NULL REFERENCES tax_collector_items (id) ON DELETE CASCADE,
    position   INTEGER NOT NULL,
    effect_id  INTEGER NOT NULL,
    min_value  INTEGER NOT NULL,
    max_value  INTEGER NOT NULL,
    text_value TEXT    NOT NULL DEFAULT '',
    PRIMARY KEY (item_id, position)
);

-- Cartes où un percepteur vient de partir : aucun autre ne s'y pose avant ends_at (millisecondes depuis 1970).
CREATE TABLE tax_collector_rests (
    map_id  INTEGER PRIMARY KEY,
    ends_at BIGINT NOT NULL
);
