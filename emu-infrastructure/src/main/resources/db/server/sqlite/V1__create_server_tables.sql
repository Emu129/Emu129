-- La sauvegarde d'un serveur de jeu (EMU129-408). Un compte n'y est qu'un identifiant : il vit dans les tables
-- communes.

-- Couleurs en RGB, NULL pour celles de la classe. La carte est vérifiée par le serveur au chargement :
-- elle vit dans la base monde, une clé étrangère est impossible.
CREATE TABLE characters (
    id                    INTEGER     PRIMARY KEY AUTOINCREMENT,
    account_id            INTEGER     NOT NULL,
    name                  VARCHAR(20) NOT NULL,
    breed                 INTEGER     NOT NULL,
    gender                INTEGER     NOT NULL CHECK (gender IN (0, 1)),
    level                 INTEGER     NOT NULL CHECK (level >= 1),
    experience            BIGINT      NOT NULL DEFAULT 0,
    characteristic_points INTEGER     NOT NULL DEFAULT 0,
    spell_points          INTEGER     NOT NULL DEFAULT 0,
    color_1               INTEGER,
    color_2               INTEGER,
    color_3               INTEGER,
    kamas                 BIGINT      NOT NULL DEFAULT 0,
    map_id                INTEGER     NOT NULL,
    cell_id               INTEGER     NOT NULL,
    created_at            TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    strength              INTEGER     NOT NULL DEFAULT 0,
    vitality              INTEGER     NOT NULL DEFAULT 0,
    wisdom                INTEGER     NOT NULL DEFAULT 0,
    chance                INTEGER     NOT NULL DEFAULT 0,
    agility               INTEGER     NOT NULL DEFAULT 0,
    intelligence          INTEGER     NOT NULL DEFAULT 0,
    life_lost             INTEGER     NOT NULL DEFAULT 0 CHECK (life_lost >= 0),
    save_map_id           INTEGER,
    save_cell_id          INTEGER,
    rest_since            BIGINT,
    shop_kamas            BIGINT      NOT NULL DEFAULT 0 CHECK (shop_kamas >= 0),
    energy                INTEGER     NOT NULL DEFAULT 10000 CHECK (energy BETWEEN 0 AND 10000),
    life_state            VARCHAR(5)  NOT NULL DEFAULT 'ALIVE' CHECK (life_state IN ('ALIVE', 'TOMB', 'GHOST')),
    experience_locked     BOOLEAN     NOT NULL DEFAULT FALSE,
    scrolled_strength     INTEGER     NOT NULL DEFAULT 0 CHECK (scrolled_strength >= 0),
    scrolled_vitality     INTEGER     NOT NULL DEFAULT 0 CHECK (scrolled_vitality >= 0),
    scrolled_wisdom       INTEGER     NOT NULL DEFAULT 0 CHECK (scrolled_wisdom >= 0),
    scrolled_chance       INTEGER     NOT NULL DEFAULT 0 CHECK (scrolled_chance >= 0),
    scrolled_agility      INTEGER     NOT NULL DEFAULT 0 CHECK (scrolled_agility >= 0),
    scrolled_intelligence INTEGER     NOT NULL DEFAULT 0 CHECK (scrolled_intelligence >= 0),
    alignment             INTEGER     NOT NULL DEFAULT 0 CHECK (alignment BETWEEN 0 AND 3),
    alignment_level       INTEGER     NOT NULL DEFAULT 0 CHECK (alignment_level BETWEEN 0 AND 100),
    honour                INTEGER     NOT NULL DEFAULT 0 CHECK (honour >= 0),
    disgrace              INTEGER     NOT NULL DEFAULT 0 CHECK (disgrace >= 0),
    wings_shown           BOOLEAN     NOT NULL DEFAULT FALSE,
    specialization        INTEGER     NOT NULL DEFAULT 0,
    aligned_at            BIGINT
);
CREATE UNIQUE INDEX uq_characters_name ON characters (LOWER(name));
CREATE INDEX idx_characters_account ON characters (account_id);

-- Listes d'amis et d'ennemis : elles appartiennent au compte, pas au personnage.
CREATE TABLE account_contacts (
    account_id         INTEGER     NOT NULL,
    contact_account_id INTEGER     NOT NULL,
    kind               VARCHAR(10) NOT NULL CHECK (kind IN ('FRIEND', 'ENEMY')),
    added_at           TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    note               VARCHAR(50) NOT NULL DEFAULT '',
    PRIMARY KEY (account_id, contact_account_id, kind),
    CHECK (account_id <> contact_account_id)
);

-- Le sort vit dans la base monde : pas de clé étrangère possible. position : case de la barre de sorts
-- (1 à 24), 0 si le sort n'y est pas.
CREATE TABLE character_spells (
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    spell_id     INTEGER NOT NULL,
    level        INTEGER NOT NULL CHECK (level BETWEEN 1 AND 6),
    position     INTEGER NOT NULL DEFAULT 0 CHECK (position BETWEEN 0 AND 24),
    PRIMARY KEY (character_id, spell_id)
);

CREATE TABLE bank_items (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    account_id  INTEGER NOT NULL,
    template_id INTEGER NOT NULL,
    quantity    INTEGER NOT NULL CHECK (quantity > 0)
);
CREATE INDEX idx_bank_items_account ON bank_items (account_id);

-- Effets d'un objet du coffre, dans l'ordre du client, comme pour les objets des personnages.
CREATE TABLE bank_item_effects (
    item_id    INTEGER NOT NULL REFERENCES bank_items (id) ON DELETE CASCADE,
    position   INTEGER NOT NULL,
    effect_id  INTEGER NOT NULL,
    min_value  INTEGER NOT NULL,
    max_value  INTEGER NOT NULL,
    text_value TEXT    NOT NULL DEFAULT '',
    PRIMARY KEY (item_id, position),
    CHECK (min_value <= max_value)
);

-- Dragodindes des personnages. La race vit dans la base monde (mount_models) : pas de clé étrangère possible. place :
-- EQUIPPED (équipée), STABLE (à l'étable de l'enclos park_map_id) ou CERTIFICATE (rangée dans un certificat, un objet
-- dont l'effet 995 porte l'identifiant de la dragodinde). ridden : son propriétaire la chevauche ; seulement quand elle
-- est équipée.
CREATE TABLE mounts (
    id               INTEGER      PRIMARY KEY AUTOINCREMENT,
    character_id     INTEGER      NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    model_id         INTEGER      NOT NULL,
    name             VARCHAR(20)  NOT NULL,
    gender           INTEGER      NOT NULL CHECK (gender IN (0, 1)),
    level            INTEGER      NOT NULL CHECK (level BETWEEN 1 AND 100),
    experience       BIGINT       NOT NULL DEFAULT 0 CHECK (experience >= 0),
    place            VARCHAR(12)  NOT NULL CHECK (place IN ('EQUIPPED', 'STABLE', 'CERTIFICATE')),
    park_map_id      INTEGER,
    ridden           BOOLEAN      NOT NULL DEFAULT FALSE,
    park_cell_id     INTEGER,
    energy           INTEGER      NOT NULL DEFAULT 10000,
    maturity         INTEGER      NOT NULL DEFAULT 10000,
    stamina          INTEGER      NOT NULL DEFAULT 0,
    love             INTEGER      NOT NULL DEFAULT 0,
    serenity         INTEGER      NOT NULL DEFAULT 0,
    tiredness        INTEGER      NOT NULL DEFAULT 0,
    tired_since      BIGINT       NOT NULL DEFAULT 0,
    castrated        BOOLEAN      NOT NULL DEFAULT FALSE,
    reproductions    INTEGER      NOT NULL DEFAULT 0,
    ancestors        VARCHAR(100),
    pregnant_since   BIGINT,
    father_model_id  INTEGER,
    father_ancestors VARCHAR(100),
    abilities        VARCHAR(40)  NOT NULL DEFAULT '',
    father_abilities VARCHAR(40)  NOT NULL DEFAULT '',
    CHECK ((place = 'STABLE') = (park_map_id IS NOT NULL)),
    CHECK (NOT ridden OR place = 'EQUIPPED')
);
CREATE INDEX idx_mounts_character ON mounts (character_id);
CREATE UNIQUE INDEX uq_mounts_equipped ON mounts (character_id) WHERE place = 'EQUIPPED';

-- Part de son expérience de combat qu'un personnage donne à la dragodinde qu'il chevauche (0 à 90 %).
CREATE TABLE character_mount_settings (
    character_id     INTEGER NOT NULL PRIMARY KEY REFERENCES characters (id) ON DELETE CASCADE,
    experience_share INTEGER NOT NULL CHECK (experience_share BETWEEN 0 AND 90)
);

-- Titres des personnages. title_id : entrée PT[id] du fichier lang « titles » (lang/text/titles_fr.txt), qui vit hors
-- de la base : pas de clé étrangère possible. parameter remplace le « %1 » du titre ('' s'il n'en a pas). worn : le
-- titre que le personnage porte, au plus un.
CREATE TABLE character_titles (
    character_id INTEGER     NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    title_id     INTEGER     NOT NULL CHECK (title_id > 0),
    parameter    VARCHAR(30) NOT NULL DEFAULT '',
    worn         BOOLEAN     NOT NULL DEFAULT FALSE,
    PRIMARY KEY (character_id, title_id)
);
CREATE UNIQUE INDEX uq_character_titles_worn ON character_titles (character_id) WHERE worn;

-- Métiers des personnages. job_id : métier de la base monde (table jobs), qui vit dans une autre base : pas de clé
-- étrangère possible. position : ordre d'apprentissage, qui est celui du livre des métiers du client. options : options
-- d'artisan (masque du client : 1 payant, 2 gratuit en cas d'échec, 4 ressources fournies).
CREATE TABLE character_jobs (
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    job_id       INTEGER NOT NULL CHECK (job_id > 0),
    position     INTEGER NOT NULL CHECK (position >= 0),
    level        INTEGER NOT NULL CHECK (level BETWEEN 1 AND 100),
    experience   BIGINT  NOT NULL CHECK (experience >= 0),
    options      INTEGER NOT NULL DEFAULT 0 CHECK (options >= 0),
    min_slots    INTEGER NOT NULL DEFAULT 2,
    PRIMARY KEY (character_id, job_id)
);

-- Quêtes des personnages (EMU129-5). quest_id, step_id : quête et étape de la base monde (tables quests, quest_steps),
-- qui vit dans une autre base : pas de clé étrangère possible. position : ordre dans lequel le personnage a commencé
-- ses quêtes, qui est celui de son journal. completed_objectives : objectifs déjà remplis de l'étape en cours, séparés
-- par des virgules (vide sinon). finished : la quête est terminée ; step_id est alors sa dernière étape.
CREATE TABLE character_quests (
    character_id         INTEGER      NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    quest_id             INTEGER      NOT NULL CHECK (quest_id > 0),
    position             INTEGER      NOT NULL CHECK (position >= 0),
    step_id              INTEGER      NOT NULL CHECK (step_id > 0),
    completed_objectives VARCHAR(500) NOT NULL DEFAULT '',
    finished             BOOLEAN      NOT NULL DEFAULT FALSE,
    finished_at          BIGINT       NOT NULL DEFAULT 0,
    PRIMARY KEY (character_id, quest_id)
);

-- Ensembles de l'« Équipement rapide ». number : emplacement de l'ensemble dans la fenêtre du client ; icon :
-- clips/emblems/customset/<icon>.swf.
CREATE TABLE equipment_sets (
    character_id INTEGER     NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    number       INTEGER     NOT NULL CHECK (number BETWEEN 0 AND 23),
    icon         INTEGER     NOT NULL CHECK (icon > 0),
    name         VARCHAR(20) NOT NULL,
    PRIMARY KEY (character_id, number)
);

-- Objets d'un ensemble, tels qu'ils étaient portés (position : numéro du client, comme dans character_items).
-- item_id n'est pas une clé étrangère : l'objet peut avoir rejoint une pile, ou ne plus exister.
CREATE TABLE equipment_set_pieces (
    character_id INTEGER NOT NULL,
    set_number   INTEGER NOT NULL,
    position     INTEGER NOT NULL CHECK (position BETWEEN 0 AND 15),
    item_id      INTEGER NOT NULL,
    template_id  INTEGER NOT NULL,
    PRIMARY KEY (character_id, set_number, position),
    FOREIGN KEY (character_id, set_number) REFERENCES equipment_sets (character_id, number) ON DELETE CASCADE
);

-- Effets de chaque objet, dans l'ordre du client.
CREATE TABLE equipment_set_effects (
    character_id  INTEGER NOT NULL,
    set_number    INTEGER NOT NULL,
    position      INTEGER NOT NULL,
    effect_number INTEGER NOT NULL,
    effect_id     INTEGER NOT NULL,
    min_value     INTEGER NOT NULL,
    max_value     INTEGER NOT NULL,
    text_value    TEXT    NOT NULL DEFAULT '',
    PRIMARY KEY (character_id, set_number, position, effect_number),
    FOREIGN KEY (character_id, set_number, position) REFERENCES equipment_set_pieces (character_id, set_number, position) ON DELETE CASCADE,
    CHECK (min_value <= max_value)
);

-- Barre d'objets des personnages. Un raccourci désigne un objet par son modèle et ses effets : l'objet peut changer de
-- pile, ou ne plus exister.
CREATE TABLE item_shortcuts (
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    position     INTEGER NOT NULL CHECK (position BETWEEN 1 AND 28),
    template_id  INTEGER NOT NULL,
    PRIMARY KEY (character_id, position)
);

-- Effets de l'objet, dans l'ordre du client.
CREATE TABLE item_shortcut_effects (
    character_id  INTEGER NOT NULL,
    position      INTEGER NOT NULL,
    effect_number INTEGER NOT NULL,
    effect_id     INTEGER NOT NULL,
    min_value     INTEGER NOT NULL,
    max_value     INTEGER NOT NULL,
    text_value    TEXT    NOT NULL DEFAULT '',
    PRIMARY KEY (character_id, position, effect_number),
    FOREIGN KEY (character_id, position) REFERENCES item_shortcuts (character_id, position) ON DELETE CASCADE,
    CHECK (min_value <= max_value)
);

-- Hôtels de vente : lots mis en vente par les comptes. Les hôtels et le modèle des objets vivent dans la base monde.
CREATE TABLE auction_listings (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    house_map_id INTEGER NOT NULL,
    account_id   INTEGER NOT NULL,
    template_id  INTEGER NOT NULL,
    quantity     INTEGER NOT NULL CHECK (quantity IN (1, 10, 100)),
    price        BIGINT  NOT NULL CHECK (price > 0),
    expires_at   BIGINT  NOT NULL
);
CREATE INDEX idx_auction_listings_house ON auction_listings (house_map_id, template_id);
CREATE INDEX idx_auction_listings_account ON auction_listings (account_id);
CREATE INDEX idx_auction_listings_expiry ON auction_listings (expires_at);

-- Effets des exemplaires d'un lot, dans l'ordre du client.
CREATE TABLE auction_listing_effects (
    listing_id INTEGER NOT NULL REFERENCES auction_listings (id) ON DELETE CASCADE,
    position   INTEGER NOT NULL,
    effect_id  INTEGER NOT NULL,
    min_value  INTEGER NOT NULL,
    max_value  INTEGER NOT NULL,
    text_value TEXT    NOT NULL DEFAULT '',
    PRIMARY KEY (listing_id, position),
    CHECK (min_value <= max_value)
);

-- Ventes conclues, pour le prix moyen d'un objet.
CREATE TABLE auction_sales (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    house_map_id INTEGER NOT NULL,
    template_id  INTEGER NOT NULL,
    quantity     INTEGER NOT NULL CHECK (quantity > 0),
    price        BIGINT  NOT NULL CHECK (price > 0),
    sold_at      BIGINT  NOT NULL
);
CREATE INDEX idx_auction_sales_house ON auction_sales (house_map_id, template_id, sold_at);

-- Ce qu'un joueur absent apprendra à sa prochaine connexion : lot vendu, ou expiré et rendu à la banque.
CREATE TABLE auction_notices (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    account_id  INTEGER NOT NULL,
    sold        INTEGER NOT NULL CHECK (sold IN (0, 1)),
    template_id INTEGER NOT NULL,
    quantity    INTEGER NOT NULL CHECK (quantity > 0),
    price       BIGINT  NOT NULL CHECK (price >= 0)
);
CREATE INDEX idx_auction_notices_account ON auction_notices (account_id);

CREATE TABLE shop_items (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    template_id  INTEGER NOT NULL,
    quantity     INTEGER NOT NULL CHECK (quantity > 0),
    unit_price   BIGINT  NOT NULL CHECK (unit_price > 0)
);
CREATE INDEX idx_shop_items_character ON shop_items (character_id);

-- Effets d'un objet du magasin, dans l'ordre du client.
CREATE TABLE shop_item_effects (
    item_id    INTEGER NOT NULL REFERENCES shop_items (id) ON DELETE CASCADE,
    position   INTEGER NOT NULL,
    effect_id  INTEGER NOT NULL,
    min_value  INTEGER NOT NULL,
    max_value  INTEGER NOT NULL,
    text_value TEXT    NOT NULL DEFAULT '',
    PRIMARY KEY (item_id, position),
    CHECK (min_value <= max_value)
);

-- Un personnage déconnecté qui tient son magasin sur une carte.
CREATE TABLE merchant_stands (
    character_id INTEGER PRIMARY KEY REFERENCES characters (id) ON DELETE CASCADE,
    map_id       INTEGER NOT NULL,
    cell_id      INTEGER NOT NULL,
    orientation  INTEGER NOT NULL,
    opened_at    BIGINT  NOT NULL
);
CREATE INDEX idx_merchant_stands_map ON merchant_stands (map_id);

-- Succès des personnages (EMU129-62). achievement_id, objective_id : numéros du fichier lang « achievements » du
-- client. earned_at : moment où le succès a été obtenu, en millisecondes depuis 1970. reward_claimed : sa récompense a
-- été reçue, ou il n'en a pas.
CREATE TABLE character_achievements (
    character_id   INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    achievement_id INTEGER NOT NULL CHECK (achievement_id > 0),
    earned_at      BIGINT  NOT NULL,
    reward_claimed BOOLEAN NOT NULL,
    PRIMARY KEY (character_id, achievement_id)
);

-- Progression des objectifs commencés.
CREATE TABLE character_achievement_objectives (
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    objective_id INTEGER NOT NULL CHECK (objective_id > 0),
    progress     INTEGER NOT NULL CHECK (progress > 0),
    PRIMARY KEY (character_id, objective_id)
);

-- Objets portés par les dragodindes équipées. Comme pour les sacs, le modèle des objets vit dans la base monde.
CREATE TABLE mount_items (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    mount_id    INTEGER NOT NULL REFERENCES mounts (id) ON DELETE CASCADE,
    template_id INTEGER NOT NULL,
    quantity    INTEGER NOT NULL CHECK (quantity > 0)
);
CREATE INDEX idx_mount_items_mount ON mount_items (mount_id);

-- Effets d'un objet, dans l'ordre du client, comme pour les objets des personnages.
CREATE TABLE mount_item_effects (
    item_id    INTEGER NOT NULL REFERENCES mount_items (id) ON DELETE CASCADE,
    position   INTEGER NOT NULL,
    effect_id  INTEGER NOT NULL,
    min_value  INTEGER NOT NULL,
    max_value  INTEGER NOT NULL,
    text_value TEXT    NOT NULL DEFAULT '',
    PRIMARY KEY (item_id, position),
    CHECK (min_value <= max_value)
);

-- Guildes (EMU129-12). name_key : le nom en minuscules ; deux guildes ne diffèrent jamais que par leurs majuscules.
-- prospecting, wisdom, pods, tax_collectors : caractéristiques des percepteurs, déjà améliorées. note, information :
-- textes de la fenêtre de guilde ; *_at en millisecondes depuis 1970. size_waived : un maître du jeu dispense la guilde
-- du nombre minimal de membres.
CREATE TABLE guilds (
    id                 INTEGER PRIMARY KEY AUTOINCREMENT,
    name               TEXT    NOT NULL,
    name_key           TEXT    NOT NULL UNIQUE,
    background         INTEGER NOT NULL,
    background_color   INTEGER NOT NULL,
    symbol             INTEGER NOT NULL,
    symbol_color       INTEGER NOT NULL,
    experience         BIGINT  NOT NULL DEFAULT 0 CHECK (experience >= 0),
    prospecting        INTEGER NOT NULL,
    wisdom             INTEGER NOT NULL,
    pods               INTEGER NOT NULL,
    tax_collectors     INTEGER NOT NULL,
    note               TEXT    NOT NULL DEFAULT '',
    note_author        TEXT    NOT NULL DEFAULT '',
    note_at            BIGINT  NOT NULL DEFAULT 0,
    information        TEXT    NOT NULL DEFAULT '',
    information_author TEXT    NOT NULL DEFAULT '',
    information_at     BIGINT  NOT NULL DEFAULT 0,
    size_waived        BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (background, background_color, symbol, symbol_color)
);

-- Un personnage a une guilde au plus. rank_id : numéro du fichier lang « ranks » du client, 1 pour le meneur.
-- rights : somme de bits du client. experience_percent : part de l'expérience de combat donnée à la guilde.
CREATE TABLE guild_members (
    character_id       INTEGER PRIMARY KEY REFERENCES characters (id) ON DELETE CASCADE,
    guild_id           INTEGER NOT NULL REFERENCES guilds (id) ON DELETE CASCADE,
    rank_id            INTEGER NOT NULL,
    rights             INTEGER NOT NULL,
    experience_percent INTEGER NOT NULL CHECK (experience_percent BETWEEN 0 AND 90),
    experience_given   BIGINT  NOT NULL DEFAULT 0 CHECK (experience_given >= 0)
);
CREATE INDEX idx_guild_members_guild ON guild_members (guild_id);

-- Sorts des percepteurs améliorés ; un sort absent est au niveau 0.
CREATE TABLE guild_spells (
    guild_id INTEGER NOT NULL REFERENCES guilds (id) ON DELETE CASCADE,
    spell_id INTEGER NOT NULL,
    level    INTEGER NOT NULL CHECK (level > 0),
    PRIMARY KEY (guild_id, spell_id)
);

-- Rangs que le meneur a renommés.
CREATE TABLE guild_rank_names (
    guild_id INTEGER NOT NULL REFERENCES guilds (id) ON DELETE CASCADE,
    rank_id  INTEGER NOT NULL,
    name     TEXT    NOT NULL,
    PRIMARY KEY (guild_id, rank_id)
);

-- Percepteurs de guilde (EMU129-17). first_name, last_name : numéros du fichier lang « names » du client. owner_id,
-- owner_name : qui l'a posé ; il garde ce nom même si ce personnage est supprimé. hired_at : en millisecondes depuis
-- 1970. experience, kamas : récoltés, pas encore relevés.
CREATE TABLE tax_collectors (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    guild_id   INTEGER NOT NULL REFERENCES guilds (id) ON DELETE CASCADE,
    first_name INTEGER NOT NULL,
    last_name  INTEGER NOT NULL,
    owner_id   INTEGER NOT NULL,
    owner_name TEXT    NOT NULL,
    map_id     INTEGER NOT NULL UNIQUE,
    cell_id    INTEGER NOT NULL,
    hired_at   BIGINT  NOT NULL,
    experience BIGINT  NOT NULL DEFAULT 0 CHECK (experience >= 0),
    kamas      BIGINT  NOT NULL DEFAULT 0 CHECK (kamas >= 0)
);
CREATE INDEX idx_tax_collectors_guild ON tax_collectors (guild_id);

-- Objets récoltés.
CREATE TABLE tax_collector_items (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    tax_collector_id INTEGER NOT NULL REFERENCES tax_collectors (id) ON DELETE CASCADE,
    template_id      INTEGER NOT NULL,
    quantity         INTEGER NOT NULL CHECK (quantity > 0)
);
CREATE INDEX idx_tax_collector_items_collector ON tax_collector_items (tax_collector_id);

-- Effets d'un objet récolté, dans l'ordre du client.
CREATE TABLE tax_collector_item_effects (
    item_id    INTEGER NOT NULL REFERENCES tax_collector_items (id) ON DELETE CASCADE,
    position   INTEGER NOT NULL,
    effect_id  INTEGER NOT NULL,
    min_value  INTEGER NOT NULL,
    max_value  INTEGER NOT NULL,
    text_value TEXT    NOT NULL DEFAULT '',
    PRIMARY KEY (item_id, position)
);

-- Cartes où un percepteur vient de partir : aucun autre ne s'y pose avant ends_at (millisecondes depuis 1970).
CREATE TABLE tax_collector_rests (
    map_id  INTEGER PRIMARY KEY,
    ends_at BIGINT  NOT NULL
);

-- Maisons des joueurs (EMU129-21, EMU129-173, EMU129-174). house_id, map_id : dans la base monde. Une maison sans ligne
-- ici est abandonnée. sale_price : 0 si elle n'est pas à vendre. code : celui de la porte ou du coffre, vide sans code.
CREATE TABLE owned_houses (
    house_id     INTEGER PRIMARY KEY,
    account_id   INTEGER NOT NULL UNIQUE,
    sale_price   BIGINT  NOT NULL DEFAULT 0 CHECK (sale_price >= 0),
    code         TEXT    NOT NULL DEFAULT '',
    guild_id     INTEGER REFERENCES guilds (id) ON DELETE SET NULL,
    guild_rights INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX idx_owned_houses_guild ON owned_houses (guild_id);

-- Les coffres déjà ouverts ou verrouillés ; ils disparaissent quand la maison change de propriétaire.
CREATE TABLE house_chests (
    id       INTEGER PRIMARY KEY AUTOINCREMENT,
    house_id INTEGER NOT NULL REFERENCES owned_houses (house_id) ON DELETE CASCADE,
    map_id   INTEGER NOT NULL,
    cell_id  INTEGER NOT NULL,
    kamas    BIGINT  NOT NULL DEFAULT 0 CHECK (kamas >= 0),
    code     TEXT    NOT NULL DEFAULT '',
    UNIQUE (map_id, cell_id)
);
CREATE INDEX idx_house_chests_house ON house_chests (house_id);

CREATE TABLE house_chest_items (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    chest_id    INTEGER NOT NULL REFERENCES house_chests (id) ON DELETE CASCADE,
    template_id INTEGER NOT NULL,
    quantity    INTEGER NOT NULL CHECK (quantity > 0)
);
CREATE INDEX idx_house_chest_items_chest ON house_chest_items (chest_id);

-- Effets d'un objet du coffre, dans l'ordre du client.
CREATE TABLE house_chest_item_effects (
    item_id    INTEGER NOT NULL REFERENCES house_chest_items (id) ON DELETE CASCADE,
    position   INTEGER NOT NULL,
    effect_id  INTEGER NOT NULL,
    min_value  INTEGER NOT NULL,
    max_value  INTEGER NOT NULL,
    text_value TEXT    NOT NULL DEFAULT '',
    PRIMARY KEY (item_id, position)
);

-- Maisons vendues pendant l'absence de leur propriétaire : il l'apprend à sa connexion.
CREATE TABLE house_sale_notices (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    account_id INTEGER NOT NULL,
    price      BIGINT  NOT NULL,
    buyer_name TEXT    NOT NULL
);

-- Objets d'élevage posés par les joueurs dans les enclos ; l'enclos et le modèle vivent dans la base monde.
CREATE TABLE mount_park_objects (
    map_id      INTEGER NOT NULL,
    cell_id     INTEGER NOT NULL,
    template_id INTEGER NOT NULL,
    owner_id    BIGINT  NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    durability  INTEGER NOT NULL CHECK (durability > 0),
    PRIMARY KEY (map_id, cell_id)
);

-- Mariages (EMU129-196). Une ligne par couple ; le mariage disparaît avec l'un des deux personnages.
CREATE TABLE marriages (
    first_character_id  INTEGER NOT NULL PRIMARY KEY REFERENCES characters (id) ON DELETE CASCADE,
    second_character_id INTEGER NOT NULL UNIQUE REFERENCES characters (id) ON DELETE CASCADE,
    CHECK (first_character_id <> second_character_id)
);

-- Enclos et maisons de guilde (EMU129-26). map_id : l'enclos, dans la base monde. Un enclos privé sans ligne ici n'est
-- à personne. sale_price : 0 s'il n'est pas à vendre.
CREATE TABLE owned_mount_parks (
    map_id     INTEGER PRIMARY KEY,
    guild_id   INTEGER NOT NULL REFERENCES guilds (id) ON DELETE CASCADE,
    sale_price BIGINT  NOT NULL DEFAULT 0 CHECK (sale_price >= 0)
);
CREATE INDEX idx_owned_mount_parks_guild ON owned_mount_parks (guild_id);

-- Enclos vendus pendant l'absence du meneur qui a touché le prix : il l'apprend à sa connexion.
CREATE TABLE mount_park_sale_notices (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    account_id INTEGER NOT NULL,
    price      BIGINT  NOT NULL,
    guild_name TEXT    NOT NULL
);

-- Prismes (EMU129-23). Un prisme par zone ; ceux des villages y restent toujours, neutres (0) tant qu'aucune cité ne
-- les a pris.
CREATE TABLE prisms (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    sub_area_id INTEGER NOT NULL UNIQUE,
    alignment   INTEGER NOT NULL CHECK (alignment IN (0, 1, 2)),
    map_id      INTEGER NOT NULL,
    cell_id     INTEGER NOT NULL,
    honour      INTEGER NOT NULL DEFAULT 0 CHECK (honour >= 0),
    placed_at   INTEGER NOT NULL
);

-- Attitudes apprises par les personnages (EMU129-188). « S'asseoir » (1) n'y est pas : tous la connaissent.
CREATE TABLE character_emotes (
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    emote_id     INTEGER NOT NULL CHECK (emote_id BETWEEN 2 AND 32),
    PRIMARY KEY (character_id, emote_id)
);

-- Traques (EMU129-179). Le dernier contrat de chaque chasseur sur chaque cible ; il disparaît avec l'un des deux
-- personnages.
CREATE TABLE hunts (
    hunter_id  INTEGER     NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    target_id  INTEGER     NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    started_at INTEGER     NOT NULL,
    outcome    VARCHAR(10) NOT NULL CHECK (outcome IN ('RUNNING', 'WON', 'LOST', 'ABANDONED')),
    PRIMARY KEY (hunter_id, target_id),
    CHECK (hunter_id <> target_id)
);

-- Zaaps découverts par chaque personnage (EMU129-204). map_id -1 : il les connaît tous.
CREATE TABLE character_zaaps (
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    map_id       INTEGER NOT NULL,
    PRIMARY KEY (character_id, map_id)
);

-- Personnages qui ont vu l'introduction du jeu (EMU129-207).
CREATE TABLE character_introductions (
    character_id INTEGER NOT NULL PRIMARY KEY REFERENCES characters (id) ON DELETE CASCADE
);

-- Cagnottes des roues de la foire (EMU129-210), par réponse de PNJ qui les met en jeu.
CREATE TABLE jackpots (
    answer_id INTEGER NOT NULL PRIMARY KEY,
    kamas     BIGINT  NOT NULL CHECK (kamas >= 0)
);

-- Joueurs enfermés dans la prison d'une cité (EMU129-223). since : début de la peine, en millisecondes ; le grade
-- d'alors en fixe la durée.
CREATE TABLE prisoners (
    character_id INTEGER     NOT NULL PRIMARY KEY REFERENCES characters (id) ON DELETE CASCADE,
    city         VARCHAR(20) NOT NULL,
    grade        INTEGER     NOT NULL,
    since        BIGINT      NOT NULL
);

-- Comptes qui ne veulent pas être prévenus quand un ami se connecte (EMU129-236).
CREATE TABLE declined_friend_alerts (
    account_id INTEGER NOT NULL PRIMARY KEY
);

-- Un village de conquête n'a pas de prisme (EMU129-255) : la sauvegarde ne garde que la cité qui l'a pris.
-- Sans ligne, il est à la cité qui le tient au départ.
CREATE TABLE village_owners (
    sub_area_id INTEGER NOT NULL PRIMARY KEY,
    alignment   INTEGER NOT NULL CHECK (alignment IN (1, 2))
);

-- Les kamas de la banque quittent la table des comptes. L'ancienne colonne accounts.bank_kamas n'est plus lue :
-- elle reste en place pour permettre un retour arrière.
CREATE TABLE bank_kamas (
    account_id INTEGER NOT NULL PRIMARY KEY,
    kamas      BIGINT  NOT NULL CHECK (kamas >= 0)
);

-- Commandes du tchat réglables sans toucher au code (EMU129-264), sur le modèle de la table commands d'iCore. Relue à
-- chaque commande : un changement s'applique tout de suite. Les commandes du code (!help, !admin) passent avant.
CREATE TABLE chat_commands (
    name        VARCHAR(40)   NOT NULL PRIMARY KEY,  -- tapé après « ! », majuscules indifférentes
    description VARCHAR(200)  NOT NULL DEFAULT '',  -- montrée par !help
    actions     VARCHAR(1000) NOT NULL,  -- séparées par « ; » : TELEPORT <carte> <cellule>, MESSAGE <texte>
    conditions  VARCHAR(255)  NOT NULL DEFAULT '',  -- comme celles des objets : PL>19, PX=1 (maître du jeu)…
    price       INTEGER       NOT NULL DEFAULT 0 CHECK (price >= 0)  -- en kamas
);

-- Objets des personnages. Le modèle vit dans la base monde : pas de clé étrangère possible, le serveur ignore au
-- chargement un objet dont le modèle n'existe plus. position : emplacement où l'objet est porté (numéro du client : 0
-- amulette, 1 arme…), NULL dans le sac.
CREATE TABLE character_items (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    template_id  INTEGER NOT NULL,
    quantity     INTEGER NOT NULL CHECK (quantity > 0),
    position     INTEGER CHECK (position BETWEEN 0 AND 15 OR position IN (20, 22, 25)),
    CHECK (position IS NULL OR quantity = 1)
);
CREATE INDEX idx_character_items_character ON character_items (character_id);
CREATE UNIQUE INDEX uq_character_items_position ON character_items (character_id, position);

-- Effets d'un objet, dans l'ordre du client : une caractéristique tirée (min = max) ou une fourchette.
CREATE TABLE character_item_effects (
    item_id    INTEGER NOT NULL REFERENCES character_items (id) ON DELETE CASCADE,
    position   INTEGER NOT NULL,
    effect_id  INTEGER NOT NULL,
    min_value  INTEGER NOT NULL,
    max_value  INTEGER NOT NULL,
    text_value TEXT    NOT NULL DEFAULT '',
    PRIMARY KEY (item_id, position),
    CHECK (min_value <= max_value)
);

-- Personnages dont le joueur a masqué la page publique du site (EMU129-324) ; sans ligne, elle est visible.
CREATE TABLE hidden_profiles (
    character_id INTEGER NOT NULL PRIMARY KEY REFERENCES characters (id) ON DELETE CASCADE
);

-- Ce que les modules de gameplay (Temporis…) retiennent d'un personnage : une valeur par ligne, que seul le module
-- comprend (EMU129-299).
CREATE TABLE module_data (
    character_id INTEGER      NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    module       VARCHAR(40)  NOT NULL,
    name         VARCHAR(60)  NOT NULL,
    value        VARCHAR(200) NOT NULL,
    PRIMARY KEY (character_id, module, name)
);

-- Ce que les modules de gameplay retiennent pour tout le serveur, sans personnage : une valeur par ligne (EMU129-384).
CREATE TABLE module_shared_data (
    module VARCHAR(40)  NOT NULL,
    name   VARCHAR(60)  NOT NULL,
    value  VARCHAR(200) NOT NULL,
    PRIMARY KEY (module, name)
);

-- La carte du zaap du Duty Free.
INSERT INTO chat_commands (name, description, actions) VALUES
    ('shop', 'aller au Duty Free', 'TELEPORT 10114 239');
