-- Progression des classes : leurs sorts et le coût des caractéristiques. Identifiants de sorts du client
-- 1.29.1, qui en tire le nom, le dessin et les effets : les noms ne sont là que pour s'y retrouver.

CREATE TABLE spells (
    id   INTEGER      NOT NULL PRIMARY KEY,
    name VARCHAR(100) NOT NULL
);

-- Niveau de personnage requis pour chaque niveau de sort (1 à 6) ; celui du niveau 1 est le niveau
-- auquel une classe apprend le sort.
CREATE TABLE spell_levels (
    spell_id       INTEGER NOT NULL REFERENCES spells (id),
    grade          INTEGER NOT NULL CHECK (grade BETWEEN 1 AND 6),
    required_level INTEGER NOT NULL CHECK (required_level >= 1),
    PRIMARY KEY (spell_id, grade)
);

-- Sorts de chaque classe (numéro de classe du client), dans l'ordre du client.
CREATE TABLE breed_spells (
    breed_id INTEGER NOT NULL CHECK (breed_id BETWEEN 1 AND 12),
    position INTEGER NOT NULL,
    spell_id INTEGER NOT NULL REFERENCES spells (id),
    PRIMARY KEY (breed_id, position),
    UNIQUE (breed_id, spell_id)
);

-- Paliers de coût d'une caractéristique : à partir de from_value points investis, cost points de
-- caractéristiques donnent gain points.
CREATE TABLE breed_characteristic_costs (
    breed_id       INTEGER     NOT NULL CHECK (breed_id BETWEEN 1 AND 12),
    characteristic VARCHAR(20) NOT NULL CHECK (characteristic IN ('STRENGTH', 'VITALITY', 'WISDOM', 'CHANCE',
                                                                  'AGILITY', 'INTELLIGENCE')),
    from_value     INTEGER     NOT NULL CHECK (from_value >= 0),
    cost           INTEGER     NOT NULL CHECK (cost >= 1),
    gain           INTEGER     NOT NULL CHECK (gain >= 1),
    PRIMARY KEY (breed_id, characteristic, from_value)
);
