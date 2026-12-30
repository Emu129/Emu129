-- Serveurs de jeu à remettre à zéro à leur prochain démarrage (commande NEWSEASON) : leur sauvegarde est archivée.
CREATE TABLE season_resets (
    server_id    INTEGER   NOT NULL PRIMARY KEY,
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
