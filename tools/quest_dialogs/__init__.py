"""
Scripts des quêtes hors Incarnam. Chaque groupe donne une migration : ses modules, son titre et le schéma dont il a
besoin, écrit en tête.
"""
import importlib

GROUPS = {
    'world': (('astrub', 'pandala', 'amakna', 'bwork', 'keymaster', 'otomai'),
              'Dialogues des quêtes hors Incarnam (EMU129-117)', ''),
    'cities': (('bonta', 'brakmar'), 'Quêtes des milices de Bonta et de Brâkmar (EMU129-168)', """\
-- Condition d'un accueil, écrite comme celles des objets : son camp, par exemple.
ALTER TABLE npc_quest_greetings ADD COLUMN expression VARCHAR(500);
-- Niveau d'alignement que donne une réponse à qui est déjà de ce camp ; 0 : elle fait rejoindre le camp.
ALTER TABLE dialog_answer_alignments ADD COLUMN level INTEGER NOT NULL DEFAULT 0;
-- 1 : la quête s'arrête après cette étape ; les suivantes attendent qui aura fait un autre choix.
ALTER TABLE quest_steps ADD COLUMN ends_quest INTEGER NOT NULL DEFAULT 0;
-- 1 : l'objectif est rempli en perdant contre son monstre.
ALTER TABLE quest_objectives ADD COLUMN to_lose INTEGER NOT NULL DEFAULT 0;
-- Niveau d'alignement que donne la fin d'une quête de cité.
CREATE TABLE quest_alignment_levels (
    quest_id  INTEGER NOT NULL PRIMARY KEY REFERENCES quests (id),
    alignment INTEGER NOT NULL CHECK (alignment BETWEEN 1 AND 3),
    level     INTEGER NOT NULL CHECK (level > 0)
);
-- Réponse qui fait passer la quête en cours à une autre étape.
CREATE TABLE dialog_answer_quest_steps (
    answer_id INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    step_id   INTEGER NOT NULL REFERENCES quest_steps (id)
);
-- Recettes des ateliers où tout le monde travaille, sans métier ni outil.
CREATE TABLE open_workshop_recipes (
    skill_id         INTEGER NOT NULL REFERENCES skills (id),
    item_template_id INTEGER NOT NULL REFERENCES item_templates (id),
    PRIMARY KEY (skill_id, item_template_id)
);
"""),
    'orders': (('orders',), 'Ordres de Bonta et de Brâkmar, et leurs apprentissages (EMU129-193)', """\
-- Place dans un ordre que donne la fin d'une quête, telle que le client la numérote.
CREATE TABLE quest_specializations (
    quest_id          INTEGER NOT NULL PRIMARY KEY REFERENCES quests (id),
    specialization_id INTEGER NOT NULL UNIQUE CHECK (specialization_id BETWEEN 1 AND 40)
);
-- Réponses par lesquelles on quitte son ordre.
CREATE TABLE dialog_answer_order_exits (
    answer_id INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id)
);
"""),
    'advanced_bonta': (('advanced_bonta',), "Suite des quêtes de la milice de Bonta (EMU129-200)", """\
-- Objet que l'on trouve en arrivant sur la carte de l'objectif.
ALTER TABLE quest_objectives ADD COLUMN found_item_id INTEGER REFERENCES item_templates (id);
"""),
    'advanced_brakmar': (('advanced_brakmar',), "Suite des quêtes de la milice de Brâkmar (EMU129-200)", ''),
    'dopples': (('dopples',), 'Dopeuls des temples et échange de leurs doplons (EMU129-194)', """\
-- Quêtes qui se refont, ce nombre d'heures après les avoir finies.
CREATE TABLE quest_repeats (
    quest_id INTEGER NOT NULL PRIMARY KEY REFERENCES quests (id),
    hours    INTEGER NOT NULL CHECK (hours >= 0)
);
-- Expérience et kamas qui s'ajoutent à la récompense d'une étape à partir de ce niveau, jusqu'à la part suivante.
CREATE TABLE quest_step_level_rewards (
    step_id    INTEGER NOT NULL REFERENCES quest_steps (id),
    min_level  INTEGER NOT NULL CHECK (min_level >= 0),
    experience BIGINT  NOT NULL CHECK (experience >= 0),
    kamas      BIGINT  NOT NULL CHECK (kamas >= 0),
    PRIMARY KEY (step_id, min_level)
);
-- Monstre que la réponse fait combattre, dans le grade qui convient au niveau du joueur.
CREATE TABLE dialog_answer_matching_fights (
    answer_id  INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    monster_id INTEGER NOT NULL REFERENCES monsters (id)
);
-- Objet qui sert de monnaie à un PNJ, et nombre de ces pièces que coûte une réponse.
CREATE TABLE npc_currencies (
    npc_template_id  INTEGER NOT NULL PRIMARY KEY REFERENCES npc_templates (id),
    item_template_id INTEGER NOT NULL REFERENCES item_templates (id)
);
ALTER TABLE dialog_answer_costs ADD COLUMN own_currency INTEGER NOT NULL DEFAULT 0;
"""),
    'souls': (('souls',), "Capture d'âmes, quêtes d'Otomaï et retour au temple (EMU129-195)", """\
-- 0 : son âme ne se laisse pas capturer.
ALTER TABLE monsters ADD COLUMN capturable BOOLEAN NOT NULL DEFAULT TRUE;
-- Réponses par lesquelles on donne à un PNJ les pierres d'âme que ses quêtes demandent.
CREATE TABLE dialog_answer_soul_deliveries (
    answer_id       INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    npc_template_id INTEGER NOT NULL REFERENCES npc_templates (id)
);
"""),
    'resets': (('resets',), 'Oublier ses sorts et ses caractéristiques, services des temples (EMU129-197)', """\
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
"""),
    'weddings': (('weddings',), 'Mariage des joueurs (EMU129-196)', """\
-- Les services possibles sont ceux que connaît le serveur : MARRY et DIVORCE s'ajoutent.
CREATE TABLE new_dialog_answer_services (
    answer_id INTEGER     NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    service   VARCHAR(30) NOT NULL
);
INSERT INTO new_dialog_answer_services SELECT answer_id, service FROM dialog_answer_services;
DROP TABLE dialog_answer_services;
ALTER TABLE new_dialog_answer_services RENAME TO dialog_answer_services;
"""),
    'royal_wedding': (('royal_wedding',), "Mariage royal d'Amakna (EMU129-196)", ''),
    'incarnam_jobs': (('incarnam_jobs',), "Petits travaux d'Incarnam (EMU129-198)", """\
-- Métier qu'il faut exercer pour qu'un PNJ propose la quête.
CREATE TABLE quest_jobs (
    quest_id INTEGER NOT NULL PRIMARY KEY REFERENCES quests (id),
    job_id   INTEGER NOT NULL REFERENCES jobs (id)
);
"""),
    'last_quests': (('last_quests',), "La faux Maudite et les recrues de Snori Nairb (EMU129-170)", ''),
    'lost_quests': (('lost_quests',), "Quêtes d'Amakna, d'Astrub et d'Otomaï absentes de la base (EMU129-201)", ''),
    'pandala_quests': (('pandala_quests',),
                       "Quêtes de Pandala, du Dark Vlad, de l'Horloge divine et de Wogew (EMU129-202)", ''),
    'lenalde_legend': (('lenalde_legend',), 'Légende Lénalde (EMU129-222)', """\
-- Le sage Lenald envoie d'abord sur l'île des Wabbits, et ne parle du Dark Vlad qu'ensuite.
INSERT INTO dialog_questions (id, text) VALUES
    (2560, 'Je vois à ton oeil injectlé de sang que tu tles acquittlé de ta mission ! Tu méritles de connaîtle l''histoile de notle peuple. ');
UPDATE npc_quest_greetings SET question_id = 2560
WHERE npc_template_id = 633 AND quest_id = 100 AND situation = 'VISITED';
UPDATE npc_quest_greetings SET finished_quest_id = 106
WHERE npc_template_id = 633 AND quest_id = 107 AND situation = 'AVAILABLE';
"""),
}


def load(group):
    """Joue les scripts du groupe ; rend le titre de la migration et son schéma."""
    modules, title, schema = GROUPS[group]
    for module in modules:
        importlib.import_module(f'.{module}', __name__)
    return title, schema
