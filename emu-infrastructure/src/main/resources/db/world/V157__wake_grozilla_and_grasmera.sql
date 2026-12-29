-- Grozilla et Grasmera (EMU129-317). Monstres, butins et dialogues viennent du Retro 1.50 ; le déroulement, des récits de joueurs :
-- les Krokilles se trouvent sur la presqu'île, dans les souterrains et dans le sanctuaire des Dragoeufs, et les dragons
-- s'éveillent quand il n'en reste plus. Choisi, faute de source : le nombre de Krokilles, la force des dragons et la case de Syn Jorge.

-- Les œufs semés pendant un événement, par sous-zone : un au plus par carte.
CREATE TABLE event_clutches (
    event       VARCHAR(20) NOT NULL,
    sub_area_id INTEGER     NOT NULL REFERENCES sub_areas (id),
    egg_id      INTEGER     NOT NULL REFERENCES monsters (id),
    eggs        INTEGER     NOT NULL CHECK (eggs > 0),
    PRIMARY KEY (event, sub_area_id)
);
-- Les monstres qui s'éveillent ensemble quand le dernier œuf est détruit.
CREATE TABLE event_sleepers (
    event       VARCHAR(20) NOT NULL,
    position    INTEGER     NOT NULL CHECK (position >= 0),
    monster_id  INTEGER     NOT NULL REFERENCES monsters (id),
    sub_area_id INTEGER     NOT NULL REFERENCES sub_areas (id),
    PRIMARY KEY (event, position)
);
INSERT INTO event_clutches (event, sub_area_id, egg_id, eggs) VALUES
    ('GROZILLA', 23, 2795, 3),
    ('GROZILLA', 314, 2795, 3),
    ('GROZILLA', 316, 2795, 3);
INSERT INTO event_sleepers (event, position, monster_id, sub_area_id) VALUES
    ('GROZILLA', 0, 2800, 23),
    ('GROZILLA', 1, 2801, 23);

-- Chaque vainqueur emporte son éclat ou sa canine.
INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight) VALUES
    (2795, 10900, 100, 0, 0),
    (2795, 11621, 0.05, 0, 1),
    (2800, 10901, 100, 0, 0),
    (2800, 11621, 1, 0, 1);

-- Le bouclier polykrome donne le titre « Prédateur de la Presqu'île ».
INSERT INTO item_template_effects (template_id, position, effect_id, min_value, max_value) VALUES
    (11621, 0, 724, 104, 104);
INSERT INTO gear_titles (item_template_id, title_id) VALUES
    (11621, 104);

-- Syn Jorge, au village des Dragoeufs, raconte les dragons et reprend l'éclat et la canine.
INSERT INTO dialog_questions (id, text) VALUES
    (7614, 'Toi, qui ose fouler le sol de ce qui fut jadis un village prospère, aujourd''hui détruit par la folie des hommes, tu arrives trop tard.'),
    (7615, 'Tu n''es donc pas au courant ? Les deux terribles dragons Grozilla et Grasmera ont été défaits. 
Tu ignores sans doute de quoi je parle, je vais donc t''en dire un peu plus à leur sujet.'),
    (7616, 'Il y a très longtemps, avant même la création de l''Horologe de Xélor, la dragonne Crocabulia a déplu à son maître, le dieu Osamodas. Dans une ultime chance de se racheter, Crocabulia accepta de veiller sur une nouvelle race, jeune et fragile, de dragons. 
Afin de s''assurer qu''elle mène à bien sa mission, le dieu enferma les redoutables Grozilla et Grasmera sous le Sanctuaire. 
Leur premier éveil, causé par la folie des hommes, fut terrible et marqua la fin du village primordial d''Amakna. Après ce massacre, ils retournèrent dans les entrailles de la terre, sous le Sanctuaire. On n''entendit plus parler d''eux que dans les légendes.'),
    (7617, 'Evidemment, et c''est pour cette raison que je te dis que tu arrives trop tard. 
Des oeufs de dragoeufs étranges, surnommés "krokilles", sont apparus un peu partout sur la presqu''île et dans les sous-terrains lors du mois de Novamaire de l''an 639. De nombreux aventuriers et autres apprentis chasseurs de dragoeufs se sont mis à les chercher pour en faire des omelettes. il faut dire que ces omelettes se vendaient à prix d''or lors des banquets du roi Allister. 
Lorsque la dernière krokille a été détruite, Grozilla et Grasmera sont sortis de leur torpeur pour se venger de cette destruction irraisonnée.'),
    (7618, 'Ensuite ? Des braves, mais aussi beaucoup d''idiots, se sont mesurés aux deux monstres, sans succès.
Il a fallu attendre le 24 Novamaire 639 pour que des combattants, mandés par Shika Ingalsse en personne, parviennent à défaire les dragons une première fois.
Comme Grozilla et Grasmera ne s''avouaient pas vaincus aussi facilement, des aventuriers de tous les horizons sont venus en renfort.'),
    (7619, 'Montre-moi ce que tu as là. 
Mais, c''est un morceau de krokille ! 
Si tu le souhaites, je peux te l''échanger contre une amulette magique, mais pas n''importe laquelle. C''est une amulette qui te permet d''être ici sans être là tout en montrant à tout le monde que tu y étais.'),
    (7620, 'Mais... la gigantesque canine que tu possèdes provient de la mâchoire d''un des deux dragons, n''est-ce pas ? 
Elle est énorme ! Je n''en avais jamais vu de si grosse. Tu dois faire des envieux... 
Si tu le souhaites, je peux te l''échanger contre un bouclier façonné à partir d''une des écailles de Grozilla. Ainsi, tout le monde connaîtra tes hauts faits d''armes.');
UPDATE npc_templates SET greeting_question_id = 7614 WHERE id = 1234;
INSERT INTO npc_placements (map_id, cell_id, template_id, orientation) VALUES
    (7858, 284, 1234, 1);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (7614, 0, 7621),
    (7614, 1, 7625),
    (7614, 2, 7627),
    (7615, 0, 7622),
    (7616, 0, 7623),
    (7617, 0, 7624),
    (7619, 0, 7626),
    (7620, 0, 7628);
DELETE FROM dialog_answer_effects WHERE answer_id IN (7621, 7622, 7623, 7624, 7625, 7627);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id) VALUES
    (7621, 0, 'ASK_QUESTION', 7615),
    (7622, 0, 'ASK_QUESTION', 7616),
    (7623, 0, 'ASK_QUESTION', 7617),
    (7624, 0, 'ASK_QUESTION', 7618),
    (7625, 0, 'ASK_QUESTION', 7619),
    (7627, 0, 'ASK_QUESTION', 7620);
INSERT INTO dialog_answer_conditions (answer_id, expression) VALUES
    (7625, 'PO=10900'),
    (7627, 'PO=10901');
INSERT INTO dialog_answer_costs (answer_id) VALUES
    (7626),
    (7628);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed) VALUES
    (7626, 10900, 1, 1),
    (7628, 10901, 1, 1);
INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity) VALUES
    (7626, 0, 10904, 1),
    (7628, 0, 10906, 1);
