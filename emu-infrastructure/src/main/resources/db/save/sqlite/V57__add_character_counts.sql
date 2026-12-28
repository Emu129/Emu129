-- Combien de personnages un compte a sur chaque serveur de jeu, dans la base commune des comptes : le serveur de
-- connexion le sait même quand un serveur de jeu est éteint (EMU129-266). Chaque serveur de jeu tient ses lignes à jour.
CREATE TABLE character_counts (
    server_id  INTEGER NOT NULL,
    account_id INTEGER NOT NULL,
    characters INTEGER NOT NULL CHECK (characters > 0),
    PRIMARY KEY (server_id, account_id)
);

-- Les lignes du serveur par défaut, en attendant que le jeu démarre et écrive les siennes.
INSERT INTO character_counts (server_id, account_id, characters)
SELECT 4007, account_id, COUNT(*) FROM characters GROUP BY account_id;
