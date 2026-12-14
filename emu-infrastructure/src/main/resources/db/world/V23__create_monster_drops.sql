-- Objets que laissent les monstres vaincus. percent : chance de base pour une équipe à 100 de
-- prospection ; threshold : prospection d'équipe à atteindre pour que l'objet puisse tomber ;
-- max_per_fight : exemplaires au plus par combat, 0 sans limite.
CREATE TABLE monster_drops (
    monster_id       INTEGER       NOT NULL REFERENCES monsters (id),
    item_template_id INTEGER       NOT NULL REFERENCES item_templates (id),
    percent          DECIMAL(7, 3) NOT NULL CHECK (percent >= 0),
    threshold        INTEGER       NOT NULL CHECK (threshold >= 0),
    max_per_fight    INTEGER       NOT NULL CHECK (max_per_fight >= 0),
    PRIMARY KEY (monster_id, item_template_id)
);
