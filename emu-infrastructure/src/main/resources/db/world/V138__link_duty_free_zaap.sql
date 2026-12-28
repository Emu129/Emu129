-- Liaisons à sens unique entre zaaps (EMU129-264) : la liste du zaap de départ propose aussi celui d'arrivée, gratuitement
-- et sans l'avoir découvert, même dans une autre super-zone. Le retour n'est pas proposé.
CREATE TABLE waypoint_links (
    map_id        INTEGER NOT NULL REFERENCES waypoints (map_id),
    target_map_id INTEGER NOT NULL REFERENCES waypoints (map_id),
    PRIMARY KEY (map_id, target_map_id)
);

-- Du Duty Free vers tous les zaaps d'Incarnam et du continent amaknien. On y vient par « !shop ».
INSERT INTO waypoint_links (map_id, target_map_id)
SELECT 10114, map_id FROM waypoints WHERE map_id <> 10114;
