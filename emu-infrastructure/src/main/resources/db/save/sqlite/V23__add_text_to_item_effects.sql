-- Nom porté par un effet : l'artisan qui a signé l'objet (« Fabriqué par », « Modifié par »).
ALTER TABLE character_item_effects ADD COLUMN text_value TEXT NOT NULL DEFAULT '';
ALTER TABLE bank_item_effects ADD COLUMN text_value TEXT NOT NULL DEFAULT '';
ALTER TABLE item_shortcut_effects ADD COLUMN text_value TEXT NOT NULL DEFAULT '';
ALTER TABLE equipment_set_effects ADD COLUMN text_value TEXT NOT NULL DEFAULT '';
ALTER TABLE auction_listing_effects ADD COLUMN text_value TEXT NOT NULL DEFAULT '';
ALTER TABLE shop_item_effects ADD COLUMN text_value TEXT NOT NULL DEFAULT '';
