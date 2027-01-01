-- EMU129-466 : des bonus allaient aussi aux ennemis pris dans la zone du sort. Drapeaux : voir V34_1.

-- Le client réserve ces sorts de zone aux alliés (« permet d'augmenter les PA des alliés du lanceur »,
-- « bonus aléatoire sur tous les alliés »…). Dans l'ordre : Dévouement et celui du Dopeul, Ruse du Kitsoune,
-- Protection démoniaque, Brigandine, Tuménerv, Exaltation de Feudala, Allonge Osseuse, Mort Vivifiante.
UPDATE spell_effects SET targets = 4 WHERE spell_id IN (89, 2076) AND effect_id = 111;
UPDATE spell_effects SET targets = 4 WHERE spell_id IN (521, 1135, 1593, 1713, 3020, 101037);
UPDATE spell_effects SET targets = 4 WHERE spell_id = 101087 AND effect_id = 138;

-- Les Dopeuls lancent les sorts de leur classe : leurs bonus ont les mêmes cibles que ceux de l'original.
-- Mot Stimulant
UPDATE spell_effects SET targets = 4 WHERE spell_id = 2092;
-- Sorts de Xélor : le PA rendu une fois sur dix va au lanceur, pas à sa cible
UPDATE spell_effects SET targets = 32
WHERE spell_id IN (2073, 2074, 2075, 2077, 2078, 2079, 2080, 2081, 2082) AND effect_id IN (120, 666);
-- Furie
UPDATE spell_effects SET targets = 32 WHERE spell_id = 2154 AND effect_id IN (89, 112);
