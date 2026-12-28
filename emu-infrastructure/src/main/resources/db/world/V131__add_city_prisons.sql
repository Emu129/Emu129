-- Prisons de Bonta et de Brâkmar (EMU129-223). Un joueur aligné vaincu en terre ennemie y est enfermé, le temps que
-- son grade lui vaut ou jusqu'à ce qu'il paie sa caution. Durées et cautions : textes du client et
-- https://www.dofux.org/articles-199-.dx . Déduit : quelle réponse du client va avec quel grade.
CREATE TABLE prisons (
    city                 VARCHAR(20) NOT NULL PRIMARY KEY CHECK (city IN ('BONTA', 'BRAKMAR')),
    map_id               INTEGER     NOT NULL REFERENCES maps (id),
    cell_id              INTEGER     NOT NULL,
    guard_npc_id         INTEGER     NOT NULL REFERENCES npc_templates (id),
    -- Ce que le gardien dit à ceux que seul un compatriote peut délivrer.
    hopeless_question_id INTEGER     NOT NULL REFERENCES dialog_questions (id)
);
CREATE TABLE prison_sentences (
    grade       INTEGER NOT NULL PRIMARY KEY CHECK (grade > 0),
    minutes     INTEGER NOT NULL CHECK (minutes > 0),
    question_id INTEGER NOT NULL REFERENCES dialog_questions (id)
);

INSERT INTO dialog_questions (id, text) VALUES
    (2852, 'Tu crois vraiment que nous allons laisser sortir d''ici un Bontarien de ton niveau ? Hahaha ! 
Ta seule chance serait que des compatriotes viennent te délivrer, mais n''espère pas trop !'),
    (2853, 'Pour sortir d''ici, tu as le choix entre payer 64000 kamas de caution, ou attendre 1 heure 10 avant de pouvoir sortir. 
La prison est trop petite pour que nous gardions des êtres aussi misérable que toi indéfiniment...'),
    (2854, 'Pour sortir d''ici, tu as le choix entre payer 32000 kamas de caution, ou attendre 1 heure avant de pouvoir sortir. 
La prison est trop petite pour que nous gardions des êtres aussi misérable que toi indéfiniment...'),
    (2855, 'Pour sortir d''ici, tu as le choix entre payer 16000 kamas de caution, ou attendre 50 minutes avant de pouvoir sortir. 
La prison est trop petite pour que nous gardions des êtres aussi misérable que toi indéfiniment...'),
    (2856, 'Pour sortir d''ici, tu as le choix entre payer 8000 kamas de caution, ou attendre 40 minutes avant de pouvoir sortir. 
La prison est trop petite pour que nous gardions des êtres aussi misérable que toi indéfiniment...'),
    (2857, 'Pour sortir d''ici, tu as le choix entre payer 4000 kamas de caution, ou attendre 30 minutes avant de pouvoir sortir. 
La prison est trop petite pour que nous gardions des êtres aussi misérable que toi indéfiniment...'),
    (2858, 'Pour sortir d''ici, tu as le choix entre payer 2000 kamas de caution, ou attendre 20 minutes avant de pouvoir sortir. 
La prison est trop petite pour que nous gardions des êtres aussi misérable que toi indéfiniment...'),
    (2884, 'Pour sortir d''ici, tu as le choix entre payer 128000 kamas de caution, ou attendre 1 heure 20 avant de pouvoir sortir. 
La prison est trop petite pour que nous gardions des êtres aussi misérable que toi indéfiniment...');

DELETE FROM dialog_question_answers WHERE question_id IN (2852, 2853, 2854, 2855, 2856, 2857, 2858, 2859, 2884);

INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (2859, 0, 2506),
    (2859, 1, 2507),
    (2858, 0, 2510),
    (2858, 1, 2516),
    (2857, 0, 2511),
    (2857, 1, 2517),
    (2856, 0, 2512),
    (2856, 1, 2518),
    (2855, 0, 2513),
    (2855, 1, 2519),
    (2854, 0, 2514),
    (2854, 1, 2520),
    (2853, 0, 2515),
    (2853, 1, 2521),
    (2884, 0, 2523),
    (2884, 1, 2524);

INSERT INTO dialog_answer_costs (answer_id, kamas) VALUES
    (2506, 1000),
    (2510, 2000),
    (2511, 4000),
    (2512, 8000),
    (2513, 16000),
    (2514, 32000),
    (2515, 64000),
    (2523, 128000);

INSERT INTO dialog_answer_services (answer_id, service) VALUES
    (2506, 'PAY_BAIL'),
    (2507, 'LEAVE_PRISON'),
    (2510, 'PAY_BAIL'),
    (2516, 'LEAVE_PRISON'),
    (2511, 'PAY_BAIL'),
    (2517, 'LEAVE_PRISON'),
    (2512, 'PAY_BAIL'),
    (2518, 'LEAVE_PRISON'),
    (2513, 'PAY_BAIL'),
    (2519, 'LEAVE_PRISON'),
    (2514, 'PAY_BAIL'),
    (2520, 'LEAVE_PRISON'),
    (2515, 'PAY_BAIL'),
    (2521, 'LEAVE_PRISON'),
    (2523, 'PAY_BAIL'),
    (2524, 'LEAVE_PRISON');

INSERT INTO prisons (city, map_id, cell_id, guard_npc_id, hopeless_question_id) VALUES
    ('BONTA', 6164, 236, 330, 1288),
    ('BRAKMAR', 6171, 397, 348, 2852);

INSERT INTO prison_sentences (grade, minutes, question_id) VALUES
    (1, 2, 2859),
    (2, 20, 2858),
    (3, 30, 2857),
    (4, 40, 2856),
    (5, 50, 2855),
    (6, 60, 2854),
    (7, 70, 2853),
    (8, 80, 2884);
