-- Coffre en banque de chaque compte, partagé par ses personnages. Seules les clés auto-incrémentées
-- diffèrent de la version PostgreSQL. Comme pour les sacs, le modèle des objets vit dans la base monde.
ALTER TABLE accounts ADD COLUMN bank_kamas BIGINT NOT NULL DEFAULT 0 CHECK (bank_kamas >= 0);

CREATE TABLE bank_items (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    account_id  INTEGER NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    template_id INTEGER NOT NULL,
    quantity    INTEGER NOT NULL CHECK (quantity > 0)
);

CREATE INDEX idx_bank_items_account ON bank_items (account_id);

-- Effets d'un objet du coffre, dans l'ordre du client, comme pour les objets des personnages.
CREATE TABLE bank_item_effects (
    item_id   INTEGER NOT NULL REFERENCES bank_items (id) ON DELETE CASCADE,
    position  INTEGER NOT NULL,
    effect_id INTEGER NOT NULL,
    min_value INTEGER NOT NULL,
    max_value INTEGER NOT NULL,
    PRIMARY KEY (item_id, position),
    CHECK (min_value <= max_value)
);
