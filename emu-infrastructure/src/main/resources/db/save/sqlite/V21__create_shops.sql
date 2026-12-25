-- Mode marchand : magasin des personnages et étals de ceux qui sont déconnectés. Seules les clés
-- auto-incrémentées diffèrent de la version PostgreSQL.

-- Kamas des ventes faites en son absence, que le personnage touche en revenant.
ALTER TABLE characters ADD COLUMN shop_kamas BIGINT NOT NULL DEFAULT 0 CHECK (shop_kamas >= 0);

CREATE TABLE shop_items (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    template_id  INTEGER NOT NULL,
    quantity     INTEGER NOT NULL CHECK (quantity > 0),
    unit_price   BIGINT  NOT NULL CHECK (unit_price > 0)
);

CREATE INDEX idx_shop_items_character ON shop_items (character_id);

-- Effets d'un objet du magasin, dans l'ordre du client.
CREATE TABLE shop_item_effects (
    item_id   INTEGER NOT NULL REFERENCES shop_items (id) ON DELETE CASCADE,
    position  INTEGER NOT NULL,
    effect_id INTEGER NOT NULL,
    min_value INTEGER NOT NULL,
    max_value INTEGER NOT NULL,
    PRIMARY KEY (item_id, position),
    CHECK (min_value <= max_value)
);

-- Un personnage déconnecté qui tient son magasin sur une carte.
CREATE TABLE merchant_stands (
    character_id INTEGER PRIMARY KEY REFERENCES characters (id) ON DELETE CASCADE,
    map_id       INTEGER NOT NULL,
    cell_id      INTEGER NOT NULL,
    orientation  INTEGER NOT NULL,
    opened_at    BIGINT  NOT NULL
);

CREATE INDEX idx_merchant_stands_map ON merchant_stands (map_id);
