-- Ce que vendent les PNJ marchands, dans l'ordre de leur étal. Le prix est celui du modèle d'objet ;
-- un PNJ marchand rachète n'importe quel objet pour le dixième de ce prix.
CREATE TABLE npc_sales (
    npc_template_id  INTEGER NOT NULL REFERENCES npc_templates (id),
    position         INTEGER NOT NULL,
    item_template_id INTEGER NOT NULL REFERENCES item_templates (id),
    PRIMARY KEY (npc_template_id, position),
    UNIQUE (npc_template_id, item_template_id)
);
