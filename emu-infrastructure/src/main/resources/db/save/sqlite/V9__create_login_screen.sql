-- Écran de connexion du client : news (liste de droite) et encarts du bas. Seules les clés auto-incrémentées
-- diffèrent de la version PostgreSQL. Le serveur les sert sur /dofus/news.xml et /dofus/banners.txt.
CREATE TABLE login_news (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    title        VARCHAR(200) NOT NULL,
    link         VARCHAR(500) NOT NULL DEFAULT '',  -- page ouverte au clic ; vide pour aucune
    icon         VARCHAR(500) NOT NULL DEFAULT '',  -- adresse d'une image à côté du titre ; vide pour aucune
    published_on DATE         NOT NULL DEFAULT CURRENT_DATE
);

-- Encarts du bas : image de clips/gifts du client (ou adresse http), texte au survol et lien au clic.
-- Sans encart, le client affiche ses œufs de Dofus.
CREATE TABLE login_banners (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    position    INTEGER      NOT NULL DEFAULT 0,
    image       VARCHAR(500) NOT NULL,
    description VARCHAR(500) NOT NULL DEFAULT '',
    link        VARCHAR(500) NOT NULL DEFAULT ''
);

INSERT INTO login_news (title) VALUES ('Bienvenue sur Emu129 ! Les news se gèrent dans la table login_news.');
