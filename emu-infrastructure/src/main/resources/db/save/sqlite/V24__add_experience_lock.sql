-- Verrou d'expérience : tant qu'il est mis, le personnage ne gagne plus d'expérience.
ALTER TABLE characters ADD COLUMN experience_locked BOOLEAN NOT NULL DEFAULT FALSE;
