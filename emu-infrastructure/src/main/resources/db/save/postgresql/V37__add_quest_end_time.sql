-- Moment où le personnage a fini la quête, en millisecondes depuis 1970, pour celles qui se refont ; 0 : pas finie, ou
-- finie avant que ce moment soit retenu.
ALTER TABLE character_quests ADD COLUMN finished_at BIGINT NOT NULL DEFAULT 0;
