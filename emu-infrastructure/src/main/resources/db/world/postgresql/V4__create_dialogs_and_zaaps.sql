-- Première question de chaque PNJ. Les PNJ sont vidés pour être réimportés avec elle au prochain lancement.
ALTER TABLE npc_templates ADD COLUMN initial_question_id INTEGER NOT NULL DEFAULT -1;
DELETE FROM npc_spawns;
DELETE FROM npc_templates;

-- Questions des dialogues : paramètres et réponses proposées, séparés par des points-virgules.
CREATE TABLE npc_questions (
    id         INTEGER      NOT NULL PRIMARY KEY,
    parameters VARCHAR(200) NOT NULL,
    answers    VARCHAR(200) NOT NULL
);

-- Actions déclenchées par une réponse, dans l'ordre. kind : QUESTION (target_id = question),
-- TELEPORT (target_id = carte, target_cell), END, ou NOT_SUPPORTED (type et arguments d'origine gardés).
CREATE TABLE npc_answer_actions (
    answer_id          INTEGER     NOT NULL,
    position           INTEGER     NOT NULL,
    kind               VARCHAR(20) NOT NULL,
    target_id          INTEGER     NOT NULL,
    target_cell        INTEGER     NOT NULL,
    original_type      INTEGER     NOT NULL,
    original_arguments TEXT        NOT NULL,
    PRIMARY KEY (answer_id, position)
);

-- Zaaps : carte, et cellule d'arrivée des voyageurs.
CREATE TABLE zaaps (
    map_id  INTEGER NOT NULL PRIMARY KEY,
    cell_id INTEGER NOT NULL
);
