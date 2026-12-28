-- Capture d'âmes, quêtes d'Otomaï et retour au temple (EMU129-195), générés par tools/generate_quest_dialogs_migration.py souls.
-- Ne pas modifier à la main : relancer le générateur.

-- 0 : son âme ne se laisse pas capturer.
ALTER TABLE monsters ADD COLUMN capturable BOOLEAN NOT NULL DEFAULT TRUE;
-- Réponses par lesquelles on donne à un PNJ les pierres d'âme que ses quêtes demandent.
CREATE TABLE dialog_answer_soul_deliveries (
    answer_id       INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    npc_template_id INTEGER NOT NULL REFERENCES npc_templates (id)
);

INSERT INTO dialog_questions (id, text) VALUES
    (4047, 'test'),
    (5794, 'Es-tu décidé à m''aider dans la capture de toutes les âmes de monstres dont j''ai besoin ? C''est une quête qui s''annonce épique, longue et périlleuse, mais la récompense sera à la hauteur de ton mérite. Je te donnerai un artefact d''une puissance inestimable. Il sera sûrement mieux exploité dans les mains d''un aventurier comme toi. Si tu veux m''aider, va voir mon assistante, elle t''expliquera quelles sont les créatures dont je recherche l''âme, et te fournira le matériel nécessaire pour y parvenir.'),
    (6123, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6124, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6125, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6126, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6127, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6128, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6129, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6130, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6131, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6132, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6133, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6134, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6135, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6136, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6137, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6138, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6139, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6140, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6141, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6142, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6143, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6144, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6145, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6146, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6147, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6148, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6149, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6150, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6151, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6152, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6153, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6154, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6155, 'Tu me ramènes les âmes que je t''ai demandées ?'),
    (6156, 'Incroyable, tu as réussi là où beaucoup ont échoué. Je suis impressionné. Il te reste un dernier effort à accomplir, et pas des moindres. J''ai besoin que tu me captures l''âme du Kralamoure. J''ai longtemps étudié cette créature, et je sais que sans une pierre d''âme adaptée, tu ne pourras jamais capturer son âme. Cette créature est unique, et l''on peut en dire autant de son âme.'),
    (6157, 'Magnifique, j''avoue que jamais je n''aurais pensé voir cela un jour. Pourtant ce moment est arrivé et tu as accompli un exploit digne des légendes. Voici une récompense à la hauteur de ton succès !'),
    (6158, 'Je vois que tu ne sais pas comment capturer une âme. Cette technique particulière est indispensable. Je peux t''aider à l''apprendre si tu le souhaites.'),
    (6160, 'J''ai inscris dans ton journal tout ce que tu devras faire pour réussir à capturer une âme de monstre. Tu iras sur Pandala, j''espère que tu aimes voyager !'),
    (6167, 'Bonjour, adressez-vous à Otomaï. Il vous confiera quelques tâches à la mesure de vos compétences. Et peut être même certains de ses secrets ....'),
    (6168, 'Je suis désolé même si je dois reconnaître ton enthousiasme, je te sais encore trop inexpérimenté pour m''aider. J''attendrai que tu aies davantage parcouru le monde pour te confier une quelconque tâche.'),
    (6710, 'Je suppose qu''en le relâchant au milieu des cultures je prouverai ma bonne foi à Ramond Santho qui me payera en échange de mes services.'),
    (7144, 'Tu reviens du temple ? J''espère que tu en as profité pour le visiter de fond en comble, il y a tant à faire là bas.');
INSERT INTO dialog_answers (id, text) VALUES
    (5306, 'J''ai quelques uns des ingrédients requis.'),
    (5307, 'J''ai quelques uns des ingrédients requis.'),
    (5308, 'J''ai quelques uns des ingrédients requis.'),
    (5309, 'J''ai quelques uns des ingrédients requis.'),
    (5310, 'J''ai quelques uns des ingrédients requis.'),
    (5311, 'J''ai quelques uns des ingrédients requis.'),
    (5312, 'J''ai quelques uns des ingrédients requis.'),
    (5313, 'J''ai quelques uns des ingrédients requis.'),
    (5314, 'J''ai quelques uns des ingrédients requis.'),
    (5315, 'J''ai quelques uns des ingrédients requis.'),
    (5316, 'J''ai quelques uns des ingrédients requis.'),
    (5317, 'J''ai quelques uns des ingrédients requis.'),
    (5318, 'J''ai quelques uns des ingrédients requis.'),
    (5319, 'J''ai quelques uns des ingrédients requis.'),
    (5320, 'J''ai quelques uns des ingrédients requis.'),
    (5321, 'J''ai quelques uns des ingrédients requis.'),
    (5322, 'J''ai quelques uns des ingrédients requis.'),
    (5323, 'J''ai quelques uns des ingrédients requis.'),
    (5324, 'J''ai quelques uns des ingrédients requis.'),
    (5325, 'J''ai quelques uns des ingrédients requis.'),
    (5326, 'J''ai quelques uns des ingrédients requis.'),
    (5327, 'J''ai quelques uns des ingrédients requis.'),
    (5328, 'J''ai quelques uns des ingrédients requis.'),
    (5329, 'J''ai quelques uns des ingrédients requis.'),
    (5330, 'J''ai quelques uns des ingrédients requis.'),
    (5331, 'J''ai quelques uns des ingrédients requis.'),
    (5332, 'J''ai quelques uns des ingrédients requis.'),
    (5333, 'J''ai quelques uns des ingrédients requis.'),
    (5334, 'J''ai quelques uns des ingrédients requis.'),
    (5335, 'J''ai quelques uns des ingrédients requis.'),
    (5336, 'J''ai quelques uns des ingrédients requis.'),
    (5337, 'J''ai quelques uns des ingrédients requis.'),
    (5338, 'J''ai quelques uns des ingrédients requis.'),
    (5339, 'J''ai quelques uns des ingrédients requis.');
UPDATE npc_templates SET greeting_question_id = 6167 WHERE id = 1077;
DELETE FROM dialog_question_answers WHERE question_id IN (2342, 4058, 5794, 6122, 6123, 6124, 6125, 6126, 6127, 6128, 6129, 6130, 6131, 6132, 6133, 6134, 6135, 6136, 6137, 6138, 6139, 6140, 6141, 6142, 6143, 6144, 6145, 6146, 6147, 6148, 6149, 6150, 6151, 6152, 6153, 6154, 6155, 6156, 6158, 6302, 6337);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (2342, 0, 6089),
    (2342, 1, 6088),
    (2342, 2, 1948),
    (4058, 0, 5340),
    (4058, 1, 3543),
    (4058, 2, 3532),
    (4058, 3, 3577),
    (5794, 0, 5367),
    (5794, 1, 5343),
    (6122, 0, 5306),
    (6123, 0, 5307),
    (6124, 0, 5308),
    (6125, 0, 5309),
    (6126, 0, 5310),
    (6127, 0, 5311),
    (6128, 0, 5312),
    (6129, 0, 5313),
    (6130, 0, 5314),
    (6131, 0, 5315),
    (6132, 0, 5316),
    (6133, 0, 5317),
    (6134, 0, 5318),
    (6135, 0, 5319),
    (6136, 0, 5320),
    (6137, 0, 5321),
    (6138, 0, 5322),
    (6139, 0, 5323),
    (6140, 0, 5324),
    (6141, 0, 5325),
    (6142, 0, 5326),
    (6143, 0, 5327),
    (6144, 0, 5328),
    (6145, 0, 5329),
    (6146, 0, 5330),
    (6147, 0, 5331),
    (6148, 0, 5332),
    (6149, 0, 5333),
    (6150, 0, 5334),
    (6151, 0, 5335),
    (6152, 0, 5336),
    (6153, 0, 5337),
    (6154, 0, 5338),
    (6155, 0, 5339),
    (6156, 0, 3532),
    (6156, 1, 3577),
    (6158, 0, 5345),
    (6158, 1, 5344),
    (6302, 0, 5540),
    (6337, 0, 5585),
    (6337, 1, 5587);
DELETE FROM dialog_answer_cost_items WHERE answer_id IN (5306, 5307, 5308, 5309, 5310, 5311, 5312, 5313, 5314, 5315, 5316, 5317, 5318, 5319, 5320, 5321, 5322, 5323, 5324, 5325, 5326, 5327, 5328, 5329, 5330, 5331, 5332, 5333, 5334, 5335, 5336, 5337, 5338, 5339, 5340, 5345, 5367, 5540, 5550, 5585, 6089, 7225, 7226);
DELETE FROM dialog_answer_costs WHERE answer_id IN (5306, 5307, 5308, 5309, 5310, 5311, 5312, 5313, 5314, 5315, 5316, 5317, 5318, 5319, 5320, 5321, 5322, 5323, 5324, 5325, 5326, 5327, 5328, 5329, 5330, 5331, 5332, 5333, 5334, 5335, 5336, 5337, 5338, 5339, 5340, 5345, 5367, 5540, 5550, 5585, 6089, 7225, 7226);
DELETE FROM dialog_answer_effects WHERE answer_id IN (5306, 5307, 5308, 5309, 5310, 5311, 5312, 5313, 5314, 5315, 5316, 5317, 5318, 5319, 5320, 5321, 5322, 5323, 5324, 5325, 5326, 5327, 5328, 5329, 5330, 5331, 5332, 5333, 5334, 5335, 5336, 5337, 5338, 5339, 5340, 5345, 5367, 5540, 5550, 5585, 6089, 7225, 7226);
DELETE FROM dialog_answer_rewards WHERE answer_id IN (5306, 5307, 5308, 5309, 5310, 5311, 5312, 5313, 5314, 5315, 5316, 5317, 5318, 5319, 5320, 5321, 5322, 5323, 5324, 5325, 5326, 5327, 5328, 5329, 5330, 5331, 5332, 5333, 5334, 5335, 5336, 5337, 5338, 5339, 5340, 5345, 5367, 5540, 5550, 5585, 6089, 7225, 7226);
DELETE FROM dialog_answer_quests WHERE answer_id IN (5306, 5307, 5308, 5309, 5310, 5311, 5312, 5313, 5314, 5315, 5316, 5317, 5318, 5319, 5320, 5321, 5322, 5323, 5324, 5325, 5326, 5327, 5328, 5329, 5330, 5331, 5332, 5333, 5334, 5335, 5336, 5337, 5338, 5339, 5340, 5345, 5367, 5540, 5550, 5585, 6089, 7225, 7226);
DELETE FROM dialog_answer_fights WHERE answer_id IN (5306, 5307, 5308, 5309, 5310, 5311, 5312, 5313, 5314, 5315, 5316, 5317, 5318, 5319, 5320, 5321, 5322, 5323, 5324, 5325, 5326, 5327, 5328, 5329, 5330, 5331, 5332, 5333, 5334, 5335, 5336, 5337, 5338, 5339, 5340, 5345, 5367, 5540, 5550, 5585, 6089, 7225, 7226);
DELETE FROM dialog_answer_experience WHERE answer_id IN (5306, 5307, 5308, 5309, 5310, 5311, 5312, 5313, 5314, 5315, 5316, 5317, 5318, 5319, 5320, 5321, 5322, 5323, 5324, 5325, 5326, 5327, 5328, 5329, 5330, 5331, 5332, 5333, 5334, 5335, 5336, 5337, 5338, 5339, 5340, 5345, 5367, 5540, 5550, 5585, 6089, 7225, 7226);
DELETE FROM dialog_answer_jobs WHERE answer_id IN (5306, 5307, 5308, 5309, 5310, 5311, 5312, 5313, 5314, 5315, 5316, 5317, 5318, 5319, 5320, 5321, 5322, 5323, 5324, 5325, 5326, 5327, 5328, 5329, 5330, 5331, 5332, 5333, 5334, 5335, 5336, 5337, 5338, 5339, 5340, 5345, 5367, 5540, 5550, 5585, 6089, 7225, 7226);
DELETE FROM dialog_answer_compasses WHERE answer_id IN (5540, 5585);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (5306, 0, 'CLOSE', NULL, NULL, NULL),
    (5307, 0, 'CLOSE', NULL, NULL, NULL),
    (5308, 0, 'CLOSE', NULL, NULL, NULL),
    (5309, 0, 'CLOSE', NULL, NULL, NULL),
    (5310, 0, 'CLOSE', NULL, NULL, NULL),
    (5311, 0, 'CLOSE', NULL, NULL, NULL),
    (5312, 0, 'CLOSE', NULL, NULL, NULL),
    (5313, 0, 'CLOSE', NULL, NULL, NULL),
    (5314, 0, 'CLOSE', NULL, NULL, NULL),
    (5315, 0, 'CLOSE', NULL, NULL, NULL),
    (5316, 0, 'CLOSE', NULL, NULL, NULL),
    (5317, 0, 'CLOSE', NULL, NULL, NULL),
    (5318, 0, 'CLOSE', NULL, NULL, NULL),
    (5319, 0, 'CLOSE', NULL, NULL, NULL),
    (5320, 0, 'CLOSE', NULL, NULL, NULL),
    (5321, 0, 'CLOSE', NULL, NULL, NULL),
    (5322, 0, 'CLOSE', NULL, NULL, NULL),
    (5323, 0, 'CLOSE', NULL, NULL, NULL),
    (5324, 0, 'CLOSE', NULL, NULL, NULL),
    (5325, 0, 'CLOSE', NULL, NULL, NULL),
    (5326, 0, 'CLOSE', NULL, NULL, NULL),
    (5327, 0, 'CLOSE', NULL, NULL, NULL),
    (5328, 0, 'CLOSE', NULL, NULL, NULL),
    (5329, 0, 'CLOSE', NULL, NULL, NULL),
    (5330, 0, 'CLOSE', NULL, NULL, NULL),
    (5331, 0, 'CLOSE', NULL, NULL, NULL),
    (5332, 0, 'CLOSE', NULL, NULL, NULL),
    (5333, 0, 'CLOSE', NULL, NULL, NULL),
    (5334, 0, 'CLOSE', NULL, NULL, NULL),
    (5335, 0, 'CLOSE', NULL, NULL, NULL),
    (5336, 0, 'CLOSE', NULL, NULL, NULL),
    (5337, 0, 'CLOSE', NULL, NULL, NULL),
    (5338, 0, 'CLOSE', NULL, NULL, NULL),
    (5339, 0, 'CLOSE', NULL, NULL, NULL),
    (5340, 0, 'ASK_QUESTION', 5794, NULL, NULL),
    (5345, 0, 'ASK_QUESTION', 6160, NULL, NULL),
    (5367, 0, 'CLOSE', NULL, NULL, NULL),
    (5540, 0, 'ASK_QUESTION', 6305, NULL, NULL),
    (5550, 0, 'CLOSE', NULL, NULL, NULL),
    (5585, 0, 'ASK_QUESTION', 6339, NULL, NULL),
    (6089, 0, 'ASK_QUESTION', 6710, NULL, NULL),
    (7225, 0, 'ASK_QUESTION', 7143, NULL, NULL),
    (7226, 0, 'ASK_QUESTION', 4047, NULL, NULL);
INSERT INTO dialog_answer_costs (answer_id, kamas, unless_owned_item_id, refused_question_id, own_currency) VALUES
    (5550, 0, 9956, NULL, 0);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed) VALUES
    (5550, 9953, 1, 1),
    (5550, 9954, 1, 1),
    (5550, 9955, 1, 1);
INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity, kamas) VALUES
    (5367, 0, 9686, 20, NULL),
    (5550, 0, 9956, 1, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES
    (5345, 0, 'START_QUEST', 440, NULL),
    (5367, 0, 'START_QUEST', 439, NULL),
    (7225, 0, 'START_QUEST', 471, NULL),
    (5550, 1, 'COMPLETE_OBJECTIVE', NULL, 2680);
INSERT INTO dialog_answer_soul_deliveries (answer_id, npc_template_id) VALUES
    (5306, 1077),
    (5307, 1077),
    (5308, 1077),
    (5309, 1077),
    (5310, 1077),
    (5311, 1077),
    (5312, 1077),
    (5313, 1077),
    (5314, 1077),
    (5315, 1077),
    (5316, 1077),
    (5317, 1077),
    (5318, 1077),
    (5319, 1077),
    (5320, 1077),
    (5321, 1077),
    (5322, 1077),
    (5323, 1077),
    (5324, 1077),
    (5325, 1077),
    (5326, 1077),
    (5327, 1077),
    (5328, 1077),
    (5329, 1077),
    (5330, 1077),
    (5331, 1077),
    (5332, 1077),
    (5333, 1077),
    (5334, 1077),
    (5335, 1077),
    (5336, 1077),
    (5337, 1077),
    (5338, 1077),
    (5339, 1077),
    (5540, 684),
    (5550, 1097),
    (5585, 183),
    (6089, 558);
DELETE FROM dialog_answer_conditions WHERE answer_id IN (5340, 5540, 5550, 5585, 6089);
INSERT INTO dialog_answer_conditions (answer_id, expression) VALUES
    (5340, 'Qa!439&Qf!439'),
    (5540, 'Qa=445&(SC=124|Qo!2673)'),
    (5550, 'Qa=445&(SC=153,3|Qo=2675)&(SC=119,2|Qo=2676)&(SC=118,2|Qo=2677)'),
    (5585, 'Qa=275&(SC=299|Qo=2704)'),
    (6089, 'Qa=112&SC=799');
DELETE FROM dialog_question_redirects WHERE question_id IN (4047, 5794);
INSERT INTO dialog_question_redirects (question_id, position, expression, target_question_id) VALUES
    (4047, 0, 'PG=1', 2257),
    (4047, 1, 'PG=2', 2221),
    (4047, 2, 'PG=3', 1935),
    (4047, 3, 'PG=4', 1978),
    (4047, 4, 'PG=5', 2199),
    (4047, 5, 'PG=6', 7143),
    (4047, 6, 'PG=7', 1942),
    (4047, 7, 'PG=8', 2028),
    (4047, 8, 'PG=9', 2083),
    (4047, 9, 'PG=10', 2064),
    (4047, 10, 'PG=11', 7143),
    (4047, 11, 'PG=12', 2525),
    (5794, 0, 'PL<50', 6168),
    (5794, 1, 'SK!413&Qa=440', 6160),
    (5794, 2, 'SK!413', 6158);
INSERT INTO dialog_answer_compasses (answer_id, map_id) VALUES
    (5345, 8244),
    (5540, 12053),
    (5585, 3433);
DELETE FROM npc_quest_greetings WHERE npc_template_id IN (471, 473, 476, 479, 481, 483, 494, 495, 496, 497, 609, 630, 914, 1077);
DELETE FROM npc_quest_greetings WHERE quest_id IN (439, 471);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id, step_id, breed_id, min_level, item_template_id, map_id, finished_quest_id, expression) VALUES
    (471, 0, 42, 'VISITED', 2257, NULL, NULL, NULL, NULL, NULL, 42, NULL),
    (471, 1, 471, 'VISITED', 7144, NULL, 1, NULL, NULL, NULL, 471, NULL),
    (471, 2, 25, 'VISITED', 2201, 75, NULL, NULL, NULL, NULL, NULL, NULL),
    (471, 3, 42, 'VISITED', 1951, 127, NULL, NULL, NULL, NULL, NULL, NULL),
    (471, 4, 42, 'VISITED', 1960, 132, NULL, NULL, NULL, NULL, NULL, NULL),
    (471, 5, 25, 'ONGOING', 2201, 75, NULL, NULL, NULL, NULL, NULL, NULL),
    (471, 6, 42, 'ONGOING', 1945, 118, NULL, NULL, NULL, NULL, NULL, NULL),
    (471, 7, 42, 'ONGOING', 2251, 127, NULL, NULL, NULL, NULL, NULL, NULL),
    (471, 8, 42, 'ONGOING', 2257, 132, NULL, NULL, NULL, NULL, NULL, NULL),
    (471, 9, 471, 'ONGOING', 7143, 996, 1, NULL, NULL, NULL, NULL, NULL),
    (471, 10, 42, 'AVAILABLE', 1909, NULL, 1, NULL, NULL, NULL, NULL, NULL),
    (471, 11, 471, 'AVAILABLE', 7142, NULL, 1, NULL, NULL, NULL, NULL, NULL),
    (471, 12, 42, 'FINISHED', 2257, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (473, 0, 37, 'VISITED', 2198, NULL, NULL, NULL, NULL, NULL, 37, NULL),
    (473, 1, 471, 'VISITED', 7144, NULL, 5, NULL, NULL, NULL, 471, NULL),
    (473, 2, 37, 'VISITED', 2018, 91, NULL, NULL, NULL, NULL, NULL, NULL),
    (473, 3, 37, 'ONGOING', 2195, 90, NULL, NULL, NULL, NULL, NULL, NULL),
    (473, 4, 37, 'ONGOING', 2197, 91, NULL, NULL, NULL, NULL, NULL, NULL),
    (473, 5, 37, 'ONGOING', 2198, 92, NULL, NULL, NULL, NULL, NULL, NULL),
    (473, 6, 471, 'ONGOING', 7143, 996, 5, NULL, NULL, NULL, NULL, NULL),
    (473, 7, 37, 'AVAILABLE', 2012, NULL, 5, NULL, NULL, NULL, NULL, NULL),
    (473, 8, 471, 'AVAILABLE', 7142, NULL, 5, NULL, NULL, NULL, NULL, NULL),
    (473, 9, 37, 'FINISHED', 2199, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (476, 0, 471, 'VISITED', 7144, NULL, 4, NULL, NULL, NULL, 471, NULL),
    (476, 1, 36, 'ONGOING', 1961, 88, NULL, NULL, NULL, NULL, NULL, NULL),
    (476, 2, 471, 'ONGOING', 7143, 996, 4, NULL, NULL, NULL, NULL, NULL),
    (476, 3, 471, 'AVAILABLE', 7142, NULL, 4, NULL, NULL, NULL, NULL, NULL),
    (479, 0, 16, 'VISITED', 1942, NULL, NULL, NULL, NULL, NULL, 16, NULL),
    (479, 1, 471, 'VISITED', 7144, NULL, 7, NULL, NULL, NULL, 471, NULL),
    (479, 2, 16, 'VISITED', 1942, 47, NULL, NULL, NULL, NULL, NULL, NULL),
    (479, 3, 38, 'VISITED', 2084, 94, NULL, NULL, NULL, NULL, NULL, NULL),
    (479, 4, 16, 'ONGOING', 1985, 44, NULL, NULL, NULL, NULL, NULL, NULL),
    (479, 5, 16, 'ONGOING', 2301, 46, NULL, NULL, NULL, NULL, NULL, NULL),
    (479, 6, 16, 'ONGOING', 1986, 47, NULL, NULL, NULL, NULL, NULL, NULL),
    (479, 7, 38, 'ONGOING', 2084, 94, NULL, NULL, NULL, NULL, NULL, NULL),
    (479, 8, 471, 'ONGOING', 7143, 996, 7, NULL, NULL, NULL, NULL, NULL),
    (479, 9, 16, 'AVAILABLE', 1941, NULL, 7, NULL, NULL, NULL, NULL, NULL),
    (479, 10, 471, 'AVAILABLE', 7142, NULL, 7, NULL, NULL, NULL, NULL, NULL),
    (479, 11, 16, 'FINISHED', 1942, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (481, 0, 15, 'VISITED', 1935, NULL, NULL, NULL, NULL, NULL, 15, NULL),
    (481, 1, 471, 'VISITED', 7144, NULL, 3, NULL, NULL, NULL, 471, NULL),
    (481, 2, 8, 'VISITED', 2062, 41, NULL, NULL, NULL, NULL, NULL, NULL),
    (481, 3, 8, 'ONGOING', 2062, 41, NULL, NULL, NULL, NULL, NULL, NULL),
    (481, 4, 15, 'ONGOING', 2174, 45, NULL, NULL, NULL, NULL, NULL, NULL),
    (481, 5, 15, 'ONGOING', 2139, 49, NULL, NULL, NULL, NULL, NULL, NULL),
    (481, 6, 15, 'ONGOING', 2138, 51, NULL, NULL, NULL, NULL, NULL, NULL),
    (481, 7, 471, 'ONGOING', 7143, 996, 3, NULL, NULL, NULL, NULL, NULL),
    (481, 8, 15, 'AVAILABLE', 1937, NULL, 3, NULL, NULL, NULL, NULL, NULL),
    (481, 9, 471, 'AVAILABLE', 7142, NULL, 3, NULL, NULL, NULL, NULL, NULL),
    (481, 10, 15, 'FINISHED', 1935, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (483, 0, 25, 'VISITED', 2186, NULL, NULL, NULL, NULL, NULL, 25, NULL),
    (483, 1, 471, 'VISITED', 7144, NULL, 9, NULL, NULL, NULL, 471, NULL),
    (483, 2, 25, 'VISITED', 2234, 75, NULL, NULL, NULL, NULL, NULL, NULL),
    (483, 3, 25, 'VISITED', 2303, 78, NULL, NULL, NULL, NULL, NULL, NULL),
    (483, 4, 25, 'ONGOING', 2083, 73, NULL, NULL, NULL, NULL, NULL, NULL),
    (483, 5, 25, 'ONGOING', 2204, 75, NULL, NULL, NULL, NULL, NULL, NULL),
    (483, 6, 25, 'ONGOING', 2008, 78, NULL, NULL, NULL, NULL, NULL, NULL),
    (483, 7, 471, 'ONGOING', 7143, 996, 9, NULL, NULL, NULL, NULL, NULL),
    (483, 8, 471, 'AVAILABLE', 7142, NULL, 9, NULL, NULL, NULL, NULL, NULL),
    (483, 9, 25, 'FINISHED', 2303, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (494, 0, 20, 'VISITED', 2170, NULL, NULL, NULL, NULL, NULL, 20, NULL),
    (494, 1, 471, 'VISITED', 7144, NULL, 8, NULL, NULL, NULL, 471, NULL),
    (494, 2, 20, 'VISITED', 2167, 76, NULL, NULL, NULL, NULL, NULL, NULL),
    (494, 3, 10, 'ONGOING', 2112, 29, NULL, NULL, 6790, NULL, NULL, NULL),
    (494, 4, 20, 'ONGOING', 2040, 67, NULL, NULL, NULL, NULL, NULL, NULL),
    (494, 5, 20, 'ONGOING', 2040, 68, NULL, NULL, NULL, NULL, NULL, NULL),
    (494, 6, 20, 'ONGOING', 2060, 69, NULL, NULL, NULL, NULL, NULL, NULL),
    (494, 7, 20, 'ONGOING', 2169, 76, NULL, NULL, NULL, NULL, NULL, NULL),
    (494, 8, 471, 'ONGOING', 7143, 996, 8, NULL, NULL, NULL, NULL, NULL),
    (494, 9, 20, 'AVAILABLE', 2028, NULL, 8, NULL, NULL, NULL, NULL, NULL),
    (494, 10, 471, 'AVAILABLE', 7142, NULL, 8, NULL, NULL, NULL, NULL, NULL),
    (494, 11, 20, 'FINISHED', 2310, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (495, 0, 21, 'VISITED', 2061, NULL, NULL, NULL, NULL, NULL, 21, NULL),
    (495, 1, 471, 'VISITED', 7144, NULL, 6, NULL, NULL, NULL, 471, NULL),
    (495, 2, 21, 'ONGOING', 2051, 61, NULL, NULL, NULL, NULL, NULL, NULL),
    (495, 3, 21, 'ONGOING', 2052, 62, NULL, NULL, NULL, NULL, NULL, NULL),
    (495, 4, 21, 'ONGOING', 2060, 63, NULL, NULL, NULL, NULL, NULL, NULL),
    (495, 5, 471, 'ONGOING', 7143, 996, 6, NULL, NULL, NULL, NULL, NULL),
    (495, 6, 21, 'AVAILABLE', 2046, NULL, 6, NULL, NULL, NULL, NULL, NULL),
    (495, 7, 471, 'AVAILABLE', 7142, NULL, 6, NULL, NULL, NULL, NULL, NULL),
    (495, 8, 21, 'FINISHED', 2061, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (496, 0, 471, 'VISITED', 7144, NULL, 10, NULL, NULL, NULL, 471, NULL),
    (496, 1, 39, 'VISITED', 2067, 104, NULL, NULL, NULL, NULL, NULL, NULL),
    (496, 2, 39, 'ONGOING', 2238, 102, NULL, NULL, NULL, NULL, NULL, NULL),
    (496, 3, 39, 'ONGOING', 2243, 104, NULL, NULL, NULL, NULL, NULL, NULL),
    (496, 4, 471, 'ONGOING', 7143, 996, 10, NULL, NULL, NULL, NULL, NULL),
    (496, 5, 39, 'AVAILABLE', 2064, NULL, 10, NULL, NULL, NULL, NULL, NULL),
    (496, 6, 471, 'AVAILABLE', 7142, NULL, 10, NULL, NULL, NULL, NULL, NULL),
    (496, 7, 39, 'FINISHED', 2071, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (497, 0, 38, 'VISITED', 2089, NULL, NULL, NULL, NULL, NULL, 38, NULL),
    (497, 1, 471, 'VISITED', 7144, NULL, 2, NULL, NULL, NULL, 471, NULL),
    (497, 2, 13, 'VISITED', 2290, 35, NULL, NULL, NULL, NULL, NULL, NULL),
    (497, 3, 13, 'VISITED', 2339, 37, NULL, NULL, NULL, NULL, NULL, NULL),
    (497, 4, 13, 'ONGOING', 2290, 35, NULL, NULL, NULL, NULL, NULL, NULL),
    (497, 5, 13, 'ONGOING', 2129, 36, NULL, NULL, NULL, NULL, NULL, NULL),
    (497, 6, 13, 'ONGOING', 2129, 37, NULL, NULL, NULL, NULL, NULL, NULL),
    (497, 7, 38, 'ONGOING', 2220, 93, NULL, NULL, NULL, NULL, NULL, NULL),
    (497, 8, 38, 'ONGOING', 2222, 94, NULL, NULL, NULL, NULL, NULL, NULL),
    (497, 9, 471, 'ONGOING', 7143, 996, 2, NULL, NULL, NULL, NULL, NULL),
    (497, 10, 38, 'AVAILABLE', 2221, NULL, 2, NULL, NULL, NULL, NULL, NULL),
    (497, 11, 471, 'AVAILABLE', 7142, NULL, 2, NULL, NULL, NULL, NULL, NULL),
    (497, 12, 38, 'FINISHED', 2244, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (609, 0, 471, 'VISITED', 7144, NULL, 11, NULL, NULL, NULL, 471, NULL),
    (609, 1, 471, 'ONGOING', 7143, 996, 11, NULL, NULL, NULL, NULL, NULL),
    (609, 2, 471, 'AVAILABLE', 7142, NULL, 11, NULL, NULL, NULL, NULL, NULL),
    (630, 0, 102, 'VISITED', 2678, NULL, NULL, NULL, NULL, NULL, 102, NULL),
    (630, 1, 471, 'VISITED', 7144, NULL, 12, NULL, NULL, NULL, 471, NULL),
    (630, 2, 97, 'VISITED', 2523, 157, NULL, NULL, NULL, NULL, NULL, NULL),
    (630, 3, 97, 'VISITED', 2523, 158, NULL, NULL, NULL, NULL, NULL, NULL),
    (630, 4, 97, 'VISITED', 2569, 159, NULL, NULL, NULL, NULL, NULL, NULL),
    (630, 5, 102, 'VISITED', 2678, 179, NULL, NULL, NULL, NULL, NULL, NULL),
    (630, 6, 97, 'ONGOING', 2523, 157, NULL, NULL, NULL, NULL, NULL, NULL),
    (630, 7, 97, 'ONGOING', 2524, 158, NULL, NULL, NULL, NULL, NULL, NULL),
    (630, 8, 102, 'ONGOING', 2676, 177, NULL, NULL, NULL, NULL, NULL, NULL),
    (630, 9, 102, 'ONGOING', 2718, 179, NULL, NULL, NULL, NULL, NULL, NULL),
    (630, 10, 471, 'ONGOING', 7143, 996, 12, NULL, NULL, NULL, NULL, NULL),
    (630, 11, 102, 'AVAILABLE', 2674, NULL, 12, NULL, NULL, NULL, NULL, NULL),
    (630, 12, 471, 'AVAILABLE', 7142, NULL, 12, NULL, NULL, NULL, NULL, NULL),
    (630, 13, 102, 'FINISHED', 2718, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (914, 0, 439, 'VISITED', 6157, NULL, NULL, NULL, NULL, NULL, 439, NULL),
    (914, 1, 439, 'ONGOING', 6156, 881, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 0, 439, 'ONGOING', 6122, 847, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 1, 439, 'ONGOING', 6123, 848, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 2, 439, 'ONGOING', 6124, 849, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 3, 439, 'ONGOING', 6125, 850, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 4, 439, 'ONGOING', 6126, 851, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 5, 439, 'ONGOING', 6127, 852, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 6, 439, 'ONGOING', 6128, 853, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 7, 439, 'ONGOING', 6129, 854, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 8, 439, 'ONGOING', 6130, 855, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 9, 439, 'ONGOING', 6131, 856, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 10, 439, 'ONGOING', 6132, 857, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 11, 439, 'ONGOING', 6133, 858, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 12, 439, 'ONGOING', 6134, 859, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 13, 439, 'ONGOING', 6135, 860, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 14, 439, 'ONGOING', 6136, 861, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 15, 439, 'ONGOING', 6137, 862, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 16, 439, 'ONGOING', 6138, 863, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 17, 439, 'ONGOING', 6139, 864, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 18, 439, 'ONGOING', 6140, 865, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 19, 439, 'ONGOING', 6141, 866, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 20, 439, 'ONGOING', 6142, 867, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 21, 439, 'ONGOING', 6143, 868, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 22, 439, 'ONGOING', 6144, 869, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 23, 439, 'ONGOING', 6145, 870, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 24, 439, 'ONGOING', 6146, 871, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 25, 439, 'ONGOING', 6147, 872, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 26, 439, 'ONGOING', 6148, 873, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 27, 439, 'ONGOING', 6149, 874, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 28, 439, 'ONGOING', 6150, 875, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 29, 439, 'ONGOING', 6151, 876, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 30, 439, 'ONGOING', 6152, 877, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 31, 439, 'ONGOING', 6153, 878, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 32, 439, 'ONGOING', 6154, 879, NULL, NULL, NULL, NULL, NULL, NULL),
    (1077, 33, 439, 'ONGOING', 6155, 880, NULL, NULL, NULL, NULL, NULL, NULL);
UPDATE quest_objectives SET type = 4 WHERE id = 2607;
UPDATE quest_objectives SET type = 1, npc_template_id = 914 WHERE id = 2608;
UPDATE quest_objectives SET type = 4 WHERE id = 2609;
UPDATE quest_objectives SET type = 12, npc_template_id = 684, monster_id = 124, quantity = 1 WHERE id = 2674;
UPDATE quest_objectives SET type = 12, npc_template_id = 1097, monster_id = 153, quantity = 3 WHERE id = 2675;
UPDATE quest_objectives SET type = 12, npc_template_id = 1097, monster_id = 119, quantity = 2 WHERE id = 2676;
UPDATE quest_objectives SET type = 12, npc_template_id = 1097, monster_id = 118, quantity = 2 WHERE id = 2677;
UPDATE quest_objectives SET type = 12, npc_template_id = 183, monster_id = 299, quantity = 1 WHERE id = 2704;
UPDATE quest_objectives SET type = 12, npc_template_id = 558, monster_id = 799, quantity = 1 WHERE id = 2952;
UPDATE quest_objectives SET type = 4, breed_id = 1 WHERE id = 3202;
UPDATE quest_objectives SET type = 4, breed_id = 2 WHERE id = 3203;
UPDATE quest_objectives SET type = 4, breed_id = 3 WHERE id = 3204;
UPDATE quest_objectives SET type = 4, breed_id = 4 WHERE id = 3205;
UPDATE quest_objectives SET type = 4, breed_id = 5 WHERE id = 3206;
UPDATE quest_objectives SET type = 4, breed_id = 6 WHERE id = 3207;
UPDATE quest_objectives SET type = 4, breed_id = 7 WHERE id = 3208;
UPDATE quest_objectives SET type = 4, breed_id = 8 WHERE id = 3209;
UPDATE quest_objectives SET type = 4, breed_id = 9 WHERE id = 3210;
UPDATE quest_objectives SET type = 4, breed_id = 10 WHERE id = 3211;
UPDATE quest_objectives SET type = 4, breed_id = 11 WHERE id = 3212;
UPDATE quest_objectives SET type = 4, breed_id = 12 WHERE id = 3213;
UPDATE quest_objectives SET type = 9, npc_template_id = 471, breed_id = 1 WHERE id = 3214;
UPDATE quest_objectives SET type = 9, npc_template_id = 497, breed_id = 2 WHERE id = 3215;
UPDATE quest_objectives SET type = 9, npc_template_id = 481, breed_id = 3 WHERE id = 3216;
UPDATE quest_objectives SET type = 9, npc_template_id = 476, breed_id = 4 WHERE id = 3217;
UPDATE quest_objectives SET type = 9, npc_template_id = 473, breed_id = 5 WHERE id = 3218;
UPDATE quest_objectives SET type = 9, npc_template_id = 495, breed_id = 6 WHERE id = 3219;
UPDATE quest_objectives SET type = 9, npc_template_id = 479, breed_id = 7 WHERE id = 3220;
UPDATE quest_objectives SET type = 9, npc_template_id = 494, breed_id = 8 WHERE id = 3221;
UPDATE quest_objectives SET type = 9, npc_template_id = 483, breed_id = 9 WHERE id = 3222;
UPDATE quest_objectives SET type = 9, npc_template_id = 496, breed_id = 10 WHERE id = 3223;
UPDATE quest_objectives SET type = 9, npc_template_id = 609, breed_id = 11 WHERE id = 3224;
UPDATE quest_objectives SET type = 9, npc_template_id = 630, breed_id = 12 WHERE id = 3225;
DELETE FROM quest_objective_maps WHERE objective_id IN (2607, 2609, 3202, 3203, 3204, 3205, 3206, 3207, 3208, 3209, 3210, 3211, 3212, 3213);
INSERT INTO quest_objective_maps (objective_id, map_id) VALUES
    (2607, 8351),
    (2609, 8244),
    (3202, 1554),
    (3203, 1546),
    (3204, 1470),
    (3205, 6926),
    (3206, 1469),
    (3207, 1544),
    (3208, 6928),
    (3209, 1549),
    (3210, 1558),
    (3211, 1466),
    (3212, 6949),
    (3213, 8490);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES
    (880, 0, 9718, 1),
    (881, 0, 7754, 1);
UPDATE item_template_effects SET min_value = 25, max_value = 75 WHERE template_id = 6987 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 25, max_value = 125 WHERE template_id = 7004 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 25, max_value = 175 WHERE template_id = 7005 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 25, max_value = 225 WHERE template_id = 7006 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 50, max_value = 100 WHERE template_id = 7007 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 50, max_value = 150 WHERE template_id = 7008 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 50, max_value = 200 WHERE template_id = 7009 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 50, max_value = 250 WHERE template_id = 7331 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 75, max_value = 125 WHERE template_id = 7332 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 75, max_value = 175 WHERE template_id = 7333 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 75, max_value = 225 WHERE template_id = 7334 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 75, max_value = 275 WHERE template_id = 7335 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 25, max_value = 525 WHERE template_id = 7336 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 50, max_value = 550 WHERE template_id = 7337 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 75, max_value = 575 WHERE template_id = 7338 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 25, max_value = 2025 WHERE template_id = 9474 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 50, max_value = 2050 WHERE template_id = 9475 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 75, max_value = 2075 WHERE template_id = 9476 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 100, max_value = 150 WHERE template_id = 9686 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 100, max_value = 200 WHERE template_id = 9687 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 100, max_value = 250 WHERE template_id = 9688 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 100, max_value = 300 WHERE template_id = 9689 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 100, max_value = 1100 WHERE template_id = 9690 AND effect_id = 705;
UPDATE item_template_effects SET min_value = 100, max_value = 2100 WHERE template_id = 9718 AND effect_id = 705;
UPDATE monsters SET capturable = FALSE WHERE id IN (160, 161, 162, 163, 164, 165, 166, 167, 168, 169, 246, 290, 455, 865, 866, 1108, 2630, 2691);
