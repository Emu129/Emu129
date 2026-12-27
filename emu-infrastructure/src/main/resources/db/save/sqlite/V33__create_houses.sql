-- Maisons des joueurs (EMU129-21, EMU129-173, EMU129-174). Seul le type des identifiants diffère de la version PostgreSQL.
-- house_id, map_id : dans la base monde. Une maison sans ligne ici est abandonnée.
-- sale_price : 0 si elle n'est pas à vendre. code : celui de la porte ou du coffre, vide sans code.
CREATE TABLE owned_houses (
    house_id   INTEGER PRIMARY KEY,
    account_id INTEGER NOT NULL UNIQUE REFERENCES accounts (id) ON DELETE CASCADE,
    sale_price BIGINT  NOT NULL DEFAULT 0 CHECK (sale_price >= 0),
    code       TEXT    NOT NULL DEFAULT ''
);

-- Les coffres déjà ouverts ou verrouillés ; ils disparaissent quand la maison change de propriétaire.
CREATE TABLE house_chests (
    id       INTEGER PRIMARY KEY AUTOINCREMENT,
    house_id INTEGER NOT NULL REFERENCES owned_houses (house_id) ON DELETE CASCADE,
    map_id   INTEGER NOT NULL,
    cell_id  INTEGER NOT NULL,
    kamas    BIGINT  NOT NULL DEFAULT 0 CHECK (kamas >= 0),
    code     TEXT    NOT NULL DEFAULT '',
    UNIQUE (map_id, cell_id)
);

CREATE INDEX idx_house_chests_house ON house_chests (house_id);

CREATE TABLE house_chest_items (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    chest_id    INTEGER NOT NULL REFERENCES house_chests (id) ON DELETE CASCADE,
    template_id INTEGER NOT NULL,
    quantity    INTEGER NOT NULL CHECK (quantity > 0)
);

CREATE INDEX idx_house_chest_items_chest ON house_chest_items (chest_id);

-- Effets d'un objet du coffre, dans l'ordre du client.
CREATE TABLE house_chest_item_effects (
    item_id    INTEGER NOT NULL REFERENCES house_chest_items (id) ON DELETE CASCADE,
    position   INTEGER NOT NULL,
    effect_id  INTEGER NOT NULL,
    min_value  INTEGER NOT NULL,
    max_value  INTEGER NOT NULL,
    text_value TEXT    NOT NULL DEFAULT '',
    PRIMARY KEY (item_id, position)
);

-- Maisons vendues pendant l'absence de leur propriétaire : il l'apprend à sa connexion.
CREATE TABLE house_sale_notices (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    account_id INTEGER NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    price      BIGINT  NOT NULL,
    buyer_name TEXT    NOT NULL
);
