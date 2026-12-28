-- Commandes du tchat réglables sans toucher au code (EMU129-264), sur le modèle de la table commands d'iCore. Relue à
-- chaque commande : un changement s'applique tout de suite. Les commandes du code (!help, !admin, !titre) passent avant.
CREATE TABLE chat_commands (
    name        VARCHAR(40)   NOT NULL PRIMARY KEY,         -- tapé après « ! », majuscules indifférentes
    description VARCHAR(200)  NOT NULL DEFAULT '',          -- montrée par !help
    actions     VARCHAR(1000) NOT NULL,                     -- séparées par « ; » : TELEPORT <carte> <cellule>, MESSAGE <texte>
    conditions  VARCHAR(255)  NOT NULL DEFAULT '',          -- comme celles des objets : PL>19, PX=1 (maître du jeu)…
    price       INTEGER       NOT NULL DEFAULT 0 CHECK (price >= 0) -- en kamas
);

-- La carte du zaap du Duty Free.
INSERT INTO chat_commands (name, description, actions) VALUES
    ('shop', 'aller au Duty Free', 'TELEPORT 10114 239');
