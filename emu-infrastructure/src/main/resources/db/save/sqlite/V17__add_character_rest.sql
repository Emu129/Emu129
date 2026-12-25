-- Repos hors du jeu (EMU129-121) : moment où le personnage a quitté le jeu, en millisecondes depuis 1970. Sa vie
-- remonte depuis ce moment-là, au rythme d'un joueur debout. Vide en jeu, ou s'il est parti en plein combat.
ALTER TABLE characters ADD COLUMN rest_since BIGINT;
