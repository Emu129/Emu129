-- Note personnelle sur un ami ou un ennemi, que seul le joueur qui l'a écrite peut lire.
ALTER TABLE account_contacts ADD COLUMN note VARCHAR(50) NOT NULL DEFAULT '';
