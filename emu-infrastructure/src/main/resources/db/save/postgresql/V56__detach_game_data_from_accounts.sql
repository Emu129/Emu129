-- Les comptes sont communs à tous les serveurs de jeu, chaque serveur garde sa propre sauvegarde (EMU129-246).
-- Un compte n'est plus qu'un identifiant pour les données de jeu : il peut vivre dans une autre base.
ALTER TABLE characters DROP CONSTRAINT IF EXISTS characters_account_id_fkey;
ALTER TABLE account_contacts DROP CONSTRAINT IF EXISTS account_contacts_account_id_fkey;
ALTER TABLE account_contacts DROP CONSTRAINT IF EXISTS account_contacts_contact_account_id_fkey;
ALTER TABLE bank_items DROP CONSTRAINT IF EXISTS bank_items_account_id_fkey;
ALTER TABLE auction_listings DROP CONSTRAINT IF EXISTS auction_listings_account_id_fkey;
ALTER TABLE auction_notices DROP CONSTRAINT IF EXISTS auction_notices_account_id_fkey;
ALTER TABLE owned_houses DROP CONSTRAINT IF EXISTS owned_houses_account_id_fkey;
ALTER TABLE house_sale_notices DROP CONSTRAINT IF EXISTS house_sale_notices_account_id_fkey;
ALTER TABLE mount_park_sale_notices DROP CONSTRAINT IF EXISTS mount_park_sale_notices_account_id_fkey;
ALTER TABLE declined_friend_alerts DROP CONSTRAINT IF EXISTS declined_friend_alerts_account_id_fkey;

-- Les kamas de la banque quittent la table des comptes. L'ancienne colonne accounts.bank_kamas n'est plus lue :
-- elle reste en place pour permettre un retour arrière.
CREATE TABLE bank_kamas (
    account_id BIGINT NOT NULL PRIMARY KEY,
    kamas      BIGINT NOT NULL CHECK (kamas >= 0)
);

INSERT INTO bank_kamas (account_id, kamas) SELECT id, bank_kamas FROM accounts WHERE bank_kamas > 0;
