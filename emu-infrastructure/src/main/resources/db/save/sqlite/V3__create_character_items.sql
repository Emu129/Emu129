-- Objets des personnages. Seules les clés auto-incrémentées diffèrent de la version PostgreSQL.
-- Le modèle vit dans la base monde : pas de clé étrangère possible, le serveur ignore au chargement un objet
-- dont le modèle n'existe plus.
-- position : emplacement où l'objet est porté (numéro du client : 0 amulette, 1 arme…), NULL dans le sac.
CREATE TABLE character_items (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    template_id  INTEGER NOT NULL,
    quantity     INTEGER NOT NULL CHECK (quantity > 0),
    position     INTEGER CHECK (position BETWEEN 0 AND 15),
    CHECK (position IS NULL OR quantity = 1)
);

CREATE INDEX idx_character_items_character ON character_items (character_id);
CREATE UNIQUE INDEX uq_character_items_position ON character_items (character_id, position);

-- Effets d'un objet, dans l'ordre du client : une caractéristique tirée (min = max) ou une fourchette.
CREATE TABLE character_item_effects (
    item_id   INTEGER NOT NULL REFERENCES character_items (id) ON DELETE CASCADE,
    position  INTEGER NOT NULL,
    effect_id INTEGER NOT NULL,
    min_value INTEGER NOT NULL,
    max_value INTEGER NOT NULL,
    PRIMARY KEY (item_id, position),
    CHECK (min_value <= max_value)
);
