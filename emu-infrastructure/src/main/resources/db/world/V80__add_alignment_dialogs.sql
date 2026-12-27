-- Alignements (EMU129-11) : les recruteurs de Bonta et de Brâkmar, et Morrie Gane qui rend leur neutralité aux déserteurs.
-- Une réponse peut ne s'adresser qu'à certains personnages, une question peut en remplacer une autre pour eux, et une
-- réponse peut faire rejoindre un camp. Les conditions s'écrivent comme celles des objets.
CREATE TABLE dialog_answer_conditions (
    answer_id  INTEGER      NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    expression VARCHAR(500) NOT NULL
);

CREATE TABLE dialog_question_redirects (
    question_id        INTEGER      NOT NULL REFERENCES dialog_questions (id),
    position           INTEGER      NOT NULL CHECK (position >= 0),
    expression         VARCHAR(500) NOT NULL,
    target_question_id INTEGER      NOT NULL REFERENCES dialog_questions (id),
    PRIMARY KEY (question_id, position)
);

CREATE TABLE dialog_answer_alignments (
    answer_id INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    alignment INTEGER NOT NULL CHECK (alignment BETWEEN 0 AND 3)
);

-- Oto Mustam, recruteur de Brâkmar, manquait.
INSERT INTO npc_templates (id, name, gfx_id, scale_x, scale_y, gender, greeting_question_id) VALUES
    (183, 'Oto Mustam', 1206, 100, 100, 0, 811);
INSERT INTO npc_placements (map_id, cell_id, template_id, orientation) VALUES
    (6167, 169, 183, 3);

-- Dix armes de boisaille ouvrent les portes de la milice à un neutre.
INSERT INTO dialog_answer_costs (answer_id) VALUES
    (664),
    (728);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed) VALUES
    (664, 42, 10, 1),
    (728, 95, 10, 1);
INSERT INTO dialog_answer_alignments (answer_id, alignment) VALUES
    (664, 1),
    (728, 2);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id) VALUES
    (664, 0, 'ASK_QUESTION', 920),
    (728, 0, 'ASK_QUESTION', 1031);

-- Morrie Gane : redevenir neutre se paie selon son grade, et changer pour la cité qui manque de citoyens est gratuit ;
-- pas plus d'un changement en quatorze jours.
INSERT INTO dialog_questions (id, text) VALUES
    (5516, 'Bonjour, tu es sans doute au courant que les batailles entre les cités rivales sont de plus en plus fréquentes. Pour cette raison, de nombreux soldats se lassent de ces combats incessants et désertent à la première occasion, vivant alors comme des fugitifs. 
Notre bon roi Allister a pitié de ces gens et leur offre une seconde chance ici, sur le territoire d''Amakna. Du coup je peux rédiger des documents officiels attestant de la neutralité des gens qui viennent me voir et en font la demande.'),
    (5522, 'Je suis désolée mais ton précédent dossier a été validé il y a moins de deux semaines. Les services administratifs d''Amakna refusent automatiquement toutes les nouvelles demandes de changement de situation dont la dernière remonte à moins de quatorze jours. 
Patiente un peu et reviens me voir plus tard.'),
    (5525, 'Merci, grâce à toi je vais pouvoir agrandir ma propriété à Bonta. Bonne chance pour la suite.'),
    (5526, 'Merci, grâce à toi mon compte bancaire à Brâkmar va déborder. Bon courage pour la suite.');
UPDATE npc_templates SET greeting_question_id = 5516 WHERE id = 1041;
INSERT INTO dialog_question_redirects (question_id, position, expression, target_question_id) VALUES
    (5516, 0, 'Ps=2&PS=0', 5517),
    (5516, 1, 'Ps=2&PS=1', 5518),
    (5516, 2, 'Ps=1&PS=0', 5519),
    (5516, 3, 'Ps=1&PS=1', 5520),
    (5521, 0, 'AD<14', 5522);
DELETE FROM dialog_answer_effects WHERE answer_id = 4628;
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id) VALUES
    (4628, 0, 'ASK_QUESTION', 5521),
    (4639, 0, 'ASK_QUESTION', 5525),
    (4641, 0, 'ASK_QUESTION', 5526),
    (4653, 0, 'ASK_QUESTION', 5528),
    (4643, 0, 'ASK_QUESTION', 5527),
    (4644, 0, 'ASK_QUESTION', 5527),
    (4645, 0, 'ASK_QUESTION', 5527),
    (4646, 0, 'ASK_QUESTION', 5527),
    (4647, 0, 'ASK_QUESTION', 5527),
    (4648, 0, 'ASK_QUESTION', 5527),
    (4649, 0, 'ASK_QUESTION', 5527),
    (4650, 0, 'ASK_QUESTION', 5527),
    (4651, 0, 'ASK_QUESTION', 5527),
    (4652, 0, 'ASK_QUESTION', 5527);
INSERT INTO dialog_answer_costs (answer_id, kamas) VALUES
    (4643, 500),
    (4644, 1000),
    (4645, 2000),
    (4646, 4000),
    (4647, 8000),
    (4648, 16000),
    (4649, 32000),
    (4650, 64000),
    (4651, 128000),
    (4652, 256000);
-- AG : grade, même ailes rangées ; AD : jours depuis le dernier changement de camp ; AM : cité minoritaire.
INSERT INTO dialog_answer_conditions (answer_id, expression) VALUES
    (664, 'Ps=0'),
    (728, 'Ps=0'),
    (4637, 'Ps=2&AM=1'),
    (4638, 'Ps=1&AM=2'),
    (4643, 'AG=1'),
    (4644, 'AG=2'),
    (4645, 'AG=3'),
    (4646, 'AG=4'),
    (4647, 'AG=5'),
    (4648, 'AG=6'),
    (4649, 'AG=7'),
    (4650, 'AG=8'),
    (4651, 'AG=9'),
    (4652, 'AG=10');
INSERT INTO dialog_answer_alignments (answer_id, alignment) VALUES
    (4639, 1),
    (4641, 2),
    (4655, 0);
-- Le registre se signe une seule fois : les deux autres réponses menaient à la même signature.
DELETE FROM dialog_question_answers WHERE question_id = 5528 AND answer_id IN (4656, 4657);
