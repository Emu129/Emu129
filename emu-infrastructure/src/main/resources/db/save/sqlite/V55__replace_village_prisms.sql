-- Un village de conquête n'a pas de prisme (EMU129-255) : la sauvegarde ne garde que la cité qui l'a pris.
-- Sans ligne, il est à la cité qui le tient au départ.
CREATE TABLE village_owners (
    sub_area_id INTEGER NOT NULL PRIMARY KEY,
    alignment   INTEGER NOT NULL CHECK (alignment IN (1, 2))
);
INSERT INTO village_owners (sub_area_id, alignment)
    SELECT sub_area_id, alignment FROM prisms
    WHERE sub_area_id IN (62, 76, 115, 116, 117, 118, 468) AND alignment IN (1, 2);
DELETE FROM prisms WHERE sub_area_id IN (62, 76, 115, 116, 117, 118, 468);
