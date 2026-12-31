-- Le maître du jeu qui a donné ou retiré des ogrines (EMU129-362) ; vide quand le compte a agi lui-même.
ALTER TABLE ogrine_movements ADD COLUMN author VARCHAR(32) NOT NULL DEFAULT '';
