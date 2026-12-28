-- Transformation d'Halouine : un objet à l'emplacement 20 du client, que l'ancienne contrainte refusait.
-- SQLite ne change pas un CHECK : les deux tables sont recopiées. Les effets d'abord détachés de l'ancienne table, car
-- supprimer celle-ci effacerait en cascade les effets de tous les objets. Le compteur des identifiants est gardé.
-- Une ligne orpheline (base modifiée à la main, sans contrôle des clés) n'appartient à personne : elle n'est pas
-- recopiée, sans quoi le serveur ne démarrerait plus.
CREATE TABLE new_character_items (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    template_id  INTEGER NOT NULL,
    quantity     INTEGER NOT NULL CHECK (quantity > 0),
    position     INTEGER CHECK (position BETWEEN 0 AND 15 OR position IN (20, 22, 25)),
    CHECK (position IS NULL OR quantity = 1)
);
CREATE TABLE new_character_item_effects (
    item_id   INTEGER NOT NULL REFERENCES new_character_items (id) ON DELETE CASCADE,
    position  INTEGER NOT NULL,
    effect_id INTEGER NOT NULL,
    min_value INTEGER NOT NULL,
    max_value INTEGER NOT NULL,
    text_value TEXT NOT NULL DEFAULT '',
    PRIMARY KEY (item_id, position),
    CHECK (min_value <= max_value)
);

INSERT INTO new_character_items (id, character_id, template_id, quantity, position)
SELECT id, character_id, template_id, quantity, position FROM character_items
WHERE character_id IN (SELECT id FROM characters);
INSERT INTO new_character_item_effects (item_id, position, effect_id, min_value, max_value, text_value)
SELECT item_id, position, effect_id, min_value, max_value, text_value FROM character_item_effects
WHERE item_id IN (SELECT id FROM new_character_items);

DELETE FROM sqlite_sequence WHERE name = 'new_character_items';
INSERT INTO sqlite_sequence (name, seq)
SELECT 'new_character_items', seq FROM sqlite_sequence WHERE name = 'character_items';

DROP TABLE character_item_effects;
DROP TABLE character_items;
ALTER TABLE new_character_items RENAME TO character_items;
ALTER TABLE new_character_item_effects RENAME TO character_item_effects;

CREATE INDEX idx_character_items_character ON character_items (character_id);
CREATE UNIQUE INDEX uq_character_items_position ON character_items (character_id, position);
