-- Fin des donjons : la clef est exigée à l'entrée, les gardiens parlent selon la carte où ils se tiennent, chaque
-- dernière salle a sa sortie et ses récompenses. Données reprises des scripts publiés par le projet StarLoco
-- (github.com/StarLoco/StarLoco-Game), textes du client.
-- 
-- Question d'un PNJ sur une carte précise, au lieu de son accueil habituel : le même gardien se tient à l'entrée et à la
-- sortie de son donjon.
CREATE TABLE npc_map_greetings (
    map_id          INTEGER NOT NULL REFERENCES maps (id),
    npc_template_id INTEGER NOT NULL REFERENCES npc_templates (id),
    question_id     INTEGER NOT NULL REFERENCES dialog_questions (id),
    PRIMARY KEY (map_id, npc_template_id)
);

-- Passage : réponse qui n'est proposée que sur cette carte, à celui qui a la clef, et qui le fait passer ailleurs.
-- FREE : sans clef ; KEY : la clef, gardée ; KEYRING : la clef du trousseau ; KEYRING_OR_KEY : celle du trousseau, sinon la
-- clef ; SHOWN : l'une ou l'autre, seulement montrée.
CREATE TABLE dialog_passages (
    map_id         INTEGER     NOT NULL REFERENCES maps (id),
    question_id    INTEGER     NOT NULL REFERENCES dialog_questions (id),
    position       INTEGER     NOT NULL CHECK (position >= 0),
    answer_id      INTEGER     NOT NULL REFERENCES dialog_answers (id),
    toll           VARCHAR(20) NOT NULL CHECK (toll IN ('FREE', 'KEY', 'KEYRING', 'KEYRING_OR_KEY', 'SHOWN')),
    key_item_id    INTEGER REFERENCES item_templates (id),
    target_map_id  INTEGER     NOT NULL REFERENCES maps (id),
    target_cell_id INTEGER     NOT NULL,
    PRIMARY KEY (map_id, question_id, answer_id),
    CHECK ((toll = 'FREE' AND key_item_id IS NULL) OR (toll <> 'FREE' AND key_item_id IS NOT NULL))
);

-- Autres objets à avoir sur soi pour ce passage ; consumed : 1 si le gardien les garde.
CREATE TABLE dialog_passage_items (
    map_id           INTEGER NOT NULL,
    question_id      INTEGER NOT NULL,
    answer_id        INTEGER NOT NULL,
    item_template_id INTEGER NOT NULL REFERENCES item_templates (id),
    quantity         INTEGER NOT NULL CHECK (quantity > 0),
    consumed         INTEGER NOT NULL CHECK (consumed IN (0, 1)),
    PRIMARY KEY (map_id, question_id, answer_id, item_template_id),
    FOREIGN KEY (map_id, question_id, answer_id) REFERENCES dialog_passages (map_id, question_id, answer_id)
);

-- Sort appris en choisissant cette réponse.
CREATE TABLE dialog_answer_spells (
    answer_id INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    spell_id  INTEGER NOT NULL REFERENCES spells (id)
);

-- Questions et réponses du client qui manquaient.
INSERT INTO dialog_questions (id, text) VALUES
(500, 'Tu chewches la sowtie ? 
Je peux te telepowter ailleuws si tu veux...'),
(588, 'Ohohoh, vous n''avez pas l''air d''être un Kanniboul, mais vous semblez être un grand guerrier et j''apprécie ça ! En guise de remerciement pour m''avoir tant amusé, je vous montre ma technique secrète du lancer de marteau, et je vous autorise à l''utiliser en mon nom. Je vous demanderai ensuite de partir en vitesse du village...'),
(2943, 'J''ai perdu mon petit familier dans cette caverne obscure et je n''ose pas aller le chercher moi-même. Nombreux sont ceux qui ont essayé d''aller le chercher, mais tous ceux qui y sont allés avec un groupe de moins de sept aventuriers n''en sont jamais revenus. Etes-vous certain de vouloir rentrer dans cette caverne ?'),
(3119, 'N''avance pas d''un pas #1. 
Tu n''es qu''un misérable aventurier, et ta misérable existence va prendre fin ici ! 
Mais... Comment as-tu fait pour venir jusqu''ici ? Tu as réussi à vaincre les autres Koalaks ? 
Bon, en fait, tu es le bienvenu ici... j''apprécie les aventuriers téméraires comme toi ! 
Mes maîtresses m''ont demandé de garder l''entrée de cette caverne, le Koulosse y est enfermé, et seuls les aventuriers qui disposent d''une clef ont le droit de rentrer. As-tu une clef pour y rentrer ?'),
(3120, 'Mes maîtresses ont enfermé le Koulosse dans sa propre caverne pour  qu''elles puissent contrôler la montagne des Koalaks. Pour éviter qu''un aventurier tente de venir délivrer le Koulosse, nous enfermons dans cette caverne, les Koalaks les plus agressifs et les plus fous. Le Koulosse est une créature tranquille, mais on raconte qu''il est devenu un peu fou, depuis que le grand Skeunk lui aurait volé son Dofus. Un Dofus, vous y croyez vraiment ? En tout cas, je ne suis pas ici pour discuter, je dois servir mes maîtresses et garder cette entrée ! 
'),
(3139, 'Mais que fait un être aussi abject que vous dans le repaire de notre grand maître, le vénérable Skeunk ? 
Vous ne comptez tout de même pas franchir cette porte ? 
Seuls les aventuriers qui reçoivent la permission des quatre soeurs disciples de Skeunk, ont le droit de franchir cette porte.'),
(3140, 'Rosal t''aurait-il fait manger des fleurs hallucinogènes sombre idiot ? 
Comment veux-tu que je sache comment tu pourrais obtenir une permission, puisqu''à chaque fois qu''un hurluberlu dans ton genre me pose la question, je lui demande d''aller demander une permission à chacune des quatre soeurs, et ils ne reviennent jamais. Tous des pleutres.'),
(3141, 'Je pense que si les quatre soeurs acceptent de vous prêter leur broche, c''est qu''elles vous font confiance et que vous méritez de franchir cette porte ! Allez donc leur emprunter leurs broches et revenez me voir si vous en avez le courage !'),
(3231, 'J''ai regardé comment tu te bats, et franchement, je suis impressionné.
Je ne plaisante pas, tu ne ressembles à rien, tu t''habilles mal, tu as un horrible accent... Tu me fais penser à ces ploucs qui viennent du sud ! Heureusement, tu sais te battre, ça compense beaucoup de choses...
Bon je suppose que tu veux que je te sorte d''ici ?'),
(3275, 'Bravo, tu viens de vaincre l''Abraknyde Ancestral alors qu''il était à peine réveillé. Je suis certain que tu t''en vanteras dans tout Amakna dès ce soir... Heureusement, la malédiction de la forêt des Abraknydes semble t''avoir épargné. Je n''aurai pas à te subir plus longtemps !'),
(3277, 'Cette somptueuse clef peut t''amener directement là où se cache le Chêne Mou, ou presque, il te faudra peut-être éliminer quelques indésirables entre temps. Es-tu certain de vouloir y aller ?'),
(3278, 'Je suis subjuguée, tu viens de vaincre le Chêne Mou, cette créature mythique, cet arbre vivant qui a traversé les tempêtes sans se déraciner, et les automnes sans perdre ses feuilles. 
Comment un misérable petit mortel impuissant comme toi a pu terrasser une créature aussi imposante et puissante ? 
La nature est décidément pleine de surprises. 
'),
(3422, 'Comment as-tu fait pour vaincre ce rat ? Je te conseille d''aller sur l''île de Pandala et de parfaire tes techniques de Pandawushu, ton potentiel semble tout simplement incroyable. 
 
Suis-moi, je vais te faire sortir de ce trou à rats !'),
(4196, 'Tu as réussi à vaincre Gourlo le Terrible, je ne pense pas que ça suffise à lui faire abandonner mon navire, mais petit à petit je réussirai à reprendre ce qui m''appartient.'),
(4208, 'J''ai perdu mon pari, j''avais parié que tu perdrais ce combat au bout de quelques minutes. Vaincre le Kimbo sur son propre terrain, c''est une performance digne des plus grands héros de notre époque. Avec un peu de chance, tu pourrais affronter un Kralamour Géant ou un Dragon. Otomaï avait raison, les créatures sont comme nous, elles ont toutes un point faible et finissent par être remplacées, c''est une évolution naturelle et irrémédiable. 
Toi-même, tu finiras un jour dans l''estomac d''une créature plus forte que toi. Sa digestion risque d''être difficile, elle pourrait même s''étouffer en avalant tes chevilles ! Prends cette récompense, Otomai m''a dit un jour qu''elle était de grande valeur.'),
(5403, 'Allez chante avec moi ce refrain : "C''est mon ami, Bibi. Quel beau Bibiblop. Il est super gentil. Comme un bébé Blop. Quand j''ai besoin de lui. J''appelle Bibiblop. Si son Biblop fait Blop. Il fonce droit dans la vie...". 
Tu ne veux vraiment pas chanter avec moi ? 
Bon dans quelle salle veux-tu aller ?'),
(5410, 'Allez chante avec moi ce refrain : "Quand on appelle Bibi. Il est toujours là. En descendant la vie. Il fonce vers toi. Dans le vert des Plaines Rocheuses. Il nous fait tous rêver. A la chasse aux méchants. Il est toujours gagnant...". 
Mais tu ne sais pas chanter ? 
Bon que veux-tu faire désormais ? Sortir de ce donjon ? Si tu as la clef de l''antre du Blop Multicolore Royal, je peux t''y amener. 
 
 
');

INSERT INTO dialog_answers (id, text) VALUES
(396, 'Prendre sa cape'),
(415, 'Accepter'),
(494, 'Continuer...'),
(495, 'Accepter la proposition'),
(2743, 'Demander plus d''informations'),
(2763, 'Demander comment obtenir une permission'),
(2764, 'Insister'),
(2765, 'Franchir la porte'),
(2767, 'Donner la clef, les broches et partir'),
(2810, 'Prendre le compagnon et sortir'),
(2839, 'Sortir de ce labyrinthe'),
(2841, 'Affronter le Minotot'),
(2855, 'Sortir'),
(2929, 'Sortir du donjon'),
(2931, 'Donner la clef et rentrer'),
(2932, 'Sortir du donjon'),
(3033, 'Sortir'),
(3359, 'Je ne souhaite pas aller plus loin, je veux sortir.'),
(3361, 'A l''auberge.'),
(3581, 'Revenir avec la clef et les broches'),
(3669, 'Prendre les cadeaux et sortir du donjon'),
(3670, 'Continuer la discussion'),
(3671, 'Continuer la discussion'),
(3672, 'Continuer la discussion'),
(3674, 'Prendre les objets et sortir'),
(3675, 'Continuer la discussion'),
(3676, 'Continuer la discussion'),
(3677, 'Continuer la discussion'),
(3679, 'Prendre les objets et sortir'),
(3681, 'Continuer la discussion'),
(3684, 'Continuer la discussion'),
(3685, 'Montrer la clef'),
(4532, 'Choisir la salle du Blop Coco Royal'),
(4533, 'Choisir la salle du Blop Griotte Royal'),
(4534, 'Choisir la salle du Blop Indigo Royal'),
(4535, 'Choisir la salle du Blop Reinette Royal'),
(4540, 'Sortir du donjon'),
(6603, 'Utiliser le trousseau de clefs.'),
(6604, 'Utiliser le trousseau de clefs.'),
(6606, 'Utiliser le trousseau de clefs.'),
(6607, 'Utiliser le trousseau de clefs.'),
(6616, 'Utiliser le trousseau de clefs.'),
(6618, 'Utiliser le trousseau de clefs.'),
(6619, 'Utiliser le trousseau de clefs.'),
(6620, 'Utiliser le trousseau de clefs.'),
(6623, 'Utiliser le trousseau de clefs.'),
(6624, 'Utiliser le trousseau de clefs.'),
(6629, 'Utiliser le trousseau de clefs et nettoyer avec une petite équipe.'),
(6630, 'Utiliser le trousseau de clefs et nettoyer avec une grande équipe.'),
(6634, 'Donner la clef et entrer.'),
(6639, 'Utiliser le trousseau de clefs.');

INSERT INTO dialog_question_parameters (question_id, position, parameter) VALUES
(3119, 0, 'PLAYER_NAME');

-- Gardiens absents de certaines cartes, et accueils propres à une carte.
INSERT INTO npc_placements (map_id, cell_id, template_id, orientation) VALUES
(9877, 151, 783, 7),
(8721, 240, 797, 1),
(10235, 110, 797, 1),
(9126, 151, 797, 1),
(10150, 268, 818, 3),
(10722, 301, 941, 3),
(11069, 253, 942, 7),
(11518, 312, 946, 3),
(10213, 64, 799, 3);

INSERT INTO npc_map_greetings (map_id, npc_template_id, question_id) VALUES
(1795, 149, 500),
(1842, 160, 588),
(8467, 709, 2943),
(8721, 797, 3276),
(8905, 754, 3119),
(8973, 759, 3139),
(9126, 797, 3278),
(9590, 774, 3182),
(9604, 774, 3181),
(9877, 783, 3210),
(9989, 784, 3231),
(10150, 818, 3422),
(10165, 798, 3290),
(10235, 797, 3275),
(10352, 886, 3823),
(10359, 886, 3828),
(10509, 943, 4197),
(10722, 941, 4190),
(11069, 942, 4196),
(11260, 945, 4203),
(11518, 946, 4208),
(11886, 1034, 5403),
(11891, 1034, 5410);

-- Entrées et sorties : elles remplacent les réponses qui laissaient passer sans clef.
DELETE FROM dialog_question_answers WHERE question_id = 470 AND answer_id IN (394, 395);
DELETE FROM dialog_question_answers WHERE question_id = 589 AND answer_id IN (3758);
DELETE FROM dialog_question_answers WHERE question_id = 660 AND answer_id IN (564);
DELETE FROM dialog_question_answers WHERE question_id = 674 AND answer_id IN (599);
DELETE FROM dialog_question_answers WHERE question_id = 675 AND answer_id IN (601, 602);
DELETE FROM dialog_question_answers WHERE question_id = 2888 AND answer_id IN (2528);
DELETE FROM dialog_question_answers WHERE question_id = 2938 AND answer_id IN (2575);
DELETE FROM dialog_question_answers WHERE question_id = 2940 AND answer_id IN (2576);
DELETE FROM dialog_question_answers WHERE question_id = 2941 AND answer_id IN (2577, 2579);
DELETE FROM dialog_question_answers WHERE question_id = 2942 AND answer_id IN (2578);
DELETE FROM dialog_question_answers WHERE question_id = 2944 AND answer_id IN (2580);
DELETE FROM dialog_question_answers WHERE question_id = 2945 AND answer_id IN (6640);
DELETE FROM dialog_question_answers WHERE question_id = 3118 AND answer_id IN (2741);
DELETE FROM dialog_question_answers WHERE question_id = 3126 AND answer_id IN (2749, 2750, 2751, 2752);
DELETE FROM dialog_question_answers WHERE question_id = 3138 AND answer_id IN (2762);
DELETE FROM dialog_question_answers WHERE question_id = 3144 AND answer_id IN (358, 6628);
DELETE FROM dialog_question_answers WHERE question_id = 3161 AND answer_id IN (2742);
DELETE FROM dialog_question_answers WHERE question_id = 3162 AND answer_id IN (2781);
DELETE FROM dialog_question_answers WHERE question_id = 3163 AND answer_id IN (2781);
DELETE FROM dialog_question_answers WHERE question_id = 3172 AND answer_id IN (2794);
DELETE FROM dialog_question_answers WHERE question_id = 3175 AND answer_id IN (2797);
DELETE FROM dialog_question_answers WHERE question_id = 3176 AND answer_id IN (2798, 2799, 2800);
DELETE FROM dialog_question_answers WHERE question_id = 3177 AND answer_id IN (2801);
DELETE FROM dialog_question_answers WHERE question_id = 3178 AND answer_id IN (2802);
DELETE FROM dialog_question_answers WHERE question_id = 3179 AND answer_id IN (2944, 2947, 6602);
DELETE FROM dialog_question_answers WHERE question_id = 3200 AND answer_id IN (2829);
DELETE FROM dialog_question_answers WHERE question_id = 3204 AND answer_id IN (284, 2844);
DELETE FROM dialog_question_answers WHERE question_id = 3210 AND answer_id IN (2840, 6625);
DELETE FROM dialog_question_answers WHERE question_id = 3216 AND answer_id IN (2847, 2852, 3686);
DELETE FROM dialog_question_answers WHERE question_id = 3236 AND answer_id IN (2876);
DELETE FROM dialog_question_answers WHERE question_id = 3272 AND answer_id IN (2927, 6605);
DELETE FROM dialog_question_answers WHERE question_id = 3276 AND answer_id IN (2930);
DELETE FROM dialog_question_answers WHERE question_id = 3281 AND answer_id IN (2576, 2944, 4598);
DELETE FROM dialog_question_answers WHERE question_id = 3292 AND answer_id IN (2801, 2803, 2962);
DELETE FROM dialog_question_answers WHERE question_id = 3294 AND answer_id IN (2950, 2963);
DELETE FROM dialog_question_answers WHERE question_id = 3415 AND answer_id IN (3032);
DELETE FROM dialog_question_answers WHERE question_id = 3828 AND answer_id IN (3358);
DELETE FROM dialog_question_answers WHERE question_id = 3829 AND answer_id IN (336, 3358, 3360);
DELETE FROM dialog_question_answers WHERE question_id = 4191 AND answer_id IN (366);
DELETE FROM dialog_question_answers WHERE question_id = 4192 AND answer_id IN (3673);
DELETE FROM dialog_question_answers WHERE question_id = 4201 AND answer_id IN (3644, 3678);
DELETE FROM dialog_question_answers WHERE question_id = 4205 AND answer_id IN (3682, 3683);
DELETE FROM dialog_question_answers WHERE question_id = 5402 AND answer_id IN (4531, 4544, 4580);
DELETE FROM dialog_question_answers WHERE question_id = 5471 AND answer_id IN (766, 4580, 6622);
DELETE FROM dialog_question_answers WHERE question_id = 7069 AND answer_id IN (6632);
DELETE FROM dialog_question_answers WHERE question_id = 7071 AND answer_id IN (6636);
DELETE FROM dialog_question_answers WHERE question_id = 7072 AND answer_id IN (6638);

INSERT INTO dialog_passages (map_id, question_id, position, answer_id, toll, key_item_id, target_map_id, target_cell_id) VALUES
(1856, 660, 0, 564, 'KEY', 1568, 2073, 409),
(1856, 660, 1, 6602, 'KEYRING', 1568, 2073, 409),
(1130, 7069, 0, 6632, 'KEY', 1569, 2085, 408),
(1130, 7069, 1, 6602, 'KEYRING', 1569, 2085, 408),
(2109, 7070, 0, 6632, 'KEY', 1570, 2110, 118),
(2109, 7070, 1, 6602, 'KEYRING', 1570, 2110, 118),
(4786, 7071, 0, 6636, 'KEY', 6884, 7530, 385),
(4786, 7071, 1, 6602, 'KEYRING', 6884, 7530, 385),
(8167, 2940, 0, 2576, 'KEY', 7309, 8282, 444),
(8167, 2940, 1, 6603, 'KEYRING', 7309, 8282, 444),
(8244, 7072, 0, 6638, 'KEY', 7310, 8289, 317),
(8244, 7072, 1, 6639, 'KEYRING', 7310, 8289, 317),
(8236, 2941, 0, 2577, 'KEY', 7311, 8502, 388),
(8236, 2941, 1, 6604, 'KEYRING', 7311, 8502, 388),
(8467, 2943, 0, 2579, 'KEYRING_OR_KEY', 7312, 8279, 408),
(9127, 3272, 0, 2927, 'KEY', 7557, 8713, 292),
(9127, 3272, 1, 6605, 'KEYRING', 7557, 8713, 292),
(8721, 3277, 0, 2931, 'KEY', 8436, 8714, 112),
(8721, 3277, 1, 6606, 'KEYRING', 8436, 8714, 112),
(8905, 3119, 0, 2742, 'KEY', 7908, 8950, 408),
(8905, 3119, 1, 6607, 'KEYRING', 7908, 8950, 408),
(1384, 3175, 0, 2797, 'KEY', 7918, 9521, 451),
(1384, 3175, 1, 6602, 'KEYRING', 7918, 9521, 451),
(9538, 3204, 0, 2844, 'KEYRING_OR_KEY', 7924, 9880, 408),
(9877, 3210, 0, 2841, 'KEY', 8307, 9879, 437),
(9877, 3210, 1, 6625, 'KEYRING', 8307, 9879, 437),
(9877, 3210, 2, 2839, 'FREE', NULL, 9538, 186),
(2985, 3200, 0, 2829, 'KEY', 7926, 9589, 436),
(2985, 3200, 1, 6602, 'KEYRING', 7926, 9589, 436),
(749, 3163, 0, 2781, 'KEY', 7927, 9578, 384),
(749, 3163, 1, 6602, 'KEYRING', 7927, 9578, 384),
(9503, 3138, 0, 2762, 'SHOWN', 8073, 8969, 393),
(8973, 3139, 0, 2765, 'FREE', NULL, 8977, 448),
(8978, 3144, 0, 2767, 'KEY', 8073, 9503, 357),
(8978, 3144, 1, 6628, 'KEYRING', 8073, 9503, 357),
(8978, 3144, 2, 3581, 'FREE', NULL, 9503, 357),
(9470, 3172, 0, 2794, 'KEY', 8135, 9750, 351),
(9470, 3172, 1, 6602, 'KEYRING', 8135, 9750, 351),
(1298, 3179, 0, 2947, 'KEY', 8139, 9775, 436),
(1298, 3179, 1, 6602, 'KEYRING', 8139, 9775, 436),
(9527, 3176, 0, 2798, 'KEY', 8142, 9528, 462),
(9527, 3176, 1, 2799, 'KEY', 8142, 9529, 422),
(9527, 3176, 2, 6629, 'KEYRING', 8142, 9528, 462),
(9527, 3176, 3, 6630, 'KEYRING', 8142, 9529, 422),
(9527, 3176, 4, 2800, 'FREE', NULL, 9530, 90),
(7453, 3178, 0, 2802, 'KEY', 8143, 9768, 306),
(7453, 3178, 1, 6602, 'KEYRING', 8143, 9768, 306),
(9787, 3177, 0, 2801, 'KEY', 8156, 9645, 451),
(9787, 3177, 1, 6616, 'KEYRING', 8156, 9645, 451),
(9397, 3216, 0, 2847, 'KEYRING_OR_KEY', 8320, 8541, 336),
(9989, 3231, 0, 2855, 'FREE', NULL, 9397, 90),
(7858, 3236, 0, 2876, 'KEYRING_OR_KEY', 8342, 10098, 422),
(10155, 3281, 0, 2944, 'KEY', 8437, 10156, 247),
(10155, 3281, 1, 6602, 'KEYRING', 8437, 10156, 247),
(10165, 3290, 0, 4598, 'FREE', NULL, 10155, 209),
(6738, 3294, 0, 2950, 'KEY', 8438, 10194, 450),
(6738, 3294, 1, 6618, 'KEYRING', 8438, 10194, 450),
(10199, 3294, 0, 2963, 'FREE', NULL, 6738, 213),
(6536, 3292, 0, 2803, 'KEY', 8439, 10200, 276),
(6536, 3292, 1, 6619, 'KEYRING', 8439, 10200, 276),
(10213, 3292, 0, 2962, 'FREE', NULL, 6536, 273),
(9638, 3415, 0, 3032, 'KEY', 8476, 10141, 448),
(10150, 3422, 0, 3033, 'FREE', NULL, 9638, 132),
(10359, 3828, 0, 3358, 'KEYRING_OR_KEY', 8545, 10360, 364),
(10359, 3828, 1, 3359, 'FREE', NULL, 10335, 267),
(10364, 3829, 0, 3360, 'FREE', NULL, 10335, 267),
(10364, 3829, 1, 3361, 'FREE', NULL, 10354, 297),
(10722, 4190, 0, 6634, 'KEY', 8917, 10814, 436),
(10722, 4190, 1, 6620, 'KEYRING', 8917, 10814, 436),
(11234, 4191, 0, 3669, 'FREE', NULL, 10722, 329),
(11066, 4195, 0, 3673, 'KEYRING_OR_KEY', 8971, 11067, 245),
(11069, 4196, 0, 3679, 'FREE', NULL, 11066, 293),
(10509, 4200, 0, 3678, 'KEYRING_OR_KEY', 8975, 10807, 125),
(10813, 4201, 0, 3674, 'FREE', NULL, 10509, 311),
(11260, 4204, 0, 3682, 'KEYRING_OR_KEY', 8972, 11259, 432),
(11517, 4205, 0, 3683, 'FREE', NULL, 11260, 264),
(11136, 4207, 0, 3685, 'KEYRING_OR_KEY', 8977, 11108, 405),
(11518, 4208, 0, 3686, 'FREE', NULL, 11136, 280),
(11878, 5402, 0, 4531, 'KEY', 9248, 11879, 436),
(11878, 5402, 1, 6623, 'KEYRING', 9248, 11879, 436),
(11891, 5410, 0, 4544, 'KEY', 9254, 11892, 436),
(11891, 5410, 1, 6624, 'KEYRING', 9254, 11892, 436),
(11891, 5410, 2, 4540, 'FREE', NULL, 11878, 99),
(11886, 5403, 0, 4532, 'FREE', NULL, 11887, 463),
(11886, 5403, 1, 4533, 'FREE', NULL, 11888, 463),
(11886, 5403, 2, 4534, 'FREE', NULL, 11889, 463),
(11886, 5403, 3, 4535, 'FREE', NULL, 11890, 463),
(11927, 5471, 0, 4580, 'KEY', 9247, 11931, 436),
(11927, 5471, 1, 6622, 'KEYRING', 9247, 11931, 436),
(10235, 3275, 0, 2929, 'FREE', NULL, 9127, 236),
(9126, 3278, 0, 2932, 'FREE', NULL, 9127, 236),
(8351, 2888, 0, 2528, 'FREE', NULL, 8244, 138),
(8497, 2938, 0, 2575, 'FREE', NULL, 8167, 266),
(8317, 2942, 0, 2578, 'FREE', NULL, 8236, 370),
(8349, 2944, 0, 2580, 'FREE', NULL, 8467, 241),
(9716, 3118, 0, 2741, 'FREE', NULL, 9052, 268),
(9717, 3126, 0, 2749, 'FREE', NULL, 8785, 295),
(9717, 3126, 1, 2750, 'FREE', NULL, 8785, 295),
(9717, 3126, 2, 2751, 'FREE', NULL, 8785, 295),
(9717, 3126, 3, 2752, 'FREE', NULL, 8785, 295),
(9604, 3181, 0, 2810, 'FREE', NULL, 2985, 294),
(1780, 470, 0, 394, 'FREE', NULL, 167, 273),
(1780, 470, 1, 395, 'FREE', NULL, 167, 273),
(1780, 470, 2, 396, 'FREE', NULL, 167, 273),
(1795, 500, 0, 415, 'FREE', NULL, 167, 273),
(2119, 675, 0, 602, 'FREE', NULL, 1195, 326),
(2119, 675, 1, 601, 'FREE', NULL, 1195, 326);

INSERT INTO dialog_passage_items (map_id, question_id, answer_id, item_template_id, quantity, consumed) VALUES
(8973, 3139, 2765, 7935, 1, 0),
(8973, 3139, 2765, 7936, 1, 0),
(8973, 3139, 2765, 7937, 1, 0),
(8973, 3139, 2765, 7938, 1, 0),
(8978, 3144, 2767, 7935, 1, 1),
(8978, 3144, 2767, 7936, 1, 1),
(8978, 3144, 2767, 7937, 1, 1),
(8978, 3144, 2767, 7938, 1, 1),
(8978, 3144, 6628, 7935, 1, 1),
(8978, 3144, 6628, 7936, 1, 1),
(8978, 3144, 6628, 7937, 1, 1),
(8978, 3144, 6628, 7938, 1, 1),
(9638, 3415, 3032, 8477, 1, 1);

-- Réponses qui poursuivent la conversation.
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
(3276, 0, 2930),
(4192, 0, 3670),
(4193, 0, 3671),
(4194, 0, 3672),
(4197, 0, 3675),
(4198, 0, 3676),
(4199, 0, 3677),
(4203, 0, 3681),
(4206, 0, 3684),
(3139, 0, 2763),
(3140, 0, 2764),
(3210, 3, 2840),
(3119, 0, 2743),
(588, 0, 494),
(674, 2, 599),
(589, 0, 495);

DELETE FROM dialog_answer_effects WHERE answer_id IN (394, 395, 396, 415, 494, 495, 564, 599, 601, 602, 2528, 2575, 2576, 2577, 2578, 2579, 2580, 2741, 2742, 2743, 2749, 2750, 2751, 2752, 2762, 2763, 2764, 2765, 2767, 2781, 2794, 2797, 2798, 2799, 2800, 2801, 2802, 2803, 2810, 2829, 2839, 2840, 2841, 2844, 2847, 2855, 2876, 2927, 2929, 2930, 2931, 2932, 2944, 2947, 2950, 2962, 2963, 3032, 3033, 3358, 3359, 3360, 3361, 3581, 3669, 3670, 3671, 3672, 3673, 3674, 3675, 3676, 3677, 3678, 3679, 3681, 3682, 3683, 3684, 3685, 3686, 4531, 4532, 4533, 4534, 4535, 4540, 4544, 4580, 4598, 6602, 6603, 6604, 6605, 6606, 6607, 6616, 6618, 6619, 6620, 6622, 6623, 6624, 6625, 6628, 6629, 6630, 6632, 6634, 6636, 6638, 6639);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
(2930, 0, 'ASK_QUESTION', 3277, NULL, NULL),
(3670, 0, 'ASK_QUESTION', 4193, NULL, NULL),
(3671, 0, 'ASK_QUESTION', 4194, NULL, NULL),
(3672, 0, 'ASK_QUESTION', 4195, NULL, NULL),
(3675, 0, 'ASK_QUESTION', 4198, NULL, NULL),
(3676, 0, 'ASK_QUESTION', 4199, NULL, NULL),
(3677, 0, 'ASK_QUESTION', 4200, NULL, NULL),
(3681, 0, 'ASK_QUESTION', 4204, NULL, NULL),
(3684, 0, 'ASK_QUESTION', 4207, NULL, NULL),
(2763, 0, 'ASK_QUESTION', 3140, NULL, NULL),
(2764, 0, 'ASK_QUESTION', 3141, NULL, NULL),
(2840, 0, 'ASK_QUESTION', 3211, NULL, NULL),
(2743, 0, 'ASK_QUESTION', 3120, NULL, NULL),
(494, 0, 'ASK_QUESTION', 589, NULL, NULL),
(599, 0, 'ASK_QUESTION', 675, NULL, NULL),
(495, 0, 'CLOSE', NULL, NULL, NULL);

-- Récompenses de fin de donjon.
DELETE FROM dialog_answer_rewards WHERE answer_id IN (394, 395, 396, 2575, 2578, 2580, 2749, 2750, 2751, 2752, 2767, 2810, 2962, 2963, 3669, 3674, 3679, 3683, 3686, 6628);
INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity, kamas) VALUES
(394, 0, 970, 1, NULL),
(395, 0, 969, 1, NULL),
(396, 0, 971, 1, NULL),
(2575, 0, 7413, 1, NULL),
(2575, 1, 7414, 1, NULL),
(2578, 0, 7415, 1, NULL),
(2580, 0, 6978, 1, NULL),
(2749, 0, 7887, 1, NULL),
(2750, 0, 7889, 1, NULL),
(2751, 0, 7890, 1, NULL),
(2752, 0, 7888, 1, NULL),
(2767, 0, 8072, 1, NULL),
(2810, 0, 7703, 1, NULL),
(2962, 0, 8476, 1, NULL),
(2963, 0, 8477, 1, NULL),
(3669, 0, 8971, 1, NULL),
(3669, 1, 8671, 1, NULL),
(3674, 0, 8977, 1, NULL),
(3674, 1, 8674, 1, NULL),
(3679, 0, 8972, 1, NULL),
(3679, 1, 8672, 1, NULL),
(3683, 0, 8975, 1, NULL),
(3683, 1, 8673, 1, NULL),
(3686, 0, 8675, 1, NULL),
(6628, 0, 8072, 1, NULL);

INSERT INTO dialog_answer_spells (answer_id, spell_id) VALUES
(494, 366),
(599, 373),
(2528, 413);

-- Salles que l'enchaînement sautait ou laissait sans suite.
DELETE FROM dungeon_rooms WHERE map_id IN (8710, 8723, 8724, 9591, 9600, 10141, 10149, 10196, 10811, 10812, 11067, 11068, 11071, 11072, 11073, 11074, 11084, 11133);
INSERT INTO dungeon_rooms (map_id, position, target_map_id, target_cell_id) VALUES
(8710, 0, 8711, 423),
(8723, 0, 8724, 376),
(8724, 0, 8710, 147),
(9591, 0, 9604, 336),
(9600, 0, 9597, 251),
(9600, 1, 9595, 249),
(10141, 0, 10142, 432),
(10149, 0, 10150, 436),
(10196, 0, 10197, 421),
(10811, 0, 11084, 163),
(10812, 0, 10813, 216),
(11067, 0, 11068, 62),
(11068, 0, 11074, 208),
(11071, 0, 11072, 196),
(11072, 0, 11073, 427),
(11073, 0, 11235, 170),
(11074, 0, 11071, 191),
(11084, 0, 10812, 216),
(11133, 0, 11518, 212);

-- Groupes fixes des salles qui n'en avaient pas ; les quatre soeurs de Skeunk lâchent la broche qui ouvre sa salle.
INSERT INTO fixed_monster_groups (id, map_id, cell_id) VALUES
(370, 8951, 75),
(371, 8970, 156),
(372, 8971, 312),
(373, 8972, 385),
(374, 11068, 267),
(375, 11073, 352);

INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
(370, 0, 681, 1, 5),
(371, 0, 673, 1, 5),
(371, 1, 674, 1, 5),
(371, 2, 674, 1, 5),
(371, 3, 674, 1, 5),
(371, 4, 674, 1, 5),
(371, 5, 674, 1, 5),
(372, 0, 677, 1, 5),
(373, 0, 675, 1, 5),
(374, 0, 1048, 1, 5),
(374, 1, 1048, 1, 5),
(374, 2, 229, 1, 5),
(374, 3, 1050, 1, 5),
(374, 4, 1050, 1, 5),
(374, 5, 1049, 1, 5),
(374, 6, 1049, 1, 5),
(375, 0, 1048, 1, 5),
(375, 1, 1049, 1, 5),
(375, 2, 1049, 1, 5),
(375, 3, 1049, 1, 5),
(375, 4, 1050, 1, 5),
(375, 5, 1050, 1, 5),
(375, 6, 1048, 1, 5);

INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight) VALUES
(673, 7936, 100, 0, 1),
(675, 7935, 100, 0, 1),
(677, 7937, 100, 0, 1),
(681, 7938, 100, 0, 1);

-- Portes qui menaient dans la première salle sans passer par le gardien.
DELETE FROM map_exits WHERE map_id = 1856 AND target_map_id = 2073;
DELETE FROM map_exits WHERE map_id = 1130 AND target_map_id = 2085;
DELETE FROM map_exits WHERE map_id = 10155 AND target_map_id = 10156;
DELETE FROM map_exits WHERE map_id = 10359 AND target_map_id = 10360;
DELETE FROM map_exits WHERE map_id = 2985 AND target_map_id = 9589;
DELETE FROM map_exits WHERE map_id = 11260 AND target_map_id = 11259;
DELETE FROM map_exits WHERE map_id = 1298 AND target_map_id = 9775;
DELETE FROM map_exits WHERE map_id = 11878 AND target_map_id = 11879;
DELETE FROM map_exits WHERE map_id = 10509 AND target_map_id = 10807;

-- Donjons : première salle des Blops, du Tynril et des Canidés, et donjons qui n'étaient pas listés.
UPDATE dungeons SET first_room_map_id = 11879, first_room_cell_id = 436 WHERE key_item_id = 9248;
UPDATE dungeons SET first_room_map_id = 10807, first_room_cell_id = 125 WHERE key_item_id = 8975;
UPDATE dungeons SET first_room_map_id = 9645, first_room_cell_id = 451 WHERE key_item_id = 8156;
INSERT INTO dungeons (id, name, key_item_id, entrance_map_id, first_room_map_id, first_room_cell_id) VALUES
(32, 'Chêne Mou', 8436, 8721, 8714, 112),
(33, 'Grotte Hesque', 8917, 10722, 10814, 436),
(34, 'Kimbo', 8977, 11136, 11108, 405),
(35, 'Minotot', 8307, 9877, 9879, 437),
(36, 'Rats du château', 8476, 9638, 10141, 448),
(37, 'Squelettes', 1570, 2109, 2110, 118);

-- Trousseau de clefs : une clef par donjon, vendu par le Maître des clés de la zone Duty Free.
INSERT INTO item_template_effects (template_id, position, effect_id, min_value, max_value) VALUES
(10207, 0, 814, 1568, 1568),
(10207, 1, 814, 1569, 1569),
(10207, 2, 814, 1570, 1570),
(10207, 3, 814, 6884, 6884),
(10207, 4, 814, 7309, 7309),
(10207, 5, 814, 7310, 7310),
(10207, 6, 814, 7311, 7311),
(10207, 7, 814, 7312, 7312),
(10207, 8, 814, 7557, 7557),
(10207, 9, 814, 7908, 7908),
(10207, 10, 814, 7918, 7918),
(10207, 11, 814, 7924, 7924),
(10207, 12, 814, 7926, 7926),
(10207, 13, 814, 7927, 7927),
(10207, 14, 814, 8073, 8073),
(10207, 15, 814, 8135, 8135),
(10207, 16, 814, 8139, 8139),
(10207, 17, 814, 8142, 8142),
(10207, 18, 814, 8143, 8143),
(10207, 19, 814, 8156, 8156),
(10207, 20, 814, 8307, 8307),
(10207, 21, 814, 8320, 8320),
(10207, 22, 814, 8342, 8342),
(10207, 23, 814, 8436, 8436),
(10207, 24, 814, 8437, 8437),
(10207, 25, 814, 8438, 8438),
(10207, 26, 814, 8439, 8439),
(10207, 27, 814, 8545, 8545),
(10207, 28, 814, 8917, 8917),
(10207, 29, 814, 8971, 8971),
(10207, 30, 814, 8972, 8972),
(10207, 31, 814, 8975, 8975),
(10207, 32, 814, 8977, 8977),
(10207, 33, 814, 9247, 9247),
(10207, 34, 814, 9248, 9248),
(10207, 35, 814, 9254, 9254);

INSERT INTO npc_sales (npc_template_id, position, item_template_id) VALUES
(786, 36, 10207);
