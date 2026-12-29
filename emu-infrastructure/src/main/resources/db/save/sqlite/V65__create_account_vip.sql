-- Fin de l'abonnement VIP de chaque compte (EMU129-345). Dans la base commune des comptes.
-- Les maîtres du jeu sont VIP sans limite de temps, sans ligne ici.
CREATE TABLE account_vip (
    account_id INTEGER NOT NULL PRIMARY KEY,
    expires_at INTEGER NOT NULL    -- millisecondes depuis 1970
);
