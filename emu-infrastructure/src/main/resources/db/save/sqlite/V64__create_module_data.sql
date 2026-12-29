-- Ce que les modules de gameplay (Temporis…) retiennent d'un personnage : une valeur par ligne, que seul le module comprend
-- (EMU129-299).
CREATE TABLE module_data (
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    module VARCHAR(40) NOT NULL,
    name VARCHAR(60) NOT NULL,
    value VARCHAR(200) NOT NULL,
    PRIMARY KEY (character_id, module, name)
);
