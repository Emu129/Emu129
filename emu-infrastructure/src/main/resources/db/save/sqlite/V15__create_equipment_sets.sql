-- Ensembles de l'« Équipement rapide ». Seul le type des identifiants diffère de la version PostgreSQL.
-- number : emplacement de l'ensemble dans la fenêtre du client ; icon : clips/emblems/customset/<icon>.swf.
CREATE TABLE equipment_sets (
    character_id INTEGER     NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    number       INTEGER     NOT NULL CHECK (number BETWEEN 0 AND 23),
    icon         INTEGER     NOT NULL CHECK (icon > 0),
    name         VARCHAR(20) NOT NULL,
    PRIMARY KEY (character_id, number)
);

-- Objets d'un ensemble, tels qu'ils étaient portés (position : numéro du client, comme dans character_items).
-- item_id n'est pas une clé étrangère : l'objet peut avoir rejoint une pile, ou ne plus exister.
CREATE TABLE equipment_set_pieces (
    character_id INTEGER  NOT NULL,
    set_number   INTEGER  NOT NULL,
    position     INTEGER  NOT NULL CHECK (position BETWEEN 0 AND 15),
    item_id      INTEGER  NOT NULL,
    template_id  INTEGER  NOT NULL,
    PRIMARY KEY (character_id, set_number, position),
    FOREIGN KEY (character_id, set_number) REFERENCES equipment_sets (character_id, number) ON DELETE CASCADE
);

-- Effets de chaque objet, dans l'ordre du client.
CREATE TABLE equipment_set_effects (
    character_id  INTEGER  NOT NULL,
    set_number    INTEGER  NOT NULL,
    position      INTEGER  NOT NULL,
    effect_number INTEGER  NOT NULL,
    effect_id     INTEGER  NOT NULL,
    min_value     INTEGER  NOT NULL,
    max_value     INTEGER  NOT NULL,
    PRIMARY KEY (character_id, set_number, position, effect_number),
    FOREIGN KEY (character_id, set_number, position)
        REFERENCES equipment_set_pieces (character_id, set_number, position) ON DELETE CASCADE,
    CHECK (min_value <= max_value)
);
