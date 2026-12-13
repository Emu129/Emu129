-- Cellules qui envoient sur une autre carte : bords de carte, portes, escaliers.
CREATE TABLE map_teleporters (
    map_id         INTEGER NOT NULL,
    cell_id        INTEGER NOT NULL,
    target_map_id  INTEGER NOT NULL,
    target_cell_id INTEGER NOT NULL,
    PRIMARY KEY (map_id, cell_id)
);
