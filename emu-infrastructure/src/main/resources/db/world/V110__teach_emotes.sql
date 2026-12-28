-- Attitudes à apprendre en jeu et titres des objets portés (EMU129-188).
-- Numéros des attitudes : fichier lang « emotes » du client. Sources : dialogues du client, scripts StarLoco, et les
-- articles 13992, 14136 et 7869 de JeuxOnLine.

-- Un PNJ apprend une attitude en disant ce texte.
CREATE TABLE dialog_question_emotes (
    question_id INTEGER NOT NULL REFERENCES dialog_questions (id),
    emote_id    INTEGER NOT NULL CHECK (emote_id BETWEEN 1 AND 32),
    PRIMARY KEY (question_id, emote_id)
);

-- Un socle apprend une attitude à qui le touche.
CREATE TABLE emote_plinths (
    map_id   INTEGER NOT NULL REFERENCES maps (id),
    cell_id  INTEGER NOT NULL,
    emote_id INTEGER NOT NULL CHECK (emote_id BETWEEN 1 AND 32),
    PRIMARY KEY (map_id, cell_id)
);

-- Une attitude que l'on a tant que l'on porte ce nombre de ces objets.
CREATE TABLE gear_emotes (
    emote_id INTEGER NOT NULL PRIMARY KEY CHECK (emote_id BETWEEN 1 AND 32),
    pieces   INTEGER NOT NULL CHECK (pieces > 0)
);
CREATE TABLE gear_emote_items (
    emote_id         INTEGER NOT NULL REFERENCES gear_emotes (emote_id),
    item_template_id INTEGER NOT NULL REFERENCES item_templates (id),
    PRIMARY KEY (emote_id, item_template_id)
);

-- Le titre affiché tant que l'on porte cet objet.
CREATE TABLE gear_titles (
    item_template_id INTEGER NOT NULL PRIMARY KEY REFERENCES item_templates (id),
    title_id         INTEGER NOT NULL CHECK (title_id > 0)
);

-- Heure du serveur pendant laquelle une question en remplace une autre ; NULL pour toute la journée.
ALTER TABLE dialog_question_redirects ADD COLUMN hour INTEGER CHECK (hour BETWEEN 0 AND 23);

-- Signe de la main, applaudir, colère, peur, arme, saluer, croiser les bras.
INSERT INTO emote_plinths (map_id, cell_id, emote_id) VALUES
    (2037, 282, 2),
    (2025, 282, 3),
    (2039, 282, 4),
    (2047, 282, 5),
    (8254, 282, 6),
    (2099, 148, 9),
    (8539, 282, 14);

-- La flûte, la panoplie du Champion avec son familier, et n'importe quel objet du Vampyre.
INSERT INTO gear_emotes (emote_id, pieces) VALUES
    (7, 1),
    (21, 5),
    (23, 1);
INSERT INTO gear_emote_items (emote_id, item_template_id) VALUES
    (7, 1505), (7, 8627),
    (21, 8067), (21, 8068), (21, 8069), (21, 8070), (21, 8071),
    (23, 10054), (23, 10055), (23, 10056), (23, 10058), (23, 10061), (23, 10102);

-- Bouclier draconique : « Terreur de la Presqu'île ». Objets du Vampyre : « Vampyre ».
INSERT INTO gear_titles (item_template_id, title_id) VALUES
    (10906, 20),
    (10054, 2), (10055, 2), (10056, 2), (10058, 2), (10061, 2), (10102, 2);
UPDATE item_template_effects SET min_value = 20, max_value = 20 WHERE template_id = 10906 AND effect_id = 724;

INSERT INTO dialog_questions (id, text) VALUES
    (685, 'Voilà une Icône que je vénère particulièrement 
Votre esprit s''est élevé à présent 
Maintenant il vous faut travailler votre communication 
Qui sera essentielle à cette communion'),
    (686, 'Répondez à ces 3 questions 
Uniquement par des affirmations. 
La première est la plus facile, 
Pour son amour combien dépenser de mille ?'),
    (687, 'Et voilà la seconde question, 
D''après vous comment se mesure l''attention 
Au sein d''un couple amoureux, 
En terme de quantité se sera mieux.'),
    (688, 'Et voilà la seconde question, 
D''après vous comment se mesure l''attention 
Au sein d''un couple amoureux, 
En terme de quantité se sera mieux.'),
    (689, 'Voici l''ultime interrogation, 
Puis nous évaluerons la situation. 
Interessons nous aux petits calins, 
Le soir, le midi, ou le matin ? 
'),
    (691, 'Voici l''ultime interrogation, 
Puis nous évaluerons la situation. 
Interessons nous aux petits calins, 
Le soir, le midi, ou le matin ? 
'),
    (692, 'La deception s''abat sur moi 
Cette épreuve vous est fatale 
'),
    (694, 'Je tiens à vous faire mes hommages. 
Enfin quelqu''un comprenant le message, 
Nul chose en amour n''est déterminée, 
A chacun de choisir sa destinée.'),
    (695, 'Il vous suffira juste de méditer. 
A l''heure nulle vous reviendrez. 
Cette heure secrete qui vaut bien un baiser, 
La patience sera votre alliée.'),
    (696, 'La joie m''inonde de larmes, 
Et ce, uniquement grâce à vous. 
La graine de connaissance s''est logée dans votre âme, 
Voici le secret attendu, il s''agit du "Bisous"...'),
    (1360, '*Ciseaux* 
Hmm, mais comment ? Ce n''est pas possible ? Tricheur !'),
    (1361, '*Feuille* 
Hmm, mais comment ? Ce n''est pas possible ? Tricheur !'),
    (1362, '*Pierre* 
Hmm, mais comment ? Ce n''est pas possible ? Tricheur !'),
    (1366, 'Comme promis, voici ta récompense, mais je me demande bien comment tu as réussi à gagner...'),
    (1381, 'Lik millik privik kik jik''i pivik tik dinnik iki dik tik pirtigik mik pivik dik clirvinikik. Rippirtik mik quilikik chisik ii migik itk sik tik fik binik chisix tik iki clirviniki ispisik ink instik.'),
    (1384, 'Mircik tik, sik tik bisik dik mik limirik ivinirik, n''isik pik i rivinirk mik nirrik !'),
    (1385, 'Tik nik triviris pis tijirs lik ripinsik dik tinik dictinnirik, riflichik ink pik ii lik fiçinik dik nirrik ink nikirik...');

-- Le bisou, le pierre-feuille-ciseaux et s'allonger.
INSERT INTO dialog_question_emotes (question_id, emote_id) VALUES
    (696, 10),
    (1366, 11), (1366, 12), (1366, 13),
    (3291, 19);

-- Le Capitaine Igloute, au bout du donjon : « Se sauver en courant » sort du donjon. L'autre réponse, au même texte,
-- envoyait dans un autre donjon.
DELETE FROM dialog_question_answers WHERE question_id = 3291 AND answer_id = 2946;

-- Pierre-feuille-ciseaux de Grizmine : la troisième manche n'est gagnée que par un joueur clairvoyant.
UPDATE dialog_answer_effects SET next_question_id = 1360 WHERE answer_id = 1025;
UPDATE dialog_answer_effects SET next_question_id = 1362 WHERE answer_id = 1026;
UPDATE dialog_answer_effects SET next_question_id = 1361 WHERE answer_id = 1027;
INSERT INTO dialog_question_redirects (question_id, position, expression, target_question_id) VALUES
    (1360, 0, 'PO!2128', 1355),
    (1361, 0, 'PO!2128', 1357),
    (1362, 0, 'PO!2128', 1356);
UPDATE dialog_answer_effects SET effect = 'ASK_QUESTION', next_question_id = 1366 WHERE answer_id IN (1028, 1029, 1030);

-- L'écureuil clairvoyant ne parle qu'à qui a appris sa langue dans le livre que vend la bibliothèque d'Amakna. Une
-- noisette rend clairvoyant jusqu'au prochain combat ; tout le reste le déçoit.
INSERT INTO npc_sales (npc_template_id, position, item_template_id) VALUES (127, 0, 2173);
INSERT INTO dialog_answer_conditions (answer_id, expression) VALUES
    (1038, 'PO=2173'),
    (1039, 'PO=394'),
    (1040, 'PO=361'),
    (1041, 'PO=1974'),
    (1042, 'PO=290'),
    (1043, 'PO=310'),
    (1045, 'PO=362'),
    (1046, 'PO=386'),
    (1047, 'PO=365'),
    (1048, 'PO=539');
INSERT INTO dialog_answer_costs (answer_id, kamas, unless_owned_item_id, refused_question_id) VALUES
    (1039, 0, 2128, 1385),
    (1040, 0, NULL, NULL),
    (1041, 0, NULL, NULL),
    (1042, 0, NULL, NULL),
    (1043, 0, NULL, NULL),
    (1045, 0, NULL, NULL),
    (1046, 0, NULL, NULL),
    (1047, 0, NULL, NULL),
    (1048, 0, NULL, NULL);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed) VALUES
    (1039, 394, 1, 1),
    (1040, 361, 1, 1),
    (1041, 1974, 1, 1),
    (1042, 290, 1, 1),
    (1043, 310, 1, 1),
    (1045, 362, 1, 1),
    (1046, 386, 1, 1),
    (1047, 365, 1, 1),
    (1048, 539, 1, 1);
INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity) VALUES (1039, 0, 2128, 1);
UPDATE dialog_answer_effects SET effect = 'ASK_QUESTION', next_question_id = 1381 WHERE answer_id = 1038;
UPDATE dialog_answer_effects SET effect = 'ASK_QUESTION', next_question_id = 1384 WHERE answer_id = 1039;
UPDATE dialog_answer_effects SET effect = 'ASK_QUESTION', next_question_id = 1385
WHERE answer_id IN (1040, 1041, 1042, 1043, 1045, 1046, 1047, 1048);

-- Le bisou de Don Rouann. Sa « foi », une bague de quête, dit où en est le joueur : 1655 il cherche une pince de crabe,
-- 1653 il a appris le courage, 1654 il doit revenir entre minuit et une heure. Après une mauvaise réponse, la suite des
-- questions mène toujours à l'échec, et l'épreuve se repasse.
UPDATE dialog_answer_rewards SET item_template_id = 1655 WHERE answer_id = 619;
INSERT INTO dialog_question_redirects (question_id, position, expression, target_question_id, hour) VALUES
    (681, 0, 'PO=1654', 696, 0),
    (681, 1, 'PO=1654', 695, NULL),
    (681, 2, 'PO=1653', 685, NULL),
    (681, 3, 'PO=1655', 684, NULL);
INSERT INTO dialog_answer_conditions (answer_id, expression) VALUES (621, 'PO=379');
INSERT INTO dialog_answer_costs (answer_id, kamas) VALUES (621, 0), (648, 0);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed) VALUES
    (621, 379, 1, 1),
    (621, 1655, 1, 1),
    (648, 1653, 1, 1);
INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity) VALUES
    (621, 0, 1653, 1),
    (648, 0, 1654, 1);

INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (1360, 0, 1028),
    (1361, 0, 1030),
    (1362, 0, 1029),
    (1381, 0, 1039),
    (1381, 1, 1040),
    (1381, 2, 1041),
    (1381, 3, 1042),
    (1381, 4, 1043),
    (1381, 5, 1045),
    (1381, 6, 1046),
    (1381, 7, 1047),
    (1381, 8, 1048),
    (684, 0, 621),
    (685, 0, 622),
    (686, 0, 623),
    (686, 1, 624),
    (686, 2, 625),
    (686, 3, 626),
    (686, 4, 627),
    (686, 5, 628),
    (687, 0, 629),
    (687, 1, 631),
    (687, 2, 632),
    (687, 3, 633),
    (687, 4, 634),
    (688, 0, 639),
    (688, 1, 640),
    (688, 2, 641),
    (688, 3, 642),
    (688, 4, 643),
    (689, 0, 635),
    (689, 1, 644),
    (689, 2, 645),
    (689, 3, 646),
    (689, 4, 647),
    (689, 5, 648),
    (691, 0, 649),
    (691, 1, 644),
    (691, 2, 645),
    (691, 3, 646),
    (691, 4, 647),
    (692, 0, 637),
    (1380, 1, 1038);

DELETE FROM dialog_answer_effects WHERE answer_id IN (621, 622, 623, 624, 625, 626, 627, 628, 629, 631, 632, 633, 634, 635, 637, 639, 640, 641, 642, 643, 644, 645, 646, 647, 648, 649);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id) VALUES
    (621, 0, 'ASK_QUESTION', 685),
    (622, 0, 'ASK_QUESTION', 686),
    (623, 0, 'ASK_QUESTION', 688),
    (624, 0, 'ASK_QUESTION', 688),
    (625, 0, 'ASK_QUESTION', 688),
    (626, 0, 'ASK_QUESTION', 688),
    (627, 0, 'ASK_QUESTION', 688),
    (628, 0, 'ASK_QUESTION', 687),
    (629, 0, 'ASK_QUESTION', 691),
    (631, 0, 'ASK_QUESTION', 691),
    (632, 0, 'ASK_QUESTION', 691),
    (633, 0, 'ASK_QUESTION', 691),
    (634, 0, 'ASK_QUESTION', 689),
    (635, 0, 'ASK_QUESTION', 692),
    (637, 0, 'ASK_QUESTION', 686),
    (639, 0, 'ASK_QUESTION', 691),
    (640, 0, 'ASK_QUESTION', 691),
    (641, 0, 'ASK_QUESTION', 691),
    (642, 0, 'ASK_QUESTION', 691),
    (643, 0, 'ASK_QUESTION', 691),
    (644, 0, 'ASK_QUESTION', 692),
    (645, 0, 'ASK_QUESTION', 692),
    (646, 0, 'ASK_QUESTION', 692),
    (647, 0, 'ASK_QUESTION', 692),
    (648, 0, 'ASK_QUESTION', 694),
    (649, 0, 'ASK_QUESTION', 692);
