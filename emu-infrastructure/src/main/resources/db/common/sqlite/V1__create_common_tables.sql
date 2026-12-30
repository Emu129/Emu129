-- Tables communes à tous les serveurs de jeu (EMU129-408) : les comptes et l'écran de connexion.

CREATE TABLE accounts (
    id                INTEGER      PRIMARY KEY AUTOINCREMENT,
    username          VARCHAR(32)  NOT NULL UNIQUE,
    password_hash     VARCHAR(100) NOT NULL,
    nickname          VARCHAR(32)  NOT NULL,
    secret_question   VARCHAR(100) NOT NULL DEFAULT '',
    secret_answer     VARCHAR(100) NOT NULL DEFAULT '',
    game_master_level INTEGER      NOT NULL DEFAULT 0,
    banned            BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Écran de connexion du client : news (liste de droite) et encarts du bas. Le serveur les sert sur /dofus/news.xml et
-- /dofus/banners.txt.
CREATE TABLE login_news (
    id           INTEGER      PRIMARY KEY AUTOINCREMENT,
    title        VARCHAR(200) NOT NULL,
    link         VARCHAR(500) NOT NULL DEFAULT '',  -- page ouverte au clic ; vide pour aucune
    icon         VARCHAR(500) NOT NULL DEFAULT '',  -- adresse d'une image à côté du titre ; vide pour aucune
    published_on DATE         NOT NULL DEFAULT CURRENT_DATE
);

-- Encarts du bas : image de clips/gifts du client (ou adresse http), texte au survol et lien au clic.
-- Sans encart, le client affiche ses œufs de Dofus.
CREATE TABLE login_banners (
    id          INTEGER      PRIMARY KEY AUTOINCREMENT,
    position    INTEGER      NOT NULL DEFAULT 0,
    image       VARCHAR(500) NOT NULL,
    description VARCHAR(500) NOT NULL DEFAULT '',
    link        VARCHAR(500) NOT NULL DEFAULT ''
);

-- « Rester connecté » dans l'Uplauncher. Seule l'empreinte SHA-256 de la clé est gardée ; expires_at est en secondes.
CREATE TABLE remembered_logins (
    key_hash   CHAR(64) NOT NULL PRIMARY KEY,
    account_id INTEGER  NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    expires_at BIGINT   NOT NULL
);
CREATE INDEX idx_remembered_logins_account ON remembered_logins (account_id);

-- Combien de personnages un compte a sur chaque serveur de jeu : le serveur de connexion le sait même quand un serveur
-- de jeu est éteint (EMU129-266). Chaque serveur de jeu tient ses lignes à jour.
CREATE TABLE character_counts (
    server_id  INTEGER NOT NULL,
    account_id INTEGER NOT NULL,
    characters INTEGER NOT NULL CHECK (characters > 0),
    PRIMARY KEY (server_id, account_id)
);

-- Dernière entrée en jeu de chaque compte, montrée à la suivante (EMU129-307).
CREATE TABLE account_connections (
    account_id     INTEGER     NOT NULL PRIMARY KEY,
    connected_at   BIGINT      NOT NULL,  -- millisecondes depuis 1970
    masked_address VARCHAR(64) NOT NULL  -- jamais l'adresse entière : ***.***.***.214
);

-- Sessions du site, gardées au redémarrage du serveur. Seule l'empreinte SHA-256 du jeton est gardée ; expires_at est
-- en secondes.
CREATE TABLE web_sessions (
    token_hash CHAR(64) NOT NULL PRIMARY KEY,
    account_id INTEGER  NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    expires_at BIGINT   NOT NULL
);
CREATE INDEX idx_web_sessions_account ON web_sessions (account_id);

-- Fin de l'abonnement VIP de chaque compte (EMU129-345). Les maîtres du jeu sont VIP sans limite de temps, sans ligne
-- ici.
CREATE TABLE account_vip (
    account_id INTEGER NOT NULL PRIMARY KEY,
    expires_at INTEGER NOT NULL  -- millisecondes depuis 1970
);

INSERT INTO login_news (title) VALUES ('Bienvenue sur Emu129 ! Les news se gèrent dans la table login_news.');
