-- Données de combat : chaque niveau de sort en détail, et ce que vaut chaque grade de monstre. Numéros
-- d'effets, d'états et de zones du client 1.29.1.

-- Les niveaux de sorts n'avaient que le niveau de personnage requis : la table est recréée et remplie pour
-- tous les sorts, ceux des monstres compris (qui n'ont pas de niveau requis : 0).
DROP TABLE spell_levels;

-- Taux de coups critiques et d'échecs critiques : 1 chance sur n, 0 jamais. Limites de lancer : 0 sans
-- limite. cooldown : tours à attendre entre deux lancers.
CREATE TABLE spell_levels (
    spell_id                   INTEGER NOT NULL REFERENCES spells (id),
    grade                      INTEGER NOT NULL CHECK (grade BETWEEN 1 AND 6),
    required_level             INTEGER NOT NULL CHECK (required_level >= 0),
    action_points              INTEGER NOT NULL CHECK (action_points >= 0),
    min_range                  INTEGER NOT NULL CHECK (min_range >= 0),
    max_range                  INTEGER NOT NULL CHECK (max_range >= 0),
    critical_hit_rate          INTEGER NOT NULL CHECK (critical_hit_rate >= 0),
    critical_failure_rate      INTEGER NOT NULL CHECK (critical_failure_rate >= 0),
    line_only                  BOOLEAN NOT NULL,
    line_of_sight              BOOLEAN NOT NULL,
    free_cell                  BOOLEAN NOT NULL,
    boostable_range            BOOLEAN NOT NULL,
    max_casts_per_turn         INTEGER NOT NULL CHECK (max_casts_per_turn >= 0),
    max_casts_per_target       INTEGER NOT NULL CHECK (max_casts_per_target >= 0),
    cooldown                   INTEGER NOT NULL CHECK (cooldown >= 0),
    critical_failure_ends_turn BOOLEAN NOT NULL,
    PRIMARY KEY (spell_id, grade)
);

-- Effets d'un niveau de sort, dans l'ordre du client : normaux, puis ceux du coup critique.
-- param_1 à param_3 : paramètres bruts du client (pour des dégâts : minimum et maximum, NULL si fixe).
-- duration : tours, 0 pour un effet immédiat ; chance : pourcentage de déclenchement, 0 toujours ;
-- dice : jet affiché par le client (1d5+1). Zone : forme du client (P point, C cercle, L ligne, X croix,
-- T ligne perpendiculaire, O anneau…) et taille en cases.
CREATE TABLE spell_effects (
    spell_id   INTEGER     NOT NULL,
    grade      INTEGER     NOT NULL,
    critical   BOOLEAN     NOT NULL,
    position   INTEGER     NOT NULL,
    effect_id  INTEGER     NOT NULL,
    param_1    INTEGER,
    param_2    INTEGER,
    param_3    INTEGER,
    duration   INTEGER     NOT NULL,
    chance     INTEGER     NOT NULL CHECK (chance BETWEEN 0 AND 100),
    dice       VARCHAR(20),
    zone_shape CHAR(1)     NOT NULL,
    zone_size  INTEGER     NOT NULL CHECK (zone_size >= 0),
    PRIMARY KEY (spell_id, grade, critical, position),
    FOREIGN KEY (spell_id, grade) REFERENCES spell_levels (spell_id, grade)
);

-- États dans lesquels le lanceur doit être (required) ou ne doit pas être pour lancer ce niveau de sort.
CREATE TABLE spell_level_states (
    spell_id INTEGER NOT NULL,
    grade    INTEGER NOT NULL,
    state_id INTEGER NOT NULL,
    required BOOLEAN NOT NULL,
    PRIMARY KEY (spell_id, grade, state_id, required),
    FOREIGN KEY (spell_id, grade) REFERENCES spell_levels (spell_id, grade)
);

-- Alignement du monstre (-1 neutre) et kamas qu'il laisse.
ALTER TABLE monsters ADD COLUMN alignment INTEGER NOT NULL DEFAULT -1;
ALTER TABLE monsters ADD COLUMN min_kamas INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monsters ADD COLUMN max_kamas INTEGER NOT NULL DEFAULT 0;

-- Chaque grade au combat. Résistances en pourcentage, esquives des retraits de PA et de PM.
ALTER TABLE monster_grades ADD COLUMN life INTEGER NOT NULL DEFAULT 1;
ALTER TABLE monster_grades ADD COLUMN action_points INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN movement_points INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN initiative INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN experience INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN strength INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN wisdom INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN intelligence INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN chance INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN agility INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN resist_neutral INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN resist_earth INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN resist_fire INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN resist_water INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN resist_air INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN dodge_action_points INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN dodge_movement_points INTEGER NOT NULL DEFAULT 0;

-- Sorts d'un grade de monstre, dans l'ordre, avec le niveau auquel il les lance.
CREATE TABLE monster_grade_spells (
    monster_id  INTEGER NOT NULL,
    grade       INTEGER NOT NULL,
    position    INTEGER NOT NULL,
    spell_id    INTEGER NOT NULL,
    spell_level INTEGER NOT NULL,
    PRIMARY KEY (monster_id, grade, position),
    UNIQUE (monster_id, grade, spell_id),
    FOREIGN KEY (monster_id, grade) REFERENCES monster_grades (monster_id, grade),
    FOREIGN KEY (spell_id, spell_level) REFERENCES spell_levels (spell_id, grade)
);
