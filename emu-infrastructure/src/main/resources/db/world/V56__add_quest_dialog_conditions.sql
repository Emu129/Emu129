-- Quêtes (EMU129-63) : accueils réservés à une étape, une classe, un niveau, un objet porté ou une carte ; objectifs
-- réservés à une classe ; cartes à découvrir ; monstre lancé par un PNJ ; quêtes proposées l'une après l'autre.

-- VISITED : en abordant ce PNJ, le joueur vient de remplir un objectif de la quête. Les colonnes vides ne posent
-- aucune condition.
CREATE TABLE npc_quest_greetings_new (
    npc_template_id  INTEGER     NOT NULL REFERENCES npc_templates (id),
    position         INTEGER     NOT NULL CHECK (position >= 0),
    quest_id         INTEGER     NOT NULL REFERENCES quests (id),
    situation        VARCHAR(20) NOT NULL
        CHECK (situation IN ('AVAILABLE', 'ITEMS_BROUGHT', 'VISITED', 'ONGOING', 'FINISHED')),
    question_id      INTEGER     NOT NULL REFERENCES dialog_questions (id),
    step_id          INTEGER REFERENCES quest_steps (id),
    breed_id         INTEGER CHECK (breed_id BETWEEN 1 AND 12),
    min_level        INTEGER CHECK (min_level > 0),
    item_template_id INTEGER REFERENCES item_templates (id),
    map_id           INTEGER REFERENCES maps (id),
    PRIMARY KEY (npc_template_id, position)
);
INSERT INTO npc_quest_greetings_new (npc_template_id, position, quest_id, situation, question_id)
SELECT npc_template_id, position, quest_id, situation, question_id FROM npc_quest_greetings;
DROP TABLE npc_quest_greetings;
ALTER TABLE npc_quest_greetings_new RENAME TO npc_quest_greetings;

-- START_NEXT_QUEST : la première des quêtes de la réponse que le joueur n'a jamais commencée.
CREATE TABLE dialog_answer_quests_new (
    answer_id    INTEGER     NOT NULL REFERENCES dialog_answers (id),
    position     INTEGER     NOT NULL CHECK (position >= 0),
    action       VARCHAR(20) NOT NULL,
    quest_id     INTEGER REFERENCES quests (id),
    objective_id INTEGER REFERENCES quest_objectives (id),
    PRIMARY KEY (answer_id, position),
    CHECK ((action IN ('START_QUEST', 'START_NEXT_QUEST') AND quest_id IS NOT NULL AND objective_id IS NULL)
        OR (action = 'COMPLETE_OBJECTIVE' AND quest_id IS NULL AND objective_id IS NOT NULL))
);
INSERT INTO dialog_answer_quests_new (answer_id, position, action, quest_id, objective_id)
SELECT answer_id, position, action, quest_id, objective_id FROM dialog_answer_quests;
DROP TABLE dialog_answer_quests;
ALTER TABLE dialog_answer_quests_new RENAME TO dialog_answer_quests;

-- Le PNJ lance ce monstre contre le joueur, après les autres effets de la réponse.
CREATE TABLE dialog_answer_fights (
    answer_id  INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    monster_id INTEGER NOT NULL,
    grade      INTEGER NOT NULL,
    FOREIGN KEY (monster_id, grade) REFERENCES monster_grades (monster_id, grade)
);

-- Classe à qui l'objectif est réservé ; vide pour toutes.
ALTER TABLE quest_objectives ADD COLUMN breed_id INTEGER CHECK (breed_id BETWEEN 1 AND 12);

-- Cartes qui remplissent un objectif « découvrir la carte » ou « découvrir la zone » : une seule suffit. Remplace la
-- colonne map_id de quest_objectives, restée vide.
CREATE TABLE quest_objective_maps (
    objective_id INTEGER NOT NULL REFERENCES quest_objectives (id),
    map_id       INTEGER NOT NULL REFERENCES maps (id),
    PRIMARY KEY (objective_id, map_id)
);

-- Le client ne donne que le texte de ces objectifs et, pour certains, leurs coordonnées : toutes les cartes du
-- continent à ces coordonnées conviennent.
CREATE TABLE objective_coordinates (
    objective_id INTEGER NOT NULL PRIMARY KEY,
    x            INTEGER NOT NULL,
    y            INTEGER NOT NULL
);
INSERT INTO objective_coordinates (objective_id, x, y) VALUES
    (133, 4, 1), (146, -2, 2), (147, -2, -6), (333, -6, 24), (335, -6, 5), (355, 17, -36),
    (363, 23, -4), (446, 10, -24), (459, 4, -7), (464, 9, -1), (537, -36, -56), (539, -31, 38),
    (545, -16, 1), (546, -11, 5), (547, -8, -1), (548, -17, 8), (549, -17, -3), (665, -1, 8),
    (668, -3, 12), (1087, -36, -56), (1101, -29, -12), (2607, 19, -22), (2609, 19, -22), (2753, -12, -44),
    (2770, -32, -60), (2782, -30, -53), (2835, 10, 15), (2863, -12, -6), (2962, -1, -4), (3202, 12, 5),
    (3203, 8, 2), (3204, -1, -4), (3205, -4, 0), (3206, 3, 1), (3207, 1, -5), (3208, 7, 1),
    (3209, 1, 3), (3210, 0, 3), (3211, -1, 9), (3212, -2, -8), (3213, 5, 20), (3467, 4, -19);
INSERT INTO quest_objective_maps (objective_id, map_id)
SELECT o.id, m.id
FROM objective_coordinates c
JOIN quest_objectives o ON o.id = c.objective_id
JOIN maps m ON m.x = c.x AND m.y = c.y
JOIN sub_areas s ON s.id = m.sub_area_id
JOIN areas a ON a.id = s.area_id
WHERE a.super_area_id = 0
  -- « Souterrain ténébreux », « Souterrain hasardeux »… : le souterrain, pas la surface.
  AND (c.objective_id NOT IN (133, 146, 147, 333, 335, 446) OR s.name = 'Souterrain mystérieux');
DROP TABLE objective_coordinates;

-- Objectifs qui nomment une sous-zone : « Champs d'Astrub » et « Le champ des Ingalsses ».
INSERT INTO quest_objective_maps (objective_id, map_id)
SELECT o.id, m.id FROM quest_objectives o JOIN maps m ON m.sub_area_id = 98 WHERE o.id IN (178, 286, 287);
INSERT INTO quest_objective_maps (objective_id, map_id)
SELECT o.id, m.id FROM quest_objectives o JOIN maps m ON m.sub_area_id = 3 WHERE o.id = 284;

-- Les listes de réponses importées étaient coupées à une longueur fixe : la dernière avait perdu un chiffre et
-- proposait une réponse sans rapport (3119 devenu 311 « Demander le contenu de la liste »). On retire ces réponses.
DELETE FROM dialog_question_answers WHERE question_id >= 1000 AND answer_id * 8 < question_id;
