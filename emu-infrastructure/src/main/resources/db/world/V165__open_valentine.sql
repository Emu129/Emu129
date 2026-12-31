-- La Sain Ballotin (EMU129-355) : Ballotin le Bouftou prend la place des Bouftous et donne la rosissure à qui le vainc.
-- Zones : le coin des Bouftous, le berceau de Tainéla et les alentours d'Astrub. Les 40 en prospection viennent de l'annonce
-- de Dofus Retro en 2025 ; les quinze combats, de guides plus récents, faute de source Retro.
INSERT INTO event_monsters (event, sub_area_id, monster_id, replacement_id) VALUES
    ('VALENTINE', 5, 101, 1232),
    ('VALENTINE', 30, 101, 1232),
    ('VALENTINE', 92, 101, 1232),
    ('VALENTINE', 173, 101, 1232),
    ('VALENTINE', 278, 101, 1232);

-- Une transformation, comme les malédictions d'Halouine, et non un objet du butin.
INSERT INTO monster_curses (monster_id, item_template_id) VALUES (1232, 9491);
UPDATE item_templates SET type_id = 27 WHERE id = 9491;
INSERT INTO item_template_effects (template_id, position, effect_id, min_value, max_value) VALUES
    (9491, 0, 811, 15, 15),
    (9491, 1, 176, 40, 40);
DELETE FROM monster_drops WHERE monster_id = 1232 AND item_template_id = 9491;
