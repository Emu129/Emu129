-- Cibles des effets de sort. Le client 1.29 ne dit pas qui un effet touche : sans rien, un effet touche tous les
-- combattants de sa zone, alliés et lanceur compris. Guide de Bravoure donnait ainsi ses dommages aux ennemis.
-- Drapeaux (somme) repris de la colonne effectTarget d'iCore 0.2.7 (archives/icore-0.2.7), par effet :
--   1 pas les alliés, 2 pas le lanceur, 4 pas les ennemis, 8 seulement les invocations,
--   16 pas les invocations, 32 seulement le lanceur (même hors zone).
-- Généré par archives/legacy-tools/generate_spell_target_migrations.py.

ALTER TABLE spell_effects ADD COLUMN targets INTEGER NOT NULL DEFAULT 0 CHECK (targets >= 0);

-- 1 Armure Incandescente
UPDATE spell_effects SET targets = 4 WHERE spell_id = 1;
-- 6 Armure Terrestre
UPDATE spell_effects SET targets = 4 WHERE spell_id = 6;
-- 14 Armure Venteuse
UPDATE spell_effects SET targets = 4 WHERE spell_id = 14;
-- 18 Armure Aqueuse
UPDATE spell_effects SET targets = 4 WHERE spell_id = 18;
-- 22 Déplacement Félin
UPDATE spell_effects SET targets = 8 WHERE spell_id = 22 AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 22 AND position = 1;
-- 23 Cri de l'Ours
UPDATE spell_effects SET targets = 8 WHERE spell_id = 23 AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 23 AND position = 1;
-- 25 Soin Animal
UPDATE spell_effects SET targets = 4 WHERE spell_id = 25 AND position = 0;
UPDATE spell_effects SET targets = 5 WHERE spell_id = 25 AND position = 1;
-- 27 Piqûre Motivante
UPDATE spell_effects SET targets = 8 WHERE spell_id = 27 AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 27 AND position = 1;
-- 28 Crapaud
UPDATE spell_effects SET targets = 8 WHERE spell_id = 28 AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 28 AND position = 1;
-- 29 Crocs du Mulou
UPDATE spell_effects SET targets = 8 WHERE spell_id = 29 AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 29 AND position = 1;
-- 30 Fouet
UPDATE spell_effects SET targets = 8 WHERE spell_id = 30;
-- 32 Résistance Naturelle
UPDATE spell_effects SET targets = 4 WHERE spell_id = 32 AND position = 0;
UPDATE spell_effects SET targets = 5 WHERE spell_id = 32 AND position = 1;
-- 36 Frappe du Craqueleur
UPDATE spell_effects SET targets = 2 WHERE spell_id = 36;
-- 46 Désinvocation
UPDATE spell_effects SET targets = 8 WHERE spell_id = 46;
-- 59 Corruption
UPDATE spell_effects SET targets = 2 WHERE spell_id = 59 AND position IN (1, 2);
UPDATE spell_effects SET targets = 8 WHERE spell_id = 59 AND position = 3;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 59 AND position = 0;
-- 64 Repérage
UPDATE spell_effects SET targets = 2 WHERE spell_id = 64 AND effect_id = 202;
-- 68 Fourvoiement
UPDATE spell_effects SET targets = 2 WHERE spell_id = 68;
-- 81 Ralentissement
UPDATE spell_effects SET targets = 32 WHERE spell_id = 81 AND effect_id IN (120, 666);
-- 82 Contre
UPDATE spell_effects SET targets = 32 WHERE spell_id = 82 AND effect_id IN (120, 666);
-- 83 Aiguille
UPDATE spell_effects SET targets = 32 WHERE spell_id = 83 AND effect_id IN (120, 666);
-- 85 Flou
UPDATE spell_effects SET targets = 32 WHERE spell_id = 85 AND effect_id IN (120, 666);
-- 86 Aiguille Chercheuse
UPDATE spell_effects SET targets = 32 WHERE spell_id = 86 AND effect_id IN (120, 666);
-- 87 Démotivation
UPDATE spell_effects SET targets = 32 WHERE spell_id = 87 AND effect_id IN (120, 666);
-- 88 Téléportation
UPDATE spell_effects SET targets = 32 WHERE spell_id = 88 AND effect_id IN (120, 666);
-- 90 Fuite
UPDATE spell_effects SET targets = 32 WHERE spell_id = 90 AND effect_id IN (120, 666);
-- 91 Frappe de Xélor
UPDATE spell_effects SET targets = 32 WHERE spell_id = 91 AND effect_id IN (120, 666);
-- 92 Rayon Obscur
UPDATE spell_effects SET targets = 32 WHERE spell_id = 92 AND effect_id IN (120, 666);
-- 93 Flétrissement
UPDATE spell_effects SET targets = 32 WHERE spell_id = 93 AND effect_id IN (120, 666);
-- 94 Protection Aveuglante
UPDATE spell_effects SET targets = 32 WHERE spell_id = 94 AND effect_id = 120;
-- 95 Horloge
UPDATE spell_effects SET targets = 32 WHERE spell_id = 95 AND effect_id IN (120, 666);
-- 96 Poussière Temporelle
UPDATE spell_effects SET targets = 32 WHERE spell_id = 96 AND effect_id IN (120, 666);
-- 97 Cadran de Xélor
UPDATE spell_effects SET targets = 32 WHERE spell_id = 97 AND effect_id IN (120, 666);
-- 98 Vol du Temps
UPDATE spell_effects SET targets = 32 WHERE spell_id = 98 AND effect_id IN (120, 666);
-- 99 Momification
UPDATE spell_effects SET targets = 32 WHERE spell_id = 99 AND effect_id IN (120, 666);
-- 100 Sablier de Xélor
UPDATE spell_effects SET targets = 32 WHERE spell_id = 100 AND effect_id IN (120, 666);
-- 101 Roulette
UPDATE spell_effects SET targets = 3 WHERE spell_id = 101 AND position IN (12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23);
UPDATE spell_effects SET targets = 4 WHERE spell_id = 101 AND position IN (0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11);
UPDATE spell_effects SET targets = 32 WHERE spell_id = 101 AND position IN (36, 37);
-- 103 Chance d'Ecaflip
UPDATE spell_effects SET targets = 4 WHERE spell_id = 103;
-- 106 Roue de la Fortune
UPDATE spell_effects SET targets = 32 WHERE spell_id = 106 AND effect_id = 89;
-- 111 Contrecoup
UPDATE spell_effects SET targets = 32 WHERE spell_id = 111 AND effect_id = 89;
-- 119 Tout ou rien
UPDATE spell_effects SET targets = 8 WHERE spell_id = 119 AND position = 2;
UPDATE spell_effects SET targets = 16 WHERE spell_id = 119 AND position = 1;
-- 123 Mot Drainant
UPDATE spell_effects SET targets = 2 WHERE spell_id = 123 AND effect_id = 101;
UPDATE spell_effects SET targets = 32 WHERE spell_id = 123 AND effect_id = 89;
-- 126 Mot Stimulant
UPDATE spell_effects SET targets = 4 WHERE spell_id = 126 AND effect_id = 111;
-- 133 Mot de Jouvence
UPDATE spell_effects SET targets = 4 WHERE spell_id = 133;
-- 139 Mot d'Altruisme
UPDATE spell_effects SET targets = 4 WHERE spell_id = 139;
-- 145 Epée Divine
UPDATE spell_effects SET targets = 1 WHERE spell_id = 145 AND effect_id = 98;
UPDATE spell_effects SET targets = 4 WHERE spell_id = 145 AND effect_id = 112;
-- 147 Guide de Bravoure
UPDATE spell_effects SET targets = 4 WHERE spell_id = 147;
-- 192 Ronce Apaisante
UPDATE spell_effects SET targets = 2 WHERE spell_id = 192 AND grade = 1 AND critical = FALSE AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 192 AND grade = 1 AND critical = FALSE AND position = 1;
UPDATE spell_effects SET targets = 8 WHERE spell_id = 192 AND grade = 1 AND critical = FALSE AND position = 2;
UPDATE spell_effects SET targets = 2 WHERE spell_id = 192 AND grade = 1 AND critical = TRUE AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 192 AND grade = 1 AND critical = TRUE AND position = 1;
UPDATE spell_effects SET targets = 8 WHERE spell_id = 192 AND grade = 1 AND critical = TRUE AND position = 2;
UPDATE spell_effects SET targets = 2 WHERE spell_id = 192 AND grade = 2 AND critical = FALSE AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 192 AND grade = 2 AND critical = FALSE AND position = 1;
UPDATE spell_effects SET targets = 8 WHERE spell_id = 192 AND grade = 2 AND critical = FALSE AND position = 2;
UPDATE spell_effects SET targets = 2 WHERE spell_id = 192 AND grade = 2 AND critical = TRUE AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 192 AND grade = 2 AND critical = TRUE AND position = 1;
UPDATE spell_effects SET targets = 8 WHERE spell_id = 192 AND grade = 2 AND critical = TRUE AND position = 2;
UPDATE spell_effects SET targets = 2 WHERE spell_id = 192 AND grade = 3 AND critical = FALSE AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 192 AND grade = 3 AND critical = FALSE AND position = 1;
UPDATE spell_effects SET targets = 8 WHERE spell_id = 192 AND grade = 3 AND critical = FALSE AND position = 2;
UPDATE spell_effects SET targets = 2 WHERE spell_id = 192 AND grade = 3 AND critical = TRUE AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 192 AND grade = 3 AND critical = TRUE AND position = 1;
UPDATE spell_effects SET targets = 8 WHERE spell_id = 192 AND grade = 3 AND critical = TRUE AND position = 2;
UPDATE spell_effects SET targets = 2 WHERE spell_id = 192 AND grade = 4 AND critical = FALSE AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 192 AND grade = 4 AND critical = FALSE AND position = 1;
UPDATE spell_effects SET targets = 8 WHERE spell_id = 192 AND grade = 4 AND critical = FALSE AND position = 2;
UPDATE spell_effects SET targets = 2 WHERE spell_id = 192 AND grade = 4 AND critical = TRUE AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 192 AND grade = 4 AND critical = TRUE AND position = 1;
UPDATE spell_effects SET targets = 8 WHERE spell_id = 192 AND grade = 4 AND critical = TRUE AND position = 2;
UPDATE spell_effects SET targets = 2 WHERE spell_id = 192 AND grade = 5 AND critical = FALSE AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 192 AND grade = 5 AND critical = FALSE AND position = 1;
UPDATE spell_effects SET targets = 8 WHERE spell_id = 192 AND grade = 5 AND critical = FALSE AND position = 2;
UPDATE spell_effects SET targets = 2 WHERE spell_id = 192 AND grade = 5 AND critical = TRUE AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 192 AND grade = 5 AND critical = TRUE AND position = 1;
UPDATE spell_effects SET targets = 8 WHERE spell_id = 192 AND grade = 5 AND critical = TRUE AND position = 2;
UPDATE spell_effects SET targets = 2 WHERE spell_id = 192 AND grade = 6 AND critical = FALSE AND position = 0;
UPDATE spell_effects SET targets = 2 WHERE spell_id = 192 AND grade = 6 AND critical = TRUE AND position = 0;
-- 197 Puissance Sylvestre
UPDATE spell_effects SET targets = 4 WHERE spell_id = 197;
-- 198 Sacrifice Poupesque
UPDATE spell_effects SET targets = 8 WHERE spell_id = 198;
-- 228 Etourderie Mortelle
UPDATE spell_effects SET targets = 3 WHERE spell_id = 228;
-- 251 Abolissement
UPDATE spell_effects SET targets = 8 WHERE spell_id = 251;
-- 254 Cri du Mulou
UPDATE spell_effects SET targets = 3 WHERE spell_id = 254;
-- 313 Fronde
UPDATE spell_effects SET targets = 2 WHERE spell_id = 313 AND effect_id IN (100, 127);
UPDATE spell_effects SET targets = 32 WHERE spell_id = 313 AND effect_id = 111;
-- 315 Aiguillon
UPDATE spell_effects SET targets = 32 WHERE spell_id = 315 AND effect_id = 141;
-- 327 Vent de panique
UPDATE spell_effects SET targets = 1 WHERE spell_id = 327;
-- 335 Wassue rotative
UPDATE spell_effects SET targets = 3 WHERE spell_id = 335 AND effect_id = 100;
-- 338 Abrutissement
UPDATE spell_effects SET targets = 3 WHERE spell_id = 338;
-- 368 Libération
UPDATE spell_effects SET targets = 2 WHERE spell_id = 368;
-- 369 Foudroiement
UPDATE spell_effects SET targets = 2 WHERE spell_id = 369;
-- 411 Tuerie
UPDATE spell_effects SET targets = 3 WHERE spell_id = 411 AND effect_id IN (96, 97, 98, 99, 100);
-- 412 Félintion
UPDATE spell_effects SET targets = 2 WHERE spell_id = 412 AND effect_id = 5;
UPDATE spell_effects SET targets = 4 WHERE spell_id = 412 AND effect_id = 108;
UPDATE spell_effects SET targets = 19 WHERE spell_id = 412 AND effect_id = 92;
-- 415 Doom
UPDATE spell_effects SET targets = 2 WHERE spell_id = 415;
-- 421 Douleur partagée
UPDATE spell_effects SET targets = 6 WHERE spell_id = 421;
-- 422 Mise en garde
UPDATE spell_effects SET targets = 4 WHERE spell_id = 422;
-- 427 Mot Lotof
UPDATE spell_effects SET targets = 4 WHERE spell_id = 427;
-- 435 Transfert de Vie
UPDATE spell_effects SET targets = 6 WHERE spell_id = 435 AND effect_id = 90;
-- 439 Dissolution
UPDATE spell_effects SET targets = 2 WHERE spell_id = 439;
-- 440 Sacrifice
UPDATE spell_effects SET targets = 4 WHERE spell_id = 440;
-- 444 Dérobade
UPDATE spell_effects SET targets = 4 WHERE spell_id = 444;
-- 447 Furie
UPDATE spell_effects SET targets = 32 WHERE spell_id = 447 AND effect_id IN (89, 112);
-- 450 Folie sanguinaire
UPDATE spell_effects SET targets = 4 WHERE spell_id = 450 AND effect_id = 82;
-- 455 Flamme
UPDATE spell_effects SET targets = 18 WHERE spell_id = 455;
-- 456 Cyclone
UPDATE spell_effects SET targets = 18 WHERE spell_id = 456;
-- 458 Rocher
UPDATE spell_effects SET targets = 18 WHERE spell_id = 458;
-- 461 Compulsion de masse
UPDATE spell_effects SET targets = 18 WHERE spell_id = 461;
-- 477 Dragofeu
UPDATE spell_effects SET targets = 2 WHERE spell_id = 477 AND effect_id = 99;
UPDATE spell_effects SET targets = 4 WHERE spell_id = 477 AND effect_id = 112;
-- 522 Martèlement
UPDATE spell_effects SET targets = 2 WHERE spell_id = 522 AND effect_id IN (100, 101);
UPDATE spell_effects SET targets = 32 WHERE spell_id = 522 AND effect_id = 112;
-- 584 Motivation Sylvestre
UPDATE spell_effects SET targets = 4 WHERE spell_id = 584;
-- 587 Soin Poupesque
UPDATE spell_effects SET targets = 4 WHERE spell_id = 587;
-- 628 Lien Volatile
UPDATE spell_effects SET targets = 4 WHERE spell_id = 628;
-- 634 Saut Majestueux
UPDATE spell_effects SET targets = 3 WHERE spell_id = 634;
-- 647 Euphorie malsaine
UPDATE spell_effects SET targets = 4 WHERE spell_id = 647;
-- 802 Envol
UPDATE spell_effects SET targets = 4 WHERE spell_id = 802;
-- 806 Daudoh
UPDATE spell_effects SET targets = 3 WHERE spell_id = 806 AND effect_id IN (101, 127);
UPDATE spell_effects SET targets = 4 WHERE spell_id = 806 AND effect_id = 108;
-- 808 Parchotage
UPDATE spell_effects SET targets = 3 WHERE spell_id = 808;
-- 810 Ramage
UPDATE spell_effects SET targets = 4 WHERE spell_id = 810;
-- 958 Ebranlement
UPDATE spell_effects SET targets = 3 WHERE spell_id = 958 AND effect_id IN (99, 101);
-- 959 Drague
UPDATE spell_effects SET targets = 3 WHERE spell_id = 959;
-- 960 Coup de Foudre
UPDATE spell_effects SET targets = 3 WHERE spell_id = 960;
-- 961 Charme
UPDATE spell_effects SET targets = 4 WHERE spell_id = 961;
-- 963 Météorite Etourdissante
UPDATE spell_effects SET targets = 3 WHERE spell_id = 963 AND effect_id IN (99, 186);
-- 964 Météorite Aveuglante
UPDATE spell_effects SET targets = 3 WHERE spell_id = 964 AND effect_id IN (99, 116);
-- 965 Souffle du Dragoss
UPDATE spell_effects SET targets = 3 WHERE spell_id = 965 AND effect_id = 99;
-- 969 Souffloss
UPDATE spell_effects SET targets = 3 WHERE spell_id = 969 AND effect_id = 94;
-- 971 Souffle de Crocabulia
UPDATE spell_effects SET targets = 3 WHERE spell_id = 971;
-- 972 Cri de Crocabulia
UPDATE spell_effects SET targets = 4 WHERE spell_id = 972 AND effect_id = 138;
UPDATE spell_effects SET targets = 32 WHERE spell_id = 972 AND effect_id = 220;
-- 976 Complicité
UPDATE spell_effects SET targets = 4 WHERE spell_id = 976;
-- 980 Vague Sournoise
UPDATE spell_effects SET targets = 4 WHERE spell_id = 980 AND effect_id = 108;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 980 AND effect_id = 157;
-- 1002 Raffut
UPDATE spell_effects SET targets = 4 WHERE spell_id = 1002;
-- 1006 Kackitu
UPDATE spell_effects SET targets = 2 WHERE spell_id = 1006;
-- 1015 Rapidité
UPDATE spell_effects SET targets = 4 WHERE spell_id = 1015;
-- 1090 Héchaud Fourrée
UPDATE spell_effects SET targets = 2 WHERE spell_id = 1090 AND effect_id IN (89, 100);
UPDATE spell_effects SET targets = 32 WHERE spell_id = 1090 AND effect_id = 112;
-- 1091 Mêlée
UPDATE spell_effects SET targets = 4 WHERE spell_id = 1091;
-- 1117 Doom
UPDATE spell_effects SET targets = 2 WHERE spell_id = 1117;
-- 1151 Mikota
UPDATE spell_effects SET targets = 2 WHERE spell_id = 1151 AND effect_id = 99;
UPDATE spell_effects SET targets = 32 WHERE spell_id = 1151 AND effect_id = 112;
-- 1168 Blopsoin
UPDATE spell_effects SET targets = 4 WHERE spell_id = 1168;
-- 1174 Blopacification
UPDATE spell_effects SET targets = 4 WHERE spell_id = 1174;
-- 1999 Béco du Tofu
UPDATE spell_effects SET targets = 2 WHERE spell_id = 1999 AND effect_id = 98;
UPDATE spell_effects SET targets = 32 WHERE spell_id = 1999 AND effect_id = 119;
-- 2003 Eclair en Série
UPDATE spell_effects SET targets = 3 WHERE spell_id = 2003 AND effect_id = 99;
-- 2005 Ecrasement
UPDATE spell_effects SET targets = 3 WHERE spell_id = 2005 AND effect_id IN (97, 101);
UPDATE spell_effects SET targets = 4 WHERE spell_id = 2005 AND effect_id IN (210, 211, 212, 213, 214);
-- 2041 Déplacement Félin du Dopeul
UPDATE spell_effects SET targets = 8 WHERE spell_id = 2041 AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 2041 AND position = 1;
-- 2042 Piqûre Motivante du Dopeul
UPDATE spell_effects SET targets = 8 WHERE spell_id = 2042 AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 2042 AND position = 1;
-- 2043 Crapaud du Dopeul
UPDATE spell_effects SET targets = 8 WHERE spell_id = 2043 AND position = 0;
UPDATE spell_effects SET targets = 18 WHERE spell_id = 2043 AND position = 1;
-- 2083 Roulette du Dopeul
UPDATE spell_effects SET targets = 3 WHERE spell_id = 2083 AND position IN (12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23);
UPDATE spell_effects SET targets = 4 WHERE spell_id = 2083 AND position IN (0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11);
UPDATE spell_effects SET targets = 32 WHERE spell_id = 2083 AND position IN (36, 37);
-- 2140 Puissance Sylvestre du Dopeul
UPDATE spell_effects SET targets = 4 WHERE spell_id = 2140;
-- 2150 Dissolution du Dopeul
UPDATE spell_effects SET targets = 2 WHERE spell_id = 2150;
