-- Les comptes sont communs à tous les serveurs de jeu, chaque serveur garde sa propre sauvegarde (EMU129-246).
-- Un compte n'est plus qu'un identifiant pour les données de jeu : il peut vivre dans une autre base.
-- SQLite ne sait pas retirer une clé étrangère. On suit la procédure de sa documentation (« Making Other Kinds Of
-- Table Schema Changes ») : la contrainte ne change rien aux lignes stockées, seul le texte du schéma est corrigé.
PRAGMA writable_schema = ON;
UPDATE sqlite_master
SET sql = REPLACE(sql, ' REFERENCES accounts (id) ON DELETE CASCADE', '')
WHERE type = 'table'
  AND name IN ('characters', 'account_contacts', 'bank_items', 'auction_listings', 'auction_notices', 'owned_houses',
               'house_sale_notices', 'mount_park_sale_notices', 'declined_friend_alerts');
PRAGMA writable_schema = RESET;

-- Les kamas de la banque quittent la table des comptes. L'ancienne colonne accounts.bank_kamas n'est plus lue :
-- elle reste en place pour permettre un retour arrière.
CREATE TABLE bank_kamas (
    account_id INTEGER NOT NULL PRIMARY KEY,
    kamas      BIGINT  NOT NULL CHECK (kamas >= 0)
);

INSERT INTO bank_kamas (account_id, kamas) SELECT id, bank_kamas FROM accounts WHERE bank_kamas > 0;
