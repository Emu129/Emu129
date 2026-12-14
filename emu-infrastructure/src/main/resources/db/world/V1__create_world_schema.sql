-- Base monde : le contenu fixe du jeu. Même SQL pour SQLite et PostgreSQL.
-- Les identifiants de cartes, PNJ, monstres et dialogues sont ceux du client 1.29.1,
-- qui s'en sert pour afficher les dessins, les noms et les textes.

-- Découpage du monde, du plus large au plus précis.
CREATE TABLE super_areas (
    id   INTEGER      NOT NULL PRIMARY KEY,
    name VARCHAR(100) NOT NULL
);

CREATE TABLE areas (
    id            INTEGER      NOT NULL PRIMARY KEY,
    super_area_id INTEGER      NOT NULL REFERENCES super_areas (id),
    name          VARCHAR(100) NOT NULL
);

CREATE TABLE sub_areas (
    id      INTEGER      NOT NULL PRIMARY KEY,
    area_id INTEGER      NOT NULL REFERENCES areas (id),
    name    VARCHAR(100) NOT NULL
);

-- Cartes : le client possède le dessin (data/maps/<id>_<version>X.swf) et l'ouvre avec la clé.
-- cells : 10 caractères par cellule (sol, obstacles, déplacement).
CREATE TABLE maps (
    id          INTEGER     NOT NULL PRIMARY KEY,
    sub_area_id INTEGER     NOT NULL REFERENCES sub_areas (id),
    x           INTEGER     NOT NULL,
    y           INTEGER     NOT NULL,
    width       INTEGER     NOT NULL CHECK (width > 0),
    height      INTEGER     NOT NULL CHECK (height > 0),
    version     VARCHAR(20) NOT NULL,
    cipher_key  TEXT,
    cells       TEXT        NOT NULL
);

CREATE INDEX idx_maps_coordinates ON maps (x, y);

-- Cellules qui envoient sur une autre carte : bords, portes, escaliers.
CREATE TABLE map_exits (
    map_id         INTEGER NOT NULL REFERENCES maps (id),
    cell_id        INTEGER NOT NULL,
    target_map_id  INTEGER NOT NULL REFERENCES maps (id),
    target_cell_id INTEGER NOT NULL,
    PRIMARY KEY (map_id, cell_id)
);

-- Zaaps : la carte, et la cellule où arrive le voyageur.
CREATE TABLE waypoints (
    map_id          INTEGER NOT NULL PRIMARY KEY REFERENCES maps (id),
    arrival_cell_id INTEGER NOT NULL
);

-- Dialogues. Les textes viennent du client, qui les affiche lui-même : ils ne sont là que pour s'y retrouver.
CREATE TABLE dialog_questions (
    id   INTEGER NOT NULL PRIMARY KEY,
    text TEXT
);

CREATE TABLE dialog_answers (
    id   INTEGER NOT NULL PRIMARY KEY,
    text TEXT
);

-- Valeurs insérées dans le texte d'une question, dans l'ordre.
CREATE TABLE dialog_question_parameters (
    question_id INTEGER     NOT NULL REFERENCES dialog_questions (id),
    position    INTEGER     NOT NULL,
    parameter   VARCHAR(20) NOT NULL CHECK (parameter IN ('PLAYER_NAME', 'BANK_COST')),
    PRIMARY KEY (question_id, position)
);

-- Réponses proposées par une question, dans l'ordre.
CREATE TABLE dialog_question_answers (
    question_id INTEGER NOT NULL REFERENCES dialog_questions (id),
    position    INTEGER NOT NULL,
    answer_id   INTEGER NOT NULL REFERENCES dialog_answers (id),
    PRIMARY KEY (question_id, position)
);

-- Ce que fait une réponse, dans l'ordre : enchaîner sur une question, téléporter, ou fermer le dialogue.
CREATE TABLE dialog_answer_effects (
    answer_id        INTEGER     NOT NULL REFERENCES dialog_answers (id),
    position         INTEGER     NOT NULL,
    effect           VARCHAR(20) NOT NULL,
    next_question_id INTEGER REFERENCES dialog_questions (id),
    map_id           INTEGER REFERENCES maps (id),
    cell_id          INTEGER,
    PRIMARY KEY (answer_id, position),
    CHECK ((effect = 'ASK_QUESTION' AND next_question_id IS NOT NULL AND map_id IS NULL)
        OR (effect = 'TELEPORT' AND next_question_id IS NULL AND map_id IS NOT NULL AND cell_id IS NOT NULL)
        OR (effect = 'CLOSE' AND next_question_id IS NULL AND map_id IS NULL))
);

-- Personnages non joueurs. Couleurs en RGB, NULL pour celle du dessin. Objets portés : numéro de dessin.
CREATE TABLE npc_templates (
    id                   INTEGER      NOT NULL PRIMARY KEY,
    name                 VARCHAR(100) NOT NULL,
    gfx_id               INTEGER      NOT NULL,
    scale_x              INTEGER      NOT NULL,
    scale_y              INTEGER      NOT NULL,
    gender               INTEGER      NOT NULL CHECK (gender IN (0, 1)),
    color_1              INTEGER,
    color_2              INTEGER,
    color_3              INTEGER,
    weapon_gfx           INTEGER,
    hat_gfx              INTEGER,
    cape_gfx             INTEGER,
    pet_gfx              INTEGER,
    shield_gfx           INTEGER,
    extra_clip           INTEGER,
    custom_artwork       INTEGER,
    greeting_question_id INTEGER REFERENCES dialog_questions (id)
);

CREATE TABLE npc_placements (
    map_id      INTEGER NOT NULL REFERENCES maps (id),
    cell_id     INTEGER NOT NULL,
    template_id INTEGER NOT NULL REFERENCES npc_templates (id),
    orientation INTEGER NOT NULL CHECK (orientation BETWEEN 0 AND 7),
    PRIMARY KEY (map_id, cell_id)
);

-- Espèces de monstres. Couleurs en RGB, NULL pour celle du dessin.
CREATE TABLE monsters (
    id      INTEGER      NOT NULL PRIMARY KEY,
    name    VARCHAR(100) NOT NULL,
    gfx_id  INTEGER      NOT NULL,
    color_1 INTEGER,
    color_2 INTEGER,
    color_3 INTEGER
);

CREATE TABLE monster_grades (
    monster_id INTEGER NOT NULL REFERENCES monsters (id),
    grade      INTEGER NOT NULL CHECK (grade >= 1),
    level      INTEGER NOT NULL CHECK (level >= 0),
    PRIMARY KEY (monster_id, grade)
);

-- Combien de groupes apparaissent sur une carte, et de quelle taille au plus.
CREATE TABLE map_monster_spawns (
    map_id         INTEGER NOT NULL PRIMARY KEY REFERENCES maps (id),
    group_count    INTEGER NOT NULL CHECK (group_count >= 0),
    max_group_size INTEGER NOT NULL CHECK (max_group_size >= 0)
);

-- Monstres qui peuvent y apparaître. Un même grade cité plusieurs fois sort plus souvent.
CREATE TABLE map_monster_candidates (
    map_id     INTEGER NOT NULL REFERENCES map_monster_spawns (map_id),
    position   INTEGER NOT NULL,
    monster_id INTEGER NOT NULL,
    grade      INTEGER NOT NULL,
    PRIMARY KEY (map_id, position),
    FOREIGN KEY (monster_id, grade) REFERENCES monster_grades (monster_id, grade)
);

-- Groupes toujours présents au même endroit (gardiens de donjon, boss…).
CREATE TABLE fixed_monster_groups (
    id      INTEGER NOT NULL PRIMARY KEY,
    map_id  INTEGER NOT NULL REFERENCES maps (id),
    cell_id INTEGER NOT NULL,
    UNIQUE (map_id, cell_id)
);

CREATE TABLE fixed_monster_group_members (
    group_id   INTEGER NOT NULL REFERENCES fixed_monster_groups (id),
    position   INTEGER NOT NULL,
    monster_id INTEGER NOT NULL REFERENCES monsters (id),
    min_grade  INTEGER NOT NULL,
    max_grade  INTEGER NOT NULL,
    PRIMARY KEY (group_id, position),
    CHECK (min_grade >= 1 AND max_grade >= min_grade)
);

-- Expérience minimale de chaque niveau de personnage.
CREATE TABLE experience_levels (
    level                INTEGER NOT NULL PRIMARY KEY,
    character_experience BIGINT  NOT NULL
);
