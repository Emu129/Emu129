-- Énergie des personnages : à 0, ils sont une tombe (TOMB) puis un fantôme (GHOST).
ALTER TABLE characters ADD COLUMN energy INTEGER NOT NULL DEFAULT 10000 CHECK (energy BETWEEN 0 AND 10000);
ALTER TABLE characters ADD COLUMN life_state VARCHAR(5) NOT NULL DEFAULT 'ALIVE'
    CHECK (life_state IN ('ALIVE', 'TOMB', 'GHOST'));
