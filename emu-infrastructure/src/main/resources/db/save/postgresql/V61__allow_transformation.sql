-- Transformation d'Halouine : un objet à l'emplacement 20 du client, que l'ancienne contrainte refusait.
ALTER TABLE character_items DROP CONSTRAINT character_items_position_check;
ALTER TABLE character_items ADD CONSTRAINT character_items_position_check
    CHECK (position BETWEEN 0 AND 15 OR position IN (20, 22, 25));
