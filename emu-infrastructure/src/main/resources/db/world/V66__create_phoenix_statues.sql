-- Statues de phénix (dessin 542 des cartes du client) : un fantôme qui en touche une revient à la vie.
-- arrival_cell_id : où arrive une âme libérée, à quelques pas de la statue ; vide pour les statues enfermées dans un
-- donjon, une prison ou un bâtiment, où l'on n'envoie personne.
CREATE TABLE phoenix_statues (
    map_id          INTEGER NOT NULL PRIMARY KEY REFERENCES maps (id),
    cell_id         INTEGER NOT NULL,
    arrival_cell_id INTEGER
);

INSERT INTO phoenix_statues (map_id, cell_id, arrival_cell_id) VALUES
    (268, 279, 366),
    (270, 279, 366),
    (844, 70, 96),
    (999, 223, NULL),
    (1118, 309, 396),
    (3360, 311, 398),
    (5717, 224, 311),
    (7796, 344, NULL),
    (7910, 226, 313),
    (8054, 267, 354),
    (8288, 142, NULL),
    (8316, 281, NULL),
    (8320, 251, NULL),
    (8534, 252, 339),
    (9227, 340, 427),
    (9398, 253, NULL),
    (9536, 152, 239),
    (9539, 224, 311),
    (9558, 251, NULL),
    (10114, 148, 235),
    (10347, 239, 326),
    (10430, 239, 326),
    (10590, 162, 249),
    (10672, 79, 166),
    (11877, 309, NULL);
