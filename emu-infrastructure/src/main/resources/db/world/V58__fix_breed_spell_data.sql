-- Esprit Félin : « une attaque rapprochée infligeant des dégâts de Terre mais pouvant se retourner contre son
-- lanceur » (description du client). Le second coup, une fois sur deux, touche donc le lanceur et non la cible.
UPDATE spell_effects SET targets = 32 WHERE spell_id = 108 AND position = 1 AND effect_id = 97 AND chance = 50;

-- Glyphe d'Aveuglement (et celui du Dopeul Féca) : la durée manque au niveau 1 dans le client, alors que tous les
-- autres niveaux durent 3 tours. Le glyphe disparaissait avant que quiconque y commence son tour.
UPDATE spell_effects SET duration = 3 WHERE spell_id IN (12, 2034) AND grade = 1 AND effect_id = 401 AND duration = 0;
