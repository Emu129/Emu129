-- Objets portés par les dragodindes équipées. Seules les clés auto-incrémentées diffèrent de la version PostgreSQL.
-- Comme pour les sacs, le modèle des objets vit dans la base monde.
CREATE TABLE mount_items (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    mount_id    INTEGER NOT NULL REFERENCES mounts (id) ON DELETE CASCADE,
    template_id INTEGER NOT NULL,
    quantity    INTEGER NOT NULL CHECK (quantity > 0)
);

CREATE INDEX idx_mount_items_mount ON mount_items (mount_id);

-- Effets d'un objet, dans l'ordre du client, comme pour les objets des personnages.
CREATE TABLE mount_item_effects (
    item_id    INTEGER NOT NULL REFERENCES mount_items (id) ON DELETE CASCADE,
    position   INTEGER NOT NULL,
    effect_id  INTEGER NOT NULL,
    min_value  INTEGER NOT NULL,
    max_value  INTEGER NOT NULL,
    text_value TEXT    NOT NULL DEFAULT '',
    PRIMARY KEY (item_id, position),
    CHECK (min_value <= max_value)
);
