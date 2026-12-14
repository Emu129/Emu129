-- Point de sauvegarde de chaque personnage (zaap où il s'est sauvegardé), où il revient après une défaite.
-- Vide tant qu'il ne s'est sauvegardé nulle part : il revient alors à la position de départ des personnages.
ALTER TABLE characters ADD COLUMN save_map_id INTEGER;
ALTER TABLE characters ADD COLUMN save_cell_id INTEGER;
