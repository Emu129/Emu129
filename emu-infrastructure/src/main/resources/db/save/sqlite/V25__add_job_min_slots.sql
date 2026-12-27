-- Nombre d'ingrédients en dessous duquel un artisan ne propose pas ses services.
ALTER TABLE character_jobs ADD COLUMN min_slots INTEGER NOT NULL DEFAULT 2;
