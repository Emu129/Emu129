-- Cagnottes des roues de la foire (EMU129-210), par réponse de PNJ qui les met en jeu.
CREATE TABLE jackpots (
    answer_id INTEGER NOT NULL PRIMARY KEY,
    kamas     BIGINT  NOT NULL CHECK (kamas >= 0)
);
