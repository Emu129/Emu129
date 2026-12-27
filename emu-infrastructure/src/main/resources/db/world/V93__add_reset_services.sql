-- Oublier ses sorts et ses caractéristiques, services des temples (EMU129-197), générés par tools/generate_quest_dialogs_migration.py resets.
-- Ne pas modifier à la main : relancer le générateur.

-- Objet demandé seulement à partir de ce niveau du joueur.
ALTER TABLE dialog_answer_cost_items ADD COLUMN from_level INTEGER NOT NULL DEFAULT 1;
-- FORGET_SPELL : le joueur choisit un sort à oublier, et paie alors le prix de la réponse.
CREATE TABLE new_dialog_answer_services (
    answer_id INTEGER     NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    service   VARCHAR(30) NOT NULL CHECK (service IN ('OPEN_BANK', 'FORGET_SPELL', 'RESET_CHARACTERISTICS',
                                                      'RESET_HIGH_CHARACTERISTICS', 'RESET_SPELLS'))
);
INSERT INTO new_dialog_answer_services SELECT answer_id, service FROM dialog_answer_services;
DROP TABLE dialog_answer_services;
ALTER TABLE new_dialog_answer_services RENAME TO dialog_answer_services;
-- Sort appris selon la classe du joueur.
CREATE TABLE dialog_answer_breed_spells (
    answer_id INTEGER NOT NULL REFERENCES dialog_answers (id),
    breed_id  INTEGER NOT NULL CHECK (breed_id BETWEEN 1 AND 12),
    spell_id  INTEGER NOT NULL REFERENCES spells (id),
    PRIMARY KEY (answer_id, breed_id)
);

INSERT INTO dialog_questions (id, text) VALUES
    (4059, 'Mes potions sont tellement efficaces, qu''elles te feront oublier tes sortilèges, comme aucune autre potion ne pourrait le faire. Une fois que tu auras bu ma potion, le sort que tu oublieras se retrouvera directement à son niveau de puissance le plus faible ! 
Tu pourras ainsi apprendre plus rapidement d''autres sorts et changer ta façon de combattre.'),
    (4084, 'Hum, d''après ta constitution, je peux déterminer qu''il me faudra une relique du Corailleur Magistral pour préparer ta potion. Une fois réduite en poudre, je pourrais en retirer toute la puissance magique dont j''ai besoin.'),
    (4085, 'Hum, d''après ta constitution, je peux déterminer qu''il me faudra une relique du Corailleur Magistral et une relique de Gourlo le Terrible pour préparer ta potion. Une fois réduites en poudre, je pourrais en retirer toute la puissance magique dont j''ai besoin.'),
    (4086, 'Hum, d''après ta constitution, je peux déterminer qu''il me faudra une relique du Corailleur Magistral, une relique de Gourlo le Terrible et une relique du Rasboul Majeur pour préparer ta potion. Une fois réduites en poudre, je pourrais en retirer toute la puissance magique dont j''ai besoin.'),
    (4087, 'Hum, d''après ta constitution, je peux déterminer qu''il me faudra une relique du Corailleur Magistral, une relique de Gourlo le Terrible, une relique du Rasboul Majeur et une relique du Tynril pour préparer ta potion. Une fois réduites en poudre, je pourrais en retirer toute la puissance magique dont j''ai besoin.'),
    (4103, 'Tu as tous les ingrédients nécessaires et surtout tu as aidé mes amis, je t''en remercie, et je suis prêt à mon tour à t''aider. 
En changeant ta constitution, tes caractéristiques seront modifiées. 
Ta chance, ta force, ton intelligence, ta sagesse, ta vitalité et ton agilité peuvent ainsi être modifiées. 
Je peux te proposer deux potions différentes qui permettent de changer sa constitution, la première permet d''oublier totalement tes caractéristiques, alors que la deuxième est moins puissante. 
Fais attention, une fois que tu as auras bu une de ces potions, tu ne pourras plus revenir en arrière, sans boire de nouveau une autre potion.'),
    (4105, 'La première potion permet d''oublier totalement tes caractéristiques, elles seront identiques à celles que tu avais lorsque tu es arrivé sur le monde des douze. Tout ce que tu auras appris grâce à des parchemins sera perdu. Tu pourras grâce à cette potion, changer complètement ta façon de combattre et d''utiliser tes sorts, en changeant tes éléments de prédilection.'),
    (4106, 'La deuxième potion est beaucoup moins puissante, elle permet d''oublier partiellement ses caractéristiques, si tu ne veux pas perdre ce que tu as appris déjà avec des parchemins de caractéristiques.'),
    (4209, 'Hum, d''après ta constitution, je peux déterminer qu''il me faudra une relique du Corailleur Magistral pour préparer ta potion. Une fois réduite en poudre, je pourrais en retirer toute la puissance magique dont j''ai besoin.'),
    (4210, 'Hum, d''après ta constitution, je peux déterminer qu''il me faudra une relique du Corailleur Magistral, et une relique de Gourlo le Terrible pour préparer ta potion. Une fois réduites en poudre, je pourrais en retirer toute la puissance magique dont j''ai besoin.'),
    (4211, 'Hum, d''après ta constitution, je peux déterminer qu''il me faudra une relique du Corailleur Magistral, une relique de Gourlo le Terrible et une relique du Rasboul Majeur pour préparer ta potion. Une fois réduites en poudre, je pourrais en retirer toute la puissance magique dont j''ai besoin.'),
    (4212, 'Hum, d''après ta constitution, je peux déterminer qu''il me faudra une relique du Corailleur Magistral, une relique de Gourlo le Terrible, une relique du Rasboul Majeur et une relique du Tynril pour préparer ta potion. Une fois réduites en poudre, je pourrais en retirer toute la puissance magique dont j''ai besoin.'),
    (4214, 'Mes confrères m''ont assisté pendant des années dans mes recherches, sans eux je n''aurais jamais appris ni découvert autant de choses. Je me sens redevable, et j''apprécie qu''en échange de mes potions, d''autres aventuriers puissent les aider. 
J''aimerais que tu aides le Professeur Fournesol et Paulette Pain-Bèche.'),
    (4215, 'Attention, avec cette potion toutes tes caractéristiques vont être réinitialisées. 
Tu vas perdre tous les points de caractéristiques que tu as gagnés grâce à des parchemins. 
Tu pourras ensuite répartir à nouveau tes points de caractéristiques. 
Es-tu certain de vouloir continuer ?'),
    (4216, 'Attention, en prenant cette potion, tu ne récupéreras que les points de caractéristiques que tu as investis au dessus de 101 points de caractéristiques. 
Cette potion te permet de ne pas perdre les points de caractéristiques que tu as gagnés grâce à des parchemins de caractéristiques. 
Mais tu ne pourras pas récupérer les points de caractéristiques que tu as investis en dessous de 101 points de caractéristiques. 
Es-tu certain de vouloir continuer ?'),
    (4305, 'Mes confrères m''ont assisté pendant des années dans mes recherches, sans eux je n''aurais jamais appris ni découvert autant de choses. Je me sens redevable, et j''apprécie qu''en échange de mes potions, d''autres aventuriers puissent les aider. 
J''aimerais que tu aides le Professeur Fournesol, Paulette Pain-Bèche, Polka Merer, et Kito.'),
    (4306, 'Mes confrères m''ont assisté pendant des années dans mes recherches, sans eux je n''aurais jamais appris ni découvert autant de choses. Je me sens redevable, et j''apprécie qu''en échange de mes potions, d''autres aventuriers puissent les aider. 
J''aimerais que tu aides le Professeur Fournesol, Paulette Pain-Bèche, Polka Merer, Kito, le Docteur Nauh, Spitte Fayeur, et Flip Flap.'),
    (4307, 'Mes confrères m''ont assisté pendant des années dans mes recherches, sans eux je n''aurais jamais appris ni découvert autant de choses. Je me sens redevable, et j''apprécie qu''en échange de mes potions, d''autres aventuriers puissent les aider. 
J''aimerais que tu aides le Professeur Fournesol, Paulette Pain-Bèche, Polka Merer, Kito, le Docteur Nauh, Spitte Fayeur, Flip Flap, et le Docteur Morose.'),
    (7115, 'Oui, j''ai reçu quelques potions d''Otomaï, le maître alchimiste. Contre quoi veux-tu échanger cette potion ?');
DELETE FROM dialog_question_answers WHERE question_id IN (4059, 4067, 4103, 4104, 4105, 4106, 4215, 4216, 7108, 7115, 7468, 7469);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (4059, 0, 3588),
    (4067, 0, 3563),
    (4103, 0, 3578),
    (4103, 1, 3579),
    (4104, 0, 3562),
    (4104, 1, 3795),
    (4105, 0, 3586),
    (4105, 1, 5880),
    (4106, 0, 3587),
    (4215, 0, 2433),
    (4216, 0, 2902),
    (7108, 0, 7355),
    (7108, 1, 6599),
    (7108, 2, 7326),
    (7108, 3, 6699),
    (7108, 4, 6701),
    (7108, 5, 6698),
    (7108, 6, 6768),
    (7115, 0, 6717),
    (7115, 1, 6718),
    (7468, 0, 7263),
    (7469, 0, 7264);
DELETE FROM dialog_answer_cost_items WHERE answer_id IN (2433, 2902, 3562, 3563, 3578, 3579, 3586, 3587, 3588, 3706, 3707, 3708, 5880, 6599, 6698, 6699, 6701, 6717, 6718, 7263, 7264, 7326, 7453, 7490, 7491);
DELETE FROM dialog_answer_costs WHERE answer_id IN (2433, 2902, 3562, 3563, 3578, 3579, 3586, 3587, 3588, 3706, 3707, 3708, 5880, 6599, 6698, 6699, 6701, 6717, 6718, 7263, 7264, 7326, 7453, 7490, 7491);
DELETE FROM dialog_answer_effects WHERE answer_id IN (2433, 2902, 3562, 3563, 3578, 3579, 3586, 3587, 3588, 3706, 3707, 3708, 5880, 6599, 6698, 6699, 6701, 6717, 6718, 7263, 7264, 7326, 7453, 7490, 7491);
DELETE FROM dialog_answer_rewards WHERE answer_id IN (2433, 2902, 3562, 3563, 3578, 3579, 3586, 3587, 3588, 3706, 3707, 3708, 5880, 6599, 6698, 6699, 6701, 6717, 6718, 7263, 7264, 7326, 7453, 7490, 7491);
DELETE FROM dialog_answer_quests WHERE answer_id IN (2433, 2902, 3562, 3563, 3578, 3579, 3586, 3587, 3588, 3706, 3707, 3708, 5880, 6599, 6698, 6699, 6701, 6717, 6718, 7263, 7264, 7326, 7453, 7490, 7491);
DELETE FROM dialog_answer_fights WHERE answer_id IN (2433, 2902, 3562, 3563, 3578, 3579, 3586, 3587, 3588, 3706, 3707, 3708, 5880, 6599, 6698, 6699, 6701, 6717, 6718, 7263, 7264, 7326, 7453, 7490, 7491);
DELETE FROM dialog_answer_experience WHERE answer_id IN (2433, 2902, 3562, 3563, 3578, 3579, 3586, 3587, 3588, 3706, 3707, 3708, 5880, 6599, 6698, 6699, 6701, 6717, 6718, 7263, 7264, 7326, 7453, 7490, 7491);
DELETE FROM dialog_answer_jobs WHERE answer_id IN (2433, 2902, 3562, 3563, 3578, 3579, 3586, 3587, 3588, 3706, 3707, 3708, 5880, 6599, 6698, 6699, 6701, 6717, 6718, 7263, 7264, 7326, 7453, 7490, 7491);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (2433, 0, 'CLOSE', NULL, NULL, NULL),
    (2902, 0, 'CLOSE', NULL, NULL, NULL),
    (3562, 0, 'ASK_QUESTION', 4213, NULL, NULL),
    (3563, 0, 'ASK_QUESTION', 4088, NULL, NULL),
    (3578, 0, 'ASK_QUESTION', 4105, NULL, NULL),
    (3579, 0, 'ASK_QUESTION', 4106, NULL, NULL),
    (3586, 0, 'CLOSE', NULL, NULL, NULL),
    (3587, 0, 'CLOSE', NULL, NULL, NULL),
    (3588, 0, 'CLOSE', NULL, NULL, NULL),
    (3706, 0, 'ASK_QUESTION', 4215, NULL, NULL),
    (3707, 0, 'ASK_QUESTION', 4216, NULL, NULL),
    (3708, 0, 'CLOSE', NULL, NULL, NULL),
    (5880, 0, 'CLOSE', NULL, NULL, NULL),
    (6599, 0, 'ASK_QUESTION', 7115, NULL, NULL),
    (6698, 0, 'CLOSE', NULL, NULL, NULL),
    (6699, 0, 'CLOSE', NULL, NULL, NULL),
    (6701, 0, 'CLOSE', NULL, NULL, NULL),
    (6717, 0, 'CLOSE', NULL, NULL, NULL),
    (6718, 0, 'CLOSE', NULL, NULL, NULL),
    (7263, 0, 'CLOSE', NULL, NULL, NULL),
    (7264, 0, 'CLOSE', NULL, NULL, NULL),
    (7326, 0, 'ASK_QUESTION', 4105, NULL, NULL),
    (7453, 0, 'ASK_QUESTION', 7465, NULL, NULL),
    (7490, 0, 'CLOSE', NULL, NULL, NULL),
    (7491, 0, 'CLOSE', NULL, NULL, NULL);
INSERT INTO dialog_answer_costs (answer_id, kamas, unless_owned_item_id, refused_question_id, own_currency) VALUES
    (3586, 0, NULL, NULL, 0),
    (3587, 0, NULL, NULL, 0),
    (3588, 0, NULL, NULL, 0),
    (5880, 0, NULL, 7519, 1),
    (6698, 0, NULL, 7519, 7),
    (6699, 0, NULL, 7519, 7),
    (6701, 0, NULL, 7519, 1),
    (6717, 0, NULL, 7519, 7),
    (6718, 0, NULL, 7519, 0),
    (7263, 0, NULL, NULL, 0),
    (7264, 0, NULL, NULL, 0);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed, from_level) VALUES
    (3586, 8671, 1, 1, 1),
    (3586, 8672, 1, 1, 61),
    (3586, 8673, 1, 1, 81),
    (3586, 8674, 1, 1, 101),
    (3586, 8675, 1, 1, 141),
    (3587, 8671, 1, 1, 1),
    (3587, 8672, 1, 1, 61),
    (3587, 8673, 1, 1, 81),
    (3587, 8674, 1, 1, 101),
    (3587, 8675, 1, 1, 141),
    (3588, 8671, 1, 1, 1),
    (3588, 8672, 1, 1, 61),
    (3588, 8673, 1, 1, 81),
    (3588, 8674, 1, 1, 101),
    (3588, 8675, 1, 1, 141),
    (6718, 10302, 1, 1, 1),
    (6718, 10303, 1, 1, 1),
    (6718, 10304, 1, 1, 1),
    (6718, 10305, 1, 1, 1),
    (6718, 10306, 1, 1, 1),
    (6718, 10307, 1, 1, 1),
    (6718, 10308, 1, 1, 1),
    (6718, 10309, 1, 1, 1),
    (6718, 10310, 1, 1, 1),
    (6718, 10311, 1, 1, 1),
    (6718, 10312, 1, 1, 1),
    (6718, 10313, 1, 1, 1),
    (7263, 10563, 1, 1, 1),
    (7264, 10563, 1, 1, 1);
INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity, kamas) VALUES
    (6698, 0, 1575, 1, NULL),
    (6701, 0, 10207, 1, NULL);
INSERT INTO dialog_answer_services (answer_id, service) VALUES
    (2433, 'RESET_CHARACTERISTICS'),
    (2902, 'RESET_HIGH_CHARACTERISTICS'),
    (3586, 'RESET_CHARACTERISTICS'),
    (3587, 'RESET_HIGH_CHARACTERISTICS'),
    (3588, 'FORGET_SPELL'),
    (3708, 'FORGET_SPELL'),
    (5880, 'RESET_CHARACTERISTICS'),
    (6717, 'FORGET_SPELL'),
    (6718, 'FORGET_SPELL'),
    (7263, 'RESET_CHARACTERISTICS'),
    (7264, 'RESET_HIGH_CHARACTERISTICS'),
    (7490, 'RESET_CHARACTERISTICS'),
    (7491, 'RESET_SPELLS');
INSERT INTO dialog_answer_breed_spells (answer_id, breed_id, spell_id) VALUES
    (6699, 1, 1901),
    (6699, 2, 1902),
    (6699, 3, 1903),
    (6699, 4, 1904),
    (6699, 5, 1905),
    (6699, 6, 1906),
    (6699, 7, 1907),
    (6699, 8, 1908),
    (6699, 9, 1909),
    (6699, 10, 1910),
    (6699, 11, 1911),
    (6699, 12, 1912);
DELETE FROM dialog_answer_conditions WHERE answer_id IN (3586, 6699, 7453, 7490, 7491);
INSERT INTO dialog_answer_conditions (answer_id, expression) VALUES
    (3586, 'PO=8671'),
    (6699, '(PG=1&SK!1901)|(PG=2&SK!1902)|(PG=3&SK!1903)|(PG=4&SK!1904)|(PG=5&SK!1905)|(PG=6&SK!1906)|(PG=7&SK!1907)|(PG=8&SK!1908)|(PG=9&SK!1909)|(PG=10&SK!1910)|(PG=11&SK!1911)|(PG=12&SK!1912)'),
    (7453, 'PO=10563'),
    (7490, 'PL<31'),
    (7491, 'PL<31');
DELETE FROM dialog_question_redirects WHERE question_id IN (4067, 4088, 4104, 4213, 4308);
INSERT INTO dialog_question_redirects (question_id, position, expression, target_question_id) VALUES
    (4067, 0, 'PL<61&PO=8671', 4059),
    (4067, 1, 'PL>60&PL<81&PO=8671&PO=8672', 4059),
    (4067, 2, 'PL>80&PL<101&PO=8671&PO=8672&PO=8673', 4059),
    (4067, 3, 'PL>100&PL<141&PO=8671&PO=8672&PO=8673&PO=8674', 4059),
    (4067, 4, 'PL>140&PO=8671&PO=8672&PO=8673&PO=8674&PO=8675', 4059),
    (4088, 0, 'PL<61', 4084),
    (4088, 1, 'PL<81', 4085),
    (4088, 2, 'PL<101', 4086),
    (4088, 3, 'PL<141', 4087),
    (4104, 0, 'PL<61&PO=8671&Qf=234&Qf=236', 4103),
    (4104, 1, 'PL>60&PL<81&PO=8671&PO=8672&Qf=234&Qf=236&Qf=235&Qf=242', 4103),
    (4104, 2, 'PL>80&PL<101&PO=8671&PO=8672&PO=8673&Qf=234&Qf=236&Qf=235&Qf=242&Qf=239&Qf=240', 4103),
    (4104, 3, 'PL>100&PL<141&PO=8671&PO=8672&PO=8673&PO=8674&Qf=234&Qf=236&Qf=235&Qf=242&Qf=239&Qf=240&Qf=238', 4103),
    (4104, 4, 'PL>140&PO=8671&PO=8672&PO=8673&PO=8674&PO=8675&Qf=234&Qf=236&Qf=235&Qf=242&Qf=239&Qf=240&Qf=238&Qf=241&Qf=243', 4103),
    (4213, 0, 'PL<61', 4209),
    (4213, 1, 'PL<81', 4210),
    (4213, 2, 'PL<101', 4211),
    (4213, 3, 'PL<141', 4212),
    (4308, 0, 'PL<61', 4214),
    (4308, 1, 'PL<81', 4305),
    (4308, 2, 'PL<101', 4306),
    (4308, 3, 'PL<141', 4307);
