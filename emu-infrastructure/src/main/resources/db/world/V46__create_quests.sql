-- Quêtes : étapes, objectifs, récompenses, et dialogues des PNJ qui en dépendent (EMU129-5).
-- Les noms et les textes sont dans le fichier lang « quests » du client (Q.q, Q.s, Q.o) : le serveur ne garde que
-- ce qu'il faut pour faire avancer la quête. Les colonnes name ne servent qu'à relire la base.

CREATE TABLE quests (
    id   INTEGER      NOT NULL PRIMARY KEY,
    name VARCHAR(200) NOT NULL
);

-- Étapes d'une quête, faites dans l'ordre de position. La récompense est donnée quand tous les objectifs de
-- l'étape sont remplis ; elle doit concorder avec celle que le client affiche (Q.s[étape].r).
CREATE TABLE quest_steps (
    id         INTEGER      NOT NULL PRIMARY KEY,
    quest_id   INTEGER      NOT NULL REFERENCES quests (id),
    position   INTEGER      NOT NULL CHECK (position >= 0),
    name       VARCHAR(200) NOT NULL,
    experience BIGINT       NOT NULL DEFAULT 0 CHECK (experience >= 0),
    kamas      BIGINT       NOT NULL DEFAULT 0 CHECK (kamas >= 0),
    UNIQUE (quest_id, position)
);

CREATE TABLE quest_step_reward_items (
    step_id          INTEGER NOT NULL REFERENCES quest_steps (id),
    position         INTEGER NOT NULL CHECK (position >= 0),
    item_template_id INTEGER NOT NULL REFERENCES item_templates (id),
    quantity         INTEGER NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (step_id, position)
);

CREATE TABLE quest_step_reward_spells (
    step_id  INTEGER NOT NULL REFERENCES quest_steps (id),
    spell_id INTEGER NOT NULL REFERENCES spells (id),
    PRIMARY KEY (step_id, spell_id)
);

-- Objectifs d'une étape, dans l'ordre du journal. type : numéro du client (Q.t) : 0 texte libre, 1 aller voir,
-- 2 montrer des objets, 3 rapporter des objets, 4 découvrir une carte, 5 découvrir une zone, 6 vaincre des
-- monstres en un seul combat, 7 vaincre un monstre, 8 utiliser, 9 retourner voir, 10 escorter, 11 défi contre un
-- joueur, 12 rapporter des âmes, 13 éliminer.
CREATE TABLE quest_objectives (
    id               INTEGER NOT NULL PRIMARY KEY,
    step_id          INTEGER NOT NULL REFERENCES quest_steps (id),
    position         INTEGER NOT NULL CHECK (position >= 0),
    type             INTEGER NOT NULL CHECK (type BETWEEN 0 AND 13),
    npc_template_id  INTEGER REFERENCES npc_templates (id),
    item_template_id INTEGER REFERENCES item_templates (id),
    monster_id       INTEGER REFERENCES monsters (id),
    quantity         INTEGER NOT NULL DEFAULT 1 CHECK (quantity > 0),
    map_id           INTEGER REFERENCES maps (id),
    UNIQUE (step_id, position)
);

-- Accueil d'un PNJ selon où en est le joueur d'une quête, à la place de son accueil habituel ; essayés dans
-- l'ordre de position, le premier qui convient l'emporte. situation : AVAILABLE (jamais commencée), ITEMS_BROUGHT
-- (en cours, et le joueur vient de remettre tous les objets que l'étape fait rapporter à ce PNJ), ONGOING (en
-- cours), FINISHED (terminée).
CREATE TABLE npc_quest_greetings (
    npc_template_id INTEGER     NOT NULL REFERENCES npc_templates (id),
    position        INTEGER     NOT NULL CHECK (position >= 0),
    quest_id        INTEGER     NOT NULL REFERENCES quests (id),
    situation       VARCHAR(20) NOT NULL CHECK (situation IN ('AVAILABLE', 'ITEMS_BROUGHT', 'ONGOING', 'FINISHED')),
    question_id     INTEGER     NOT NULL REFERENCES dialog_questions (id),
    PRIMARY KEY (npc_template_id, position)
);

-- Effets de quête d'une réponse, après ses dons et avant ses autres effets : commencer une quête, remplir un
-- objectif.
CREATE TABLE dialog_answer_quests (
    answer_id    INTEGER     NOT NULL REFERENCES dialog_answers (id),
    position     INTEGER     NOT NULL CHECK (position >= 0),
    action       VARCHAR(20) NOT NULL,
    quest_id     INTEGER REFERENCES quests (id),
    objective_id INTEGER REFERENCES quest_objectives (id),
    PRIMARY KEY (answer_id, position),
    CHECK ((action = 'START_QUEST' AND quest_id IS NOT NULL AND objective_id IS NULL)
        OR (action = 'COMPLETE_OBJECTIVE' AND quest_id IS NULL AND objective_id IS NOT NULL))
);

-- Expérience donnée par une réponse, avant ses effets de quête.
CREATE TABLE dialog_answer_experience (
    answer_id  INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    experience BIGINT  NOT NULL CHECK (experience > 0)
);

-- --- Quête 183 « Bienvenue ! » : Evayée Doureve (PNJ 868), Incarnam ----------------------------------------
-- Une étape, un objectif « Aller voir » rempli par le dialogue, qui donne 5, 10 ou 20 points d'expérience selon
-- la réponse choisie (comme sur les serveurs de l'époque).
INSERT INTO quests (id, name) VALUES (183, 'Bienvenue !');
INSERT INTO quest_steps (id, quest_id, position, name) VALUES (348, 183, 0, 'Bienvenue');
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id) VALUES (756, 348, 0, 1, 868);

-- --- Quête 184 « Piou » : Piou (PNJ 869), Incarnam ------------------------------------------------------------
-- Rapporter 6 Blé et 6 Fleurs de Lin ; récompense : 250 points d'expérience, 2 Plumes de Piou Bleu, Le Plussain.
INSERT INTO quests (id, name) VALUES (184, 'Piou');
INSERT INTO quest_steps (id, quest_id, position, name, experience) VALUES (349, 184, 0, 'Piou', 250);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES
    (349, 0, 6897, 2),
    (349, 1, 8537, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, quantity) VALUES
    (757, 349, 0, 3, 869, 289, 6),
    (785, 349, 1, 3, 869, 421, 6);

-- --- Dialogues des deux quêtes ----------------------------------------------------------------------------------
-- Les données importées avaient remplacé leurs réponses par d'autres, sans rapport : on les refait d'après le
-- client (dialog_fr : D.q, D.a).
INSERT INTO dialog_questions (id, text) VALUES
    (3711, 'Piiiiiiiiiiou'),
    (3712, 'Piou piou'),
    (3713, 'Un jour je me lèverai du bon pied, et je partirai à l''aventure.'),
    (3722, 'Piou piou piiiiiiiiiiiiiiiou !!!');
INSERT INTO dialog_answers (id, text) VALUES
    (3248, 'Oui'),
    (3249, 'Je m''y rends moi-même.'),
    (3251, 'La fortune sourit aux audacieux, toi aussi tente l''aventure !'),
    (3253, 'Bon repos.'),
    (3260, 'Euh piou ?'),
    (3263, 'Piou piou piou'),
    (3266, 'Piou !'),
    (3269, 'Piou piou piou ?');

DELETE FROM dialog_question_answers WHERE question_id IN (3706, 3707, 3708, 3709, 3710, 3723, 3724, 3725);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (3706, 0, 3248),
    (3707, 0, 3250),
    (3707, 1, 3249),
    (3708, 0, 3252),
    (3708, 1, 3251),
    (3709, 0, 3253),
    (3710, 0, 3260),
    (3710, 1, 3262),
    (3724, 0, 3269),
    (3724, 1, 3265),
    (3723, 0, 3264),
    (3723, 1, 3263),
    (3725, 0, 3266);

DELETE FROM dialog_answer_effects WHERE answer_id IN (3248, 3249, 3250, 3251, 3252, 3253, 3260, 3262, 3263, 3264,
                                                      3265, 3266, 3269);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (3248, 0, 'ASK_QUESTION', 3707, NULL, NULL),
    (3249, 0, 'ASK_QUESTION', 3708, NULL, NULL),
    (3251, 0, 'ASK_QUESTION', 3709, NULL, NULL),
    (3250, 0, 'CLOSE', NULL, NULL, NULL),
    (3252, 0, 'CLOSE', NULL, NULL, NULL),
    (3253, 0, 'CLOSE', NULL, NULL, NULL),
    (3260, 0, 'ASK_QUESTION', 3723, NULL, NULL),
    (3269, 0, 'ASK_QUESTION', 3723, NULL, NULL),
    (3262, 0, 'ASK_QUESTION', 3724, NULL, NULL),
    (3265, 0, 'ASK_QUESTION', 3710, NULL, NULL),
    (3264, 0, 'CLOSE', NULL, NULL, NULL),
    (3263, 0, 'ASK_QUESTION', 3725, NULL, NULL),
    (3266, 0, 'CLOSE', NULL, NULL, NULL);

INSERT INTO dialog_answer_experience (answer_id, experience) VALUES
    (3250, 5),
    (3252, 10),
    (3253, 20);

INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES
    (3248, 0, 'START_QUEST', 183, NULL),
    (3250, 0, 'COMPLETE_OBJECTIVE', NULL, 756),
    (3252, 0, 'COMPLETE_OBJECTIVE', NULL, 756),
    (3253, 0, 'COMPLETE_OBJECTIVE', NULL, 756),
    (3266, 0, 'START_QUEST', 184, NULL);

INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES
    (868, 0, 183, 'AVAILABLE', 3706),
    (868, 1, 183, 'ONGOING', 3707),
    (868, 2, 183, 'FINISHED', 3713),
    (869, 0, 184, 'AVAILABLE', 3710),
    (869, 1, 184, 'ITEMS_BROUGHT', 3722),
    (869, 2, 184, 'ONGOING', 3712),
    (869, 3, 184, 'FINISHED', 3711);
