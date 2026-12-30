-- Réglages des bots de ce serveur, un par ligne. Sans ligne, ils sont coupés.
CREATE TABLE bot_settings (
    name  VARCHAR(40) NOT NULL PRIMARY KEY,
    value TEXT        NOT NULL
);
