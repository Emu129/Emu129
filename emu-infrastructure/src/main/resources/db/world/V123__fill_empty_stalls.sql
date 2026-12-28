-- Étals vides (EMU129-209) : ce que vendent, d'après StarLoco, trois marchands dont la fenêtre d'achat s'ouvrait sans
-- rien. Aucune source ne dit ce que vendaient les autres.
INSERT INTO npc_sales (npc_template_id, position, item_template_id) VALUES
    -- Uba Tessé : bocal, fiole à élément, grande fiole, tube longiforme, mains vertes.
    (166, 0, 1468), (166, 1, 1463), (166, 2, 1460), (166, 3, 1459), (166, 4, 1473),
    -- Milone Corichel : sertisseur.
    (277, 0, 491),
    -- Ze Krow : poudre d'artifice.
    (409, 0, 6601);
