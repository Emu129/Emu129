-- Personnages non joueurs : leur apparence, puis leur place sur les cartes.
CREATE TABLE npc_templates (
    id              INTEGER     NOT NULL PRIMARY KEY,
    gfx_id          INTEGER     NOT NULL,
    scale_x         INTEGER     NOT NULL,
    scale_y         INTEGER     NOT NULL,
    gender          INTEGER     NOT NULL,
    primary_color   INTEGER     NOT NULL,
    secondary_color INTEGER     NOT NULL,
    tertiary_color  INTEGER     NOT NULL,
    accessories     VARCHAR(60) NOT NULL,
    extra_clip      INTEGER     NOT NULL,
    custom_artwork  INTEGER     NOT NULL
);

CREATE TABLE npc_spawns (
    map_id      INTEGER NOT NULL,
    cell_id     INTEGER NOT NULL,
    template_id INTEGER NOT NULL,
    orientation INTEGER NOT NULL,
    PRIMARY KEY (map_id, cell_id)
);

-- Espèces de monstres et niveau de chacun de leurs grades.
CREATE TABLE monsters (
    id     INTEGER      NOT NULL PRIMARY KEY,
    name   VARCHAR(100) NOT NULL,
    gfx_id INTEGER      NOT NULL,
    colors VARCHAR(40)  NOT NULL
);

CREATE TABLE monster_grades (
    monster_id INTEGER NOT NULL,
    grade      INTEGER NOT NULL,
    level      INTEGER NOT NULL,
    PRIMARY KEY (monster_id, grade)
);

-- Ce que chaque carte fait apparaître : nombre et taille des groupes, puis les grades possibles.
CREATE TABLE map_monster_rules (
    map_id         INTEGER NOT NULL PRIMARY KEY,
    group_count    INTEGER NOT NULL,
    max_group_size INTEGER NOT NULL
);

CREATE TABLE map_monster_pool (
    map_id     INTEGER NOT NULL,
    position   INTEGER NOT NULL,
    monster_id INTEGER NOT NULL,
    level      INTEGER NOT NULL,
    PRIMARY KEY (map_id, position)
);

-- Groupes toujours présents au même endroit, membre par membre.
CREATE TABLE fixed_monster_group_members (
    map_id     INTEGER NOT NULL,
    cell_id    INTEGER NOT NULL,
    position   INTEGER NOT NULL,
    monster_id INTEGER NOT NULL,
    min_level  INTEGER NOT NULL,
    max_level  INTEGER NOT NULL,
    PRIMARY KEY (map_id, cell_id, position)
);
