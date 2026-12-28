-- Liaisons à sens unique entre zaaps (EMU129-264) : la liste du zaap de départ propose aussi celui d'arrivée, gratuitement
-- et sans l'avoir découvert, même dans une autre super-zone. Le retour n'est pas proposé.
CREATE TABLE waypoint_links (
    map_id        INTEGER NOT NULL REFERENCES waypoints (map_id),
    target_map_id INTEGER NOT NULL REFERENCES waypoints (map_id),
    PRIMARY KEY (map_id, target_map_id)
);

-- Du Duty Free vers Incarnam (sortie du temple, 1,3) et le village d'Amakna (-2,0). On y vient par « !shop ».
INSERT INTO waypoint_links (map_id, target_map_id) VALUES
    (10114, 10297),
    (10114, 951);
