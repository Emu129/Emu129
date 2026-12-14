-- Objets. Les identifiants des types et des modèles sont ceux du client 1.29.1, qui en tire le dessin,
-- le nom et la description : les noms ne sont là que pour s'y retrouver.

-- Types d'objets (épée, coiffe, ressource…) et leur famille, qui décide où l'objet se porte :
-- 1 amulette, 2 arme, 3 anneau, 4 ceinture, 5 bottes, 7 bouclier, 8 arme de capture, 10 coiffe, 11 cape,
-- 12 familier, 13 Dofus ; les autres ne se portent pas.
CREATE TABLE item_types (
    id            INTEGER      NOT NULL PRIMARY KEY,
    super_type_id INTEGER      NOT NULL CHECK (super_type_id >= 0),
    name          VARCHAR(100) NOT NULL
);

-- Modèles d'objets : niveau requis pour les porter, pods d'un exemplaire, prix de base en kamas.
CREATE TABLE item_templates (
    id      INTEGER      NOT NULL PRIMARY KEY,
    type_id INTEGER      NOT NULL REFERENCES item_types (id),
    name    VARCHAR(200) NOT NULL,
    level   INTEGER      NOT NULL CHECK (level >= 0),
    weight  INTEGER      NOT NULL CHECK (weight >= 0),
    price   INTEGER      NOT NULL CHECK (price >= 0)
);

CREATE INDEX idx_item_templates_name ON item_templates (name);

-- Effets d'un modèle, dans l'ordre du client : fourchette tirée à la création de chaque exemplaire
-- (caractéristiques), ou gardée telle quelle (dégâts d'une arme…). Numéros d'effet du client.
CREATE TABLE item_template_effects (
    template_id INTEGER NOT NULL REFERENCES item_templates (id),
    position    INTEGER NOT NULL,
    effect_id   INTEGER NOT NULL,
    min_value   INTEGER NOT NULL,
    max_value   INTEGER NOT NULL,
    PRIMARY KEY (template_id, position),
    CHECK (min_value <= max_value)
);

-- Ce qu'une réponse de dialogue donne au joueur, avant ses autres effets : des objets ou des kamas.
CREATE TABLE dialog_answer_rewards (
    answer_id        INTEGER NOT NULL REFERENCES dialog_answers (id),
    position         INTEGER NOT NULL,
    item_template_id INTEGER REFERENCES item_templates (id),
    quantity         INTEGER,
    kamas            BIGINT,
    PRIMARY KEY (answer_id, position),
    CHECK ((item_template_id IS NOT NULL AND quantity > 0 AND kamas IS NULL)
        OR (item_template_id IS NULL AND quantity IS NULL AND kamas > 0))
);
