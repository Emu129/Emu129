-- Ce que les modules de gameplay retiennent pour tout le serveur, sans personnage : une valeur par ligne (EMU129-384).
CREATE TABLE module_shared_data (
    module VARCHAR(40) NOT NULL,
    name VARCHAR(60) NOT NULL,
    value VARCHAR(200) NOT NULL,
    PRIMARY KEY (module, name)
);
