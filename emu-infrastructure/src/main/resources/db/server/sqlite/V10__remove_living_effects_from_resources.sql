-- Les exemplaires déjà possédés de quatre ressources (Fragment d'Os, Moustache de Kolérat, Casque cassé et Epaulette de
-- Bwork) perdent les effets d'Obvijevan que leur modèle portait à tort (V167 de la base monde, EMU129-464). Ils
-- redeviennent identiques aux exemplaires neufs, et s'empilent avec eux.
DELETE FROM character_item_effects WHERE effect_id IN (971, 972, 973, 974)
    AND item_id IN (SELECT id FROM character_items WHERE template_id IN (2300, 2301, 3000, 3001));
DELETE FROM bank_item_effects WHERE effect_id IN (971, 972, 973, 974)
    AND item_id IN (SELECT id FROM bank_items WHERE template_id IN (2300, 2301, 3000, 3001));
DELETE FROM house_chest_item_effects WHERE effect_id IN (971, 972, 973, 974)
    AND item_id IN (SELECT id FROM house_chest_items WHERE template_id IN (2300, 2301, 3000, 3001));
DELETE FROM mount_item_effects WHERE effect_id IN (971, 972, 973, 974)
    AND item_id IN (SELECT id FROM mount_items WHERE template_id IN (2300, 2301, 3000, 3001));
DELETE FROM shop_item_effects WHERE effect_id IN (971, 972, 973, 974)
    AND item_id IN (SELECT id FROM shop_items WHERE template_id IN (2300, 2301, 3000, 3001));
DELETE FROM tax_collector_item_effects WHERE effect_id IN (971, 972, 973, 974)
    AND item_id IN (SELECT id FROM tax_collector_items WHERE template_id IN (2300, 2301, 3000, 3001));
DELETE FROM auction_listing_effects WHERE effect_id IN (971, 972, 973, 974)
    AND listing_id IN (SELECT id FROM auction_listings WHERE template_id IN (2300, 2301, 3000, 3001));
DELETE FROM item_shortcut_effects WHERE effect_id IN (971, 972, 973, 974)
    AND EXISTS (SELECT 1 FROM item_shortcuts shortcut
                WHERE shortcut.character_id = item_shortcut_effects.character_id
                  AND shortcut.position = item_shortcut_effects.position
                  AND shortcut.template_id IN (2300, 2301, 3000, 3001));
-- Les bots ne portent ni ne marquent ces ressources : elles n'avaient pas d'autre effet.
UPDATE bot_items SET effects = '' WHERE template_id IN (2300, 2301, 3000, 3001);
