-- Points de vie qui manquent à chaque personnage pour être en pleine santé (0 : pleine santé). La vie actuelle
-- en découle avec la vie maximale, qui dépend du niveau, de la vitalité et de l'équipement.
ALTER TABLE characters ADD COLUMN life_lost INTEGER NOT NULL DEFAULT 0 CHECK (life_lost >= 0);
