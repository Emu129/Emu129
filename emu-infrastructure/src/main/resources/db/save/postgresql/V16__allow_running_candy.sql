-- Friandise en cours : un objet à l'emplacement 25 du client, que l'ancienne contrainte refusait.
ALTER TABLE character_items DROP CONSTRAINT character_items_position_check;
ALTER TABLE character_items ADD CONSTRAINT character_items_position_check
    CHECK (position BETWEEN 0 AND 15 OR position = 25);
