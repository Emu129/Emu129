-- EMU129-212 : voyance de Yova Etna, et délai de retour propre aux monstres rares.

-- Temps que met un groupe à revenir une fois vaincu ; NULL pour le délai ordinaire. Valeurs d'un serveur 1.29 existant.
ALTER TABLE fixed_monster_groups ADD COLUMN return_seconds INTEGER CHECK (return_seconds > 0);
UPDATE fixed_monster_groups SET return_seconds = 21200 WHERE map_id = 325 AND cell_id = 184;
UPDATE fixed_monster_groups SET return_seconds = 600 WHERE map_id IN (4, 5) AND cell_id = 267;
UPDATE fixed_monster_groups SET return_seconds = 43200 WHERE map_id = 1443 AND cell_id = 429;
UPDATE fixed_monster_groups SET return_seconds = 3600 WHERE map_id = 1837 AND cell_id = 268;
UPDATE fixed_monster_groups SET return_seconds = 79200 WHERE map_id = 2038 AND cell_id = 282;
UPDATE fixed_monster_groups SET return_seconds = 180 WHERE map_id = 7323 AND cell_id = 224;
UPDATE fixed_monster_groups SET return_seconds = 900 WHERE map_id = 8557 AND cell_id = 387;

-- Le délai avant le retour du Dark Vlad s'affiche dans la réponse de la voyante.
CREATE TABLE dialog_question_parameters_new (
    question_id INTEGER     NOT NULL REFERENCES dialog_questions (id),
    position    INTEGER     NOT NULL,
    parameter   VARCHAR(20) NOT NULL CHECK (parameter IN ('PLAYER_NAME', 'BANK_COST', 'JACKPOT', 'DARK_VLAD_RETURN')),
    PRIMARY KEY (question_id, position)
);
INSERT INTO dialog_question_parameters_new (question_id, position, parameter)
SELECT question_id, position, parameter FROM dialog_question_parameters;
DROP TABLE dialog_question_parameters;
ALTER TABLE dialog_question_parameters_new RENAME TO dialog_question_parameters;

-- Réponse à laquelle le PNJ réplique selon l'état du monde : la première vision qui se vérifie.
CREATE TABLE dialog_answer_visions (
    answer_id   INTEGER     NOT NULL REFERENCES dialog_answers (id),
    position    INTEGER     NOT NULL,
    sight       VARCHAR(20) NOT NULL CHECK (sight IN ('MONSTER_PRESENT', 'MONSTER_ABSENT', 'VILLAGE_OF_BONTA',
        'VILLAGE_OF_BRAKMAR', 'PRISM_WITHIN_REACH', 'PRISM_OUT_OF_REACH')),
    subject_id  INTEGER     NOT NULL,
    question_id INTEGER     NOT NULL REFERENCES dialog_questions (id),
    PRIMARY KEY (answer_id, position)
);

INSERT INTO dialog_questions (id, text) VALUES
    (1650, 'Il me faut d''avantage de précisions, il faut que j''oriente ma divination sur un lieu précis avant de consulter ma boule de cristal.'),
    (1652, 'Les habitants de ce village sont très ingénieux, mais ils n''ont pas réussi pour autant à rendre leur village imprenable.  
* frotte sa boule de cristal * 
Les troupes de Bonta contrôlent le village pour le moment, mais peut-être plus pour très longtemps...'),
    (1653, 'Les habitants de ce village sont trés ingénieux, mais ils n''ont pas reussi pour autant à rendre leur village imprenable.  
* frotte sa boule de cristal * 
Les troupes de Brâkmar contrôle le village pour le moment, mais peut-être plus pour trés longtemps...'),
    (1654, 'Le territoire des Dopeuls, hmm, c''est un lieu qui regorge de magie. Les créatures qui y résident prennent l''apparence de tout ce qu''ils rencontrent. 
* frotte sa boule de cristal * 
Je vois qu''il y''a des boulversements d''alignement fréquent là bas, pour le moment ce sont les troupes de  
Bonta qui contrôlent cette zone.'),
    (1655, 'Le territoire des Dopeuls, hmm, c''est un lieu qui regorge de magie. Les créatures qui y résident prennent l''apparence de tout ce qu''ils rencontrent. 
* frotte sa boule de cristal * 
Je vois qu''il y''a des boulversements d''alignement fréquent là bas, pour le moment ce sont les troupes de  
Brâkmar qui contrôlent cette zone.'),
    (1656, 'Les brigandins sont doués dans la réparation, leur nouveau prisme est déjà actif, mais il ne le restera pas éternellement...'),
    (1657, 'Le prisme a été détruit il y a peu, et il n''a toujours pas été réparé.'),
    (1658, 'Je ressens une energie importante dans la salle du prisme, le territoire des Dopeuls est donc vulnérable aux attaques en ce moment.'),
    (1659, 'Le prisme de cette zone n''a pas encore été reconstruit, le territoire des Dopeuls est inattaquable pour le moment.'),
    (1663, 'Le dark vlad a refait surface, il hante de nouveau la forêt maléfique !'),
    (1665, 'Je sens une présence maléfique dans le donjon du dragon cochon !'),
    (2936, 'Le Dark Vlad reviendra du royaume des morts dans à peu près #1 minutes !');
INSERT INTO dialog_question_parameters (question_id, position, parameter) VALUES (2936, 0, 'DARK_VLAD_RETURN');

DELETE FROM dialog_question_answers WHERE question_id IN (1640, 1651, 1664);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (1640, 0, 1274), (1640, 1, 1275),
    (1650, 0, 1276), (1650, 1, 1277),
    (1651, 0, 1284), (1651, 1, 1285),
    (1652, 0, 1278), (1653, 0, 1279), (1654, 0, 1282), (1655, 0, 1283),
    (1664, 0, 2574);
DELETE FROM dialog_answer_effects WHERE answer_id IN (1274, 1275, 1276, 1277, 1278, 1279, 1282, 1283, 1284, 1285, 2574);
INSERT INTO dialog_answer_costs (answer_id, kamas) VALUES (1274, 100), (1275, 100), (2574, 1000);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id) VALUES
    (1274, 0, 'ASK_QUESTION', 1650), (1275, 0, 'ASK_QUESTION', 1651), (1285, 0, 'ASK_QUESTION', 1665);
-- Monstre 107 : Dark Vlad ; sous-zones 76 et 62 : villages des Brigandins et des Dopeuls. Aucun texte ne parle d'un village
-- encore neutre : la voyante parle alors de son prisme, à portée de tous.
INSERT INTO dialog_answer_visions (answer_id, position, sight, subject_id, question_id) VALUES
    (1284, 0, 'MONSTER_ABSENT', 107, 1664), (1284, 1, 'MONSTER_PRESENT', 107, 1663),
    (2574, 0, 'MONSTER_ABSENT', 107, 2936), (2574, 1, 'MONSTER_PRESENT', 107, 1663),
    (1276, 0, 'VILLAGE_OF_BONTA', 76, 1652), (1276, 1, 'VILLAGE_OF_BRAKMAR', 76, 1653),
    (1276, 2, 'PRISM_WITHIN_REACH', 76, 1656),
    (1277, 0, 'VILLAGE_OF_BONTA', 62, 1654), (1277, 1, 'VILLAGE_OF_BRAKMAR', 62, 1655),
    (1277, 2, 'PRISM_WITHIN_REACH', 62, 1658),
    (1278, 0, 'PRISM_WITHIN_REACH', 76, 1656), (1278, 1, 'PRISM_OUT_OF_REACH', 76, 1657),
    (1279, 0, 'PRISM_WITHIN_REACH', 76, 1656), (1279, 1, 'PRISM_OUT_OF_REACH', 76, 1657),
    (1282, 0, 'PRISM_WITHIN_REACH', 62, 1658), (1282, 1, 'PRISM_OUT_OF_REACH', 62, 1659),
    (1283, 0, 'PRISM_WITHIN_REACH', 62, 1658), (1283, 1, 'PRISM_OUT_OF_REACH', 62, 1659);
