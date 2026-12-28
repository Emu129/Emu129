-- Enclos et maisons de guilde (EMU129-26). Seul le type des identifiants diffère de la version PostgreSQL.
-- map_id : l'enclos, dans la base monde. Un enclos privé sans ligne ici n'est à personne.
-- sale_price : 0 s'il n'est pas à vendre.
CREATE TABLE owned_mount_parks (
    map_id     INTEGER PRIMARY KEY,
    guild_id   INTEGER NOT NULL REFERENCES guilds (id) ON DELETE CASCADE,
    sale_price BIGINT NOT NULL DEFAULT 0 CHECK (sale_price >= 0)
);

CREATE INDEX idx_owned_mount_parks_guild ON owned_mount_parks (guild_id);

-- Enclos vendus pendant l'absence du meneur qui a touché le prix : il l'apprend à sa connexion.
CREATE TABLE mount_park_sale_notices (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    account_id INTEGER NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    price      BIGINT NOT NULL,
    guild_name TEXT   NOT NULL
);

-- guild_id : la guilde avec qui le propriétaire partage sa maison ; guild_rights : somme de bits du client.
ALTER TABLE owned_houses ADD COLUMN guild_id INTEGER REFERENCES guilds (id) ON DELETE SET NULL;
ALTER TABLE owned_houses ADD COLUMN guild_rights INTEGER NOT NULL DEFAULT 0;

CREATE INDEX idx_owned_houses_guild ON owned_houses (guild_id);
