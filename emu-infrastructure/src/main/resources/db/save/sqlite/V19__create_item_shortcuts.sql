-- Barre d'objets des personnages. Seul le type des identifiants diffère de la version PostgreSQL.
-- Un raccourci désigne un objet par son modèle et ses effets : l'objet peut changer de pile, ou ne plus exister.
CREATE TABLE item_shortcuts (
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    position     INTEGER NOT NULL CHECK (position BETWEEN 1 AND 28),
    template_id  INTEGER NOT NULL,
    PRIMARY KEY (character_id, position)
);

-- Effets de l'objet, dans l'ordre du client.
CREATE TABLE item_shortcut_effects (
    character_id  INTEGER NOT NULL,
    position      INTEGER NOT NULL,
    effect_number INTEGER NOT NULL,
    effect_id     INTEGER NOT NULL,
    min_value     INTEGER NOT NULL,
    max_value     INTEGER NOT NULL,
    PRIMARY KEY (character_id, position, effect_number),
    FOREIGN KEY (character_id, position) REFERENCES item_shortcuts (character_id, position) ON DELETE CASCADE,
    CHECK (min_value <= max_value)
);
