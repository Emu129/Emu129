-- Expérience des archimonstres : le double de celle de leur monstre de base, comme leurs points de vie. Les valeurs
-- précédentes étaient estimées (niveau x vie / 7), souvent en dessous du monstre de base. Dofus documente les points de
-- vie doublés et une expérience « augmentée », sans donner le coefficient : le double est notre choix.
-- Le monstre de base est celui qui partage l'apparence et les niveaux de l'archimonstre.
-- Piradain le Pingre : Piralak (784)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2270 AND grade = 1;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2270 AND grade = 2;
UPDATE monster_grades SET experience = 44000 WHERE monster_id = 2270 AND grade = 3;
UPDATE monster_grades SET experience = 46000 WHERE monster_id = 2270 AND grade = 4;
UPDATE monster_grades SET experience = 48000 WHERE monster_id = 2270 AND grade = 5;
-- Pékeutar le Tireur : Pékeualak (786)
UPDATE monster_grades SET experience = 36000 WHERE monster_id = 2271 AND grade = 1;
UPDATE monster_grades SET experience = 37000 WHERE monster_id = 2271 AND grade = 2;
UPDATE monster_grades SET experience = 38000 WHERE monster_id = 2271 AND grade = 3;
UPDATE monster_grades SET experience = 39000 WHERE monster_id = 2271 AND grade = 4;
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2271 AND grade = 5;
-- Pichakoté le Dégoutant : Pichon Vert (923)
UPDATE monster_grades SET experience = 2400 WHERE monster_id = 2272 AND grade = 1;
UPDATE monster_grades SET experience = 4200 WHERE monster_id = 2272 AND grade = 2;
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2272 AND grade = 3;
UPDATE monster_grades SET experience = 7800 WHERE monster_id = 2272 AND grade = 4;
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2272 AND grade = 5;
-- Ratlbol l'Aigri : Rat d'Egoutant (442)
UPDATE monster_grades SET experience = 17000 WHERE monster_id = 2273 AND grade = 1;
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2273 AND grade = 2;
UPDATE monster_grades SET experience = 19000 WHERE monster_id = 2273 AND grade = 3;
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2273 AND grade = 4;
UPDATE monster_grades SET experience = 21000 WHERE monster_id = 2273 AND grade = 5;
-- Ratéhaifaim le Professeur : Rat d'Hyoactif (449)
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2275 AND grade = 1;
UPDATE monster_grades SET experience = 21000 WHERE monster_id = 2275 AND grade = 2;
UPDATE monster_grades SET experience = 22000 WHERE monster_id = 2275 AND grade = 3;
UPDATE monster_grades SET experience = 23000 WHERE monster_id = 2275 AND grade = 4;
UPDATE monster_grades SET experience = 24000 WHERE monster_id = 2275 AND grade = 5;
-- Ribibi le Cher : Rib (108)
UPDATE monster_grades SET experience = 8000 WHERE monster_id = 2276 AND grade = 1;
UPDATE monster_grades SET experience = 10000 WHERE monster_id = 2276 AND grade = 2;
UPDATE monster_grades SET experience = 12000 WHERE monster_id = 2276 AND grade = 3;
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2276 AND grade = 4;
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2276 AND grade = 5;
-- Rostensyl la Cuisinière : Rose Obscure (467)
UPDATE monster_grades SET experience = 2160 WHERE monster_id = 2277 AND grade = 1;
UPDATE monster_grades SET experience = 2300 WHERE monster_id = 2277 AND grade = 2;
UPDATE monster_grades SET experience = 2440 WHERE monster_id = 2277 AND grade = 3;
UPDATE monster_grades SET experience = 2580 WHERE monster_id = 2277 AND grade = 4;
UPDATE monster_grades SET experience = 2720 WHERE monster_id = 2277 AND grade = 5;
-- Soryonara le Poli : Soryo Firefoux (528)
UPDATE monster_grades SET experience = 80000 WHERE monster_id = 2278 AND grade = 1;
UPDATE monster_grades SET experience = 80000 WHERE monster_id = 2278 AND grade = 2;
UPDATE monster_grades SET experience = 80000 WHERE monster_id = 2278 AND grade = 3;
UPDATE monster_grades SET experience = 80000 WHERE monster_id = 2278 AND grade = 4;
UPDATE monster_grades SET experience = 80000 WHERE monster_id = 2278 AND grade = 5;
-- Sampi l'Eternel : Sanglier Des Plaines (297)
UPDATE monster_grades SET experience = 14508 WHERE monster_id = 2279 AND grade = 1;
UPDATE monster_grades SET experience = 15784 WHERE monster_id = 2279 AND grade = 2;
UPDATE monster_grades SET experience = 17060 WHERE monster_id = 2279 AND grade = 3;
UPDATE monster_grades SET experience = 18336 WHERE monster_id = 2279 AND grade = 4;
UPDATE monster_grades SET experience = 19612 WHERE monster_id = 2279 AND grade = 5;
-- Scapé l'Epée : Scarafeuille Blanc (241)
UPDATE monster_grades SET experience = 8800 WHERE monster_id = 2280 AND grade = 1;
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2280 AND grade = 2;
UPDATE monster_grades SET experience = 10400 WHERE monster_id = 2280 AND grade = 3;
UPDATE monster_grades SET experience = 11200 WHERE monster_id = 2280 AND grade = 4;
UPDATE monster_grades SET experience = 12000 WHERE monster_id = 2280 AND grade = 5;
-- Scarfayss le Balafré : Scarafeuille Bleu (198)
UPDATE monster_grades SET experience = 8500 WHERE monster_id = 2281 AND grade = 1;
UPDATE monster_grades SET experience = 9250 WHERE monster_id = 2281 AND grade = 2;
UPDATE monster_grades SET experience = 10000 WHERE monster_id = 2281 AND grade = 3;
UPDATE monster_grades SET experience = 10750 WHERE monster_id = 2281 AND grade = 4;
UPDATE monster_grades SET experience = 11500 WHERE monster_id = 2281 AND grade = 5;
-- Scarouarze l'Epopée : Scarafeuille Rouge (194)
UPDATE monster_grades SET experience = 8500 WHERE monster_id = 2282 AND grade = 1;
UPDATE monster_grades SET experience = 9250 WHERE monster_id = 2282 AND grade = 2;
UPDATE monster_grades SET experience = 10000 WHERE monster_id = 2282 AND grade = 3;
UPDATE monster_grades SET experience = 10750 WHERE monster_id = 2282 AND grade = 4;
UPDATE monster_grades SET experience = 11500 WHERE monster_id = 2282 AND grade = 5;
-- Scaramel le Fondant : Scarafeuille Vert (240)
UPDATE monster_grades SET experience = 8500 WHERE monster_id = 2283 AND grade = 1;
UPDATE monster_grades SET experience = 9250 WHERE monster_id = 2283 AND grade = 2;
UPDATE monster_grades SET experience = 10000 WHERE monster_id = 2283 AND grade = 3;
UPDATE monster_grades SET experience = 10750 WHERE monster_id = 2283 AND grade = 4;
UPDATE monster_grades SET experience = 11500 WHERE monster_id = 2283 AND grade = 5;
-- Scorpitène l'Enflammé : Scorbute (298)
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2285 AND grade = 1;
UPDATE monster_grades SET experience = 10800 WHERE monster_id = 2285 AND grade = 2;
UPDATE monster_grades SET experience = 12000 WHERE monster_id = 2285 AND grade = 3;
UPDATE monster_grades SET experience = 13200 WHERE monster_id = 2285 AND grade = 4;
UPDATE monster_grades SET experience = 14400 WHERE monster_id = 2285 AND grade = 5;
-- Serpistol l'Illustre : Serpentin (288)
UPDATE monster_grades SET experience = 440 WHERE monster_id = 2286 AND grade = 1;
UPDATE monster_grades SET experience = 584 WHERE monster_id = 2286 AND grade = 2;
UPDATE monster_grades SET experience = 1204 WHERE monster_id = 2286 AND grade = 3;
UPDATE monster_grades SET experience = 1712 WHERE monster_id = 2286 AND grade = 4;
UPDATE monster_grades SET experience = 2100 WHERE monster_id = 2286 AND grade = 5;
-- Serpistule le Purulent : Serpiplume (829)
UPDATE monster_grades SET experience = 26000 WHERE monster_id = 2287 AND grade = 1;
UPDATE monster_grades SET experience = 27000 WHERE monster_id = 2287 AND grade = 2;
UPDATE monster_grades SET experience = 28000 WHERE monster_id = 2287 AND grade = 3;
UPDATE monster_grades SET experience = 29000 WHERE monster_id = 2287 AND grade = 4;
UPDATE monster_grades SET experience = 30000 WHERE monster_id = 2287 AND grade = 5;
-- Susbewl l'Hypocrite : Susej (393)
UPDATE monster_grades SET experience = 12600 WHERE monster_id = 2289 AND grade = 1;
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2289 AND grade = 2;
UPDATE monster_grades SET experience = 15400 WHERE monster_id = 2289 AND grade = 3;
UPDATE monster_grades SET experience = 16800 WHERE monster_id = 2289 AND grade = 4;
UPDATE monster_grades SET experience = 18200 WHERE monster_id = 2289 AND grade = 5;
-- Tikosto le Mousse : Tikokoko (208)
UPDATE monster_grades SET experience = 3000 WHERE monster_id = 2292 AND grade = 1;
UPDATE monster_grades SET experience = 3100 WHERE monster_id = 2292 AND grade = 2;
UPDATE monster_grades SET experience = 3200 WHERE monster_id = 2292 AND grade = 3;
UPDATE monster_grades SET experience = 3300 WHERE monster_id = 2292 AND grade = 4;
UPDATE monster_grades SET experience = 3400 WHERE monster_id = 2292 AND grade = 5;
-- Tiwalpé le Dévêtu : Tiwabbit (96)
UPDATE monster_grades SET experience = 1600 WHERE monster_id = 2293 AND grade = 1;
UPDATE monster_grades SET experience = 1800 WHERE monster_id = 2293 AND grade = 2;
UPDATE monster_grades SET experience = 2000 WHERE monster_id = 2293 AND grade = 3;
UPDATE monster_grades SET experience = 2200 WHERE monster_id = 2293 AND grade = 4;
UPDATE monster_grades SET experience = 2400 WHERE monster_id = 2293 AND grade = 5;
-- Tiwoflan le Lâche : Tiwabbit Kiafin (72)
UPDATE monster_grades SET experience = 1600 WHERE monster_id = 2294 AND grade = 1;
UPDATE monster_grades SET experience = 1700 WHERE monster_id = 2294 AND grade = 2;
UPDATE monster_grades SET experience = 1800 WHERE monster_id = 2294 AND grade = 3;
UPDATE monster_grades SET experience = 1900 WHERE monster_id = 2294 AND grade = 4;
UPDATE monster_grades SET experience = 2000 WHERE monster_id = 2294 AND grade = 5;
-- Tortenssia la Fleurie : Tortue Bleue (221)
UPDATE monster_grades SET experience = 4234 WHERE monster_id = 2295 AND grade = 1;
UPDATE monster_grades SET experience = 4666 WHERE monster_id = 2295 AND grade = 2;
UPDATE monster_grades SET experience = 5098 WHERE monster_id = 2295 AND grade = 3;
UPDATE monster_grades SET experience = 5530 WHERE monster_id = 2295 AND grade = 4;
UPDATE monster_grades SET experience = 5962 WHERE monster_id = 2295 AND grade = 5;
-- Tortilleur le Coulé : Tortue Verte (222)
UPDATE monster_grades SET experience = 5530 WHERE monster_id = 2296 AND grade = 1;
UPDATE monster_grades SET experience = 5962 WHERE monster_id = 2296 AND grade = 2;
UPDATE monster_grades SET experience = 6394 WHERE monster_id = 2296 AND grade = 3;
UPDATE monster_grades SET experience = 6826 WHERE monster_id = 2296 AND grade = 4;
UPDATE monster_grades SET experience = 7258 WHERE monster_id = 2296 AND grade = 5;
-- Tortorak le Cornu : Tortue Rouge (220)
UPDATE monster_grades SET experience = 4666 WHERE monster_id = 2297 AND grade = 1;
UPDATE monster_grades SET experience = 5098 WHERE monster_id = 2297 AND grade = 2;
UPDATE monster_grades SET experience = 5530 WHERE monster_id = 2297 AND grade = 3;
UPDATE monster_grades SET experience = 5962 WHERE monster_id = 2297 AND grade = 4;
UPDATE monster_grades SET experience = 6394 WHERE monster_id = 2297 AND grade = 5;
-- Torthur la Lutte : Tortue Jaune (223)
UPDATE monster_grades SET experience = 3802 WHERE monster_id = 2298 AND grade = 1;
UPDATE monster_grades SET experience = 4234 WHERE monster_id = 2298 AND grade = 2;
UPDATE monster_grades SET experience = 4666 WHERE monster_id = 2298 AND grade = 3;
UPDATE monster_grades SET experience = 5098 WHERE monster_id = 2298 AND grade = 4;
UPDATE monster_grades SET experience = 5530 WHERE monster_id = 2298 AND grade = 5;
-- Tronkoneuz la Tranchante : Tronknyde (256)
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2299 AND grade = 1;
UPDATE monster_grades SET experience = 9000 WHERE monster_id = 2299 AND grade = 2;
UPDATE monster_grades SET experience = 11000 WHERE monster_id = 2299 AND grade = 3;
UPDATE monster_grades SET experience = 13000 WHERE monster_id = 2299 AND grade = 4;
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2299 AND grade = 5;
-- Trooyé l'Oxydé : Trooll (233)
UPDATE monster_grades SET experience = 120000 WHERE monster_id = 2300 AND grade = 1;
UPDATE monster_grades SET experience = 140000 WHERE monster_id = 2300 AND grade = 2;
UPDATE monster_grades SET experience = 160000 WHERE monster_id = 2300 AND grade = 3;
UPDATE monster_grades SET experience = 180000 WHERE monster_id = 2300 AND grade = 4;
UPDATE monster_grades SET experience = 200000 WHERE monster_id = 2300 AND grade = 5;
-- Trukul le Lent : Trukikol (215)
UPDATE monster_grades SET experience = 2000 WHERE monster_id = 2301 AND grade = 1;
UPDATE monster_grades SET experience = 2400 WHERE monster_id = 2301 AND grade = 2;
UPDATE monster_grades SET experience = 2800 WHERE monster_id = 2301 AND grade = 3;
UPDATE monster_grades SET experience = 3200 WHERE monster_id = 2301 AND grade = 4;
UPDATE monster_grades SET experience = 3600 WHERE monster_id = 2301 AND grade = 5;
-- Vampunor le Glacial : Vampire (127)
UPDATE monster_grades SET experience = 1896 WHERE monster_id = 2302 AND grade = 1;
UPDATE monster_grades SET experience = 2874 WHERE monster_id = 2302 AND grade = 2;
UPDATE monster_grades SET experience = 3652 WHERE monster_id = 2302 AND grade = 3;
UPDATE monster_grades SET experience = 5430 WHERE monster_id = 2302 AND grade = 4;
UPDATE monster_grades SET experience = 6100 WHERE monster_id = 2302 AND grade = 5;
-- YokaiKoral le Duel : Yokai Firefoux (527)
UPDATE monster_grades SET experience = 100000 WHERE monster_id = 2303 AND grade = 1;
UPDATE monster_grades SET experience = 120000 WHERE monster_id = 2303 AND grade = 2;
UPDATE monster_grades SET experience = 140000 WHERE monster_id = 2303 AND grade = 3;
UPDATE monster_grades SET experience = 160000 WHERE monster_id = 2303 AND grade = 4;
UPDATE monster_grades SET experience = 180000 WHERE monster_id = 2303 AND grade = 5;
-- Wabbitud le Constant : Wabbit (64)
UPDATE monster_grades SET experience = 3802 WHERE monster_id = 2304 AND grade = 1;
UPDATE monster_grades SET experience = 4234 WHERE monster_id = 2304 AND grade = 2;
UPDATE monster_grades SET experience = 4666 WHERE monster_id = 2304 AND grade = 3;
UPDATE monster_grades SET experience = 5098 WHERE monster_id = 2304 AND grade = 4;
UPDATE monster_grades SET experience = 5530 WHERE monster_id = 2304 AND grade = 5;
-- Watdogue le Bien Nommé : Wabbit Squelette (179)
UPDATE monster_grades SET experience = 7800 WHERE monster_id = 2305 AND grade = 1;
UPDATE monster_grades SET experience = 8000 WHERE monster_id = 2305 AND grade = 2;
UPDATE monster_grades SET experience = 8200 WHERE monster_id = 2305 AND grade = 3;
UPDATE monster_grades SET experience = 8400 WHERE monster_id = 2305 AND grade = 4;
UPDATE monster_grades SET experience = 8600 WHERE monster_id = 2305 AND grade = 5;
-- Warkolad l'Etreinte : Warko Marron (746)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2306 AND grade = 1;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2306 AND grade = 2;
UPDATE monster_grades SET experience = 44000 WHERE monster_id = 2306 AND grade = 3;
UPDATE monster_grades SET experience = 46000 WHERE monster_id = 2306 AND grade = 4;
UPDATE monster_grades SET experience = 48000 WHERE monster_id = 2306 AND grade = 5;
-- Wara l'Amer : Warko Violet (745)
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2307 AND grade = 1;
UPDATE monster_grades SET experience = 64000 WHERE monster_id = 2307 AND grade = 2;
UPDATE monster_grades SET experience = 68000 WHERE monster_id = 2307 AND grade = 3;
UPDATE monster_grades SET experience = 72000 WHERE monster_id = 2307 AND grade = 4;
UPDATE monster_grades SET experience = 76000 WHERE monster_id = 2307 AND grade = 5;
-- Wokènrôl le Danseur : Wo Wabbit (97)
UPDATE monster_grades SET experience = 10200 WHERE monster_id = 2308 AND grade = 1;
UPDATE monster_grades SET experience = 11800 WHERE monster_id = 2308 AND grade = 2;
UPDATE monster_grades SET experience = 13400 WHERE monster_id = 2308 AND grade = 3;
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2308 AND grade = 4;
UPDATE monster_grades SET experience = 16600 WHERE monster_id = 2308 AND grade = 5;
-- Abrakroc l'édenté : Abraknyde (47)
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2309 AND grade = 1;
UPDATE monster_grades SET experience = 9000 WHERE monster_id = 2309 AND grade = 2;
UPDATE monster_grades SET experience = 11000 WHERE monster_id = 2309 AND grade = 3;
UPDATE monster_grades SET experience = 13000 WHERE monster_id = 2309 AND grade = 4;
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2309 AND grade = 5;
-- Arakule la Revancharde : Arakne (52)
UPDATE monster_grades SET experience = 110 WHERE monster_id = 2310 AND grade = 1;
UPDATE monster_grades SET experience = 180 WHERE monster_id = 2310 AND grade = 2;
UPDATE monster_grades SET experience = 270 WHERE monster_id = 2310 AND grade = 3;
UPDATE monster_grades SET experience = 360 WHERE monster_id = 2310 AND grade = 4;
UPDATE monster_grades SET experience = 490 WHERE monster_id = 2310 AND grade = 5;
-- Arabord la Cruche : Arakne Majeure (259)
UPDATE monster_grades SET experience = 12000 WHERE monster_id = 2311 AND grade = 1;
UPDATE monster_grades SET experience = 13000 WHERE monster_id = 2311 AND grade = 2;
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2311 AND grade = 3;
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2311 AND grade = 4;
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2311 AND grade = 5;
-- Arachitik la Souffreteuse : Arakne Malade (474)
UPDATE monster_grades SET experience = 78 WHERE monster_id = 2312 AND grade = 1;
UPDATE monster_grades SET experience = 126 WHERE monster_id = 2312 AND grade = 2;
UPDATE monster_grades SET experience = 174 WHERE monster_id = 2312 AND grade = 3;
UPDATE monster_grades SET experience = 222 WHERE monster_id = 2312 AND grade = 4;
UPDATE monster_grades SET experience = 270 WHERE monster_id = 2312 AND grade = 5;
-- Bandapar l'Exclu : Bandit Manchot (466)
UPDATE monster_grades SET experience = 678 WHERE monster_id = 2313 AND grade = 1;
UPDATE monster_grades SET experience = 874 WHERE monster_id = 2313 AND grade = 2;
UPDATE monster_grades SET experience = 1070 WHERE monster_id = 2313 AND grade = 3;
UPDATE monster_grades SET experience = 1266 WHERE monster_id = 2313 AND grade = 4;
UPDATE monster_grades SET experience = 1462 WHERE monster_id = 2313 AND grade = 5;
-- Bandson le Tonitruant : Bandit du clan des Roublards (155)
UPDATE monster_grades SET experience = 1060 WHERE monster_id = 2314 AND grade = 1;
UPDATE monster_grades SET experience = 1484 WHERE monster_id = 2314 AND grade = 2;
UPDATE monster_grades SET experience = 1908 WHERE monster_id = 2314 AND grade = 3;
UPDATE monster_grades SET experience = 2662 WHERE monster_id = 2314 AND grade = 4;
UPDATE monster_grades SET experience = 3124 WHERE monster_id = 2314 AND grade = 5;
-- Boudalf le Blanc : Boufton Blanc (134)
UPDATE monster_grades SET experience = 200 WHERE monster_id = 2315 AND grade = 1;
UPDATE monster_grades SET experience = 200 WHERE monster_id = 2315 AND grade = 2;
UPDATE monster_grades SET experience = 404 WHERE monster_id = 2315 AND grade = 3;
UPDATE monster_grades SET experience = 404 WHERE monster_id = 2315 AND grade = 4;
UPDATE monster_grades SET experience = 606 WHERE monster_id = 2315 AND grade = 5;
-- Boulgourvil le Lointain : Boufton Noir (149)
UPDATE monster_grades SET experience = 200 WHERE monster_id = 2316 AND grade = 1;
UPDATE monster_grades SET experience = 200 WHERE monster_id = 2316 AND grade = 2;
UPDATE monster_grades SET experience = 404 WHERE monster_id = 2316 AND grade = 3;
UPDATE monster_grades SET experience = 404 WHERE monster_id = 2316 AND grade = 4;
UPDATE monster_grades SET experience = 600 WHERE monster_id = 2316 AND grade = 5;
-- Boufdégou le Refoulant : Bouftou (101)
UPDATE monster_grades SET experience = 606 WHERE monster_id = 2317 AND grade = 1;
UPDATE monster_grades SET experience = 1272 WHERE monster_id = 2317 AND grade = 2;
UPDATE monster_grades SET experience = 1908 WHERE monster_id = 2317 AND grade = 3;
UPDATE monster_grades SET experience = 2904 WHERE monster_id = 2317 AND grade = 4;
UPDATE monster_grades SET experience = 3630 WHERE monster_id = 2317 AND grade = 5;
-- Boudur le Raide : Boulanger Sombre (153)
UPDATE monster_grades SET experience = 1060 WHERE monster_id = 2318 AND grade = 1;
UPDATE monster_grades SET experience = 1696 WHERE monster_id = 2318 AND grade = 2;
UPDATE monster_grades SET experience = 2658 WHERE monster_id = 2318 AND grade = 3;
UPDATE monster_grades SET experience = 3390 WHERE monster_id = 2318 AND grade = 4;
UPDATE monster_grades SET experience = 5134 WHERE monster_id = 2318 AND grade = 5;
-- Chafemal le Bagarreur : Chafer (54)
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2319 AND grade = 1;
UPDATE monster_grades SET experience = 10800 WHERE monster_id = 2319 AND grade = 2;
UPDATE monster_grades SET experience = 12000 WHERE monster_id = 2319 AND grade = 3;
UPDATE monster_grades SET experience = 13200 WHERE monster_id = 2319 AND grade = 4;
UPDATE monster_grades SET experience = 14400 WHERE monster_id = 2319 AND grade = 5;
-- Chafmarcel le Fêtard : Chafer Archer (291)
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2320 AND grade = 1;
UPDATE monster_grades SET experience = 17000 WHERE monster_id = 2320 AND grade = 2;
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2320 AND grade = 3;
UPDATE monster_grades SET experience = 19000 WHERE monster_id = 2320 AND grade = 4;
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2320 AND grade = 5;
-- Chafalfer l'Optimiste : Chafer Invisible (110)
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2321 AND grade = 1;
UPDATE monster_grades SET experience = 9000 WHERE monster_id = 2321 AND grade = 2;
UPDATE monster_grades SET experience = 11000 WHERE monster_id = 2321 AND grade = 3;
UPDATE monster_grades SET experience = 13000 WHERE monster_id = 2321 AND grade = 4;
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2321 AND grade = 5;
-- Chalan le Commerçant : Chafer Lancier (290)
UPDATE monster_grades SET experience = 17000 WHERE monster_id = 2322 AND grade = 1;
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2322 AND grade = 2;
UPDATE monster_grades SET experience = 19000 WHERE monster_id = 2322 AND grade = 3;
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2322 AND grade = 4;
UPDATE monster_grades SET experience = 21000 WHERE monster_id = 2322 AND grade = 5;
-- Chamchie le Difficile : Champ Champ (59)
UPDATE monster_grades SET experience = 240 WHERE monster_id = 2323 AND grade = 1;
UPDATE monster_grades SET experience = 300 WHERE monster_id = 2323 AND grade = 2;
UPDATE monster_grades SET experience = 360 WHERE monster_id = 2323 AND grade = 3;
UPDATE monster_grades SET experience = 420 WHERE monster_id = 2323 AND grade = 4;
UPDATE monster_grades SET experience = 480 WHERE monster_id = 2323 AND grade = 5;
-- Bouflet le Puéril : Chef de Guerre Bouftou (148)
UPDATE monster_grades SET experience = 3630 WHERE monster_id = 2324 AND grade = 1;
UPDATE monster_grades SET experience = 5134 WHERE monster_id = 2324 AND grade = 2;
UPDATE monster_grades SET experience = 5738 WHERE monster_id = 2324 AND grade = 3;
UPDATE monster_grades SET experience = 6342 WHERE monster_id = 2324 AND grade = 4;
UPDATE monster_grades SET experience = 6946 WHERE monster_id = 2324 AND grade = 5;
-- Chonstip la Passagère : Cochon de Lait (123)
UPDATE monster_grades SET experience = 3872 WHERE monster_id = 2325 AND grade = 1;
UPDATE monster_grades SET experience = 5134 WHERE monster_id = 2325 AND grade = 2;
UPDATE monster_grades SET experience = 5436 WHERE monster_id = 2325 AND grade = 3;
UPDATE monster_grades SET experience = 5738 WHERE monster_id = 2325 AND grade = 4;
UPDATE monster_grades SET experience = 6040 WHERE monster_id = 2325 AND grade = 5;
-- Craquetuss le Piquant : Craqueboule (483)
UPDATE monster_grades SET experience = 8000 WHERE monster_id = 2326 AND grade = 1;
UPDATE monster_grades SET experience = 8600 WHERE monster_id = 2326 AND grade = 2;
UPDATE monster_grades SET experience = 9200 WHERE monster_id = 2326 AND grade = 3;
UPDATE monster_grades SET experience = 9800 WHERE monster_id = 2326 AND grade = 4;
UPDATE monster_grades SET experience = 10400 WHERE monster_id = 2326 AND grade = 5;
-- Craraboss le Féérique : Crabe (63)
UPDATE monster_grades SET experience = 404 WHERE monster_id = 2327 AND grade = 1;
UPDATE monster_grades SET experience = 606 WHERE monster_id = 2327 AND grade = 2;
UPDATE monster_grades SET experience = 808 WHERE monster_id = 2327 AND grade = 3;
UPDATE monster_grades SET experience = 1048 WHERE monster_id = 2327 AND grade = 4;
UPDATE monster_grades SET experience = 1244 WHERE monster_id = 2327 AND grade = 5;
-- Forboyar l'Enigmatique : Forgeron Sombre (119)
UPDATE monster_grades SET experience = 7100 WHERE monster_id = 2328 AND grade = 1;
UPDATE monster_grades SET experience = 8040 WHERE monster_id = 2328 AND grade = 2;
UPDATE monster_grades SET experience = 11180 WHERE monster_id = 2328 AND grade = 3;
UPDATE monster_grades SET experience = 14500 WHERE monster_id = 2328 AND grade = 4;
UPDATE monster_grades SET experience = 18490 WHERE monster_id = 2328 AND grade = 5;
-- Kitsoupierre le Récipient : Kitsou Nakwa (523)
UPDATE monster_grades SET experience = 5998 WHERE monster_id = 2329 AND grade = 1;
UPDATE monster_grades SET experience = 6560 WHERE monster_id = 2329 AND grade = 2;
UPDATE monster_grades SET experience = 7122 WHERE monster_id = 2329 AND grade = 3;
UPDATE monster_grades SET experience = 7684 WHERE monster_id = 2329 AND grade = 4;
UPDATE monster_grades SET experience = 8246 WHERE monster_id = 2329 AND grade = 5;
-- Larvapstrè le Subjectif : Larve Orange (46)
UPDATE monster_grades SET experience = 1600 WHERE monster_id = 2331 AND grade = 1;
UPDATE monster_grades SET experience = 1800 WHERE monster_id = 2331 AND grade = 2;
UPDATE monster_grades SET experience = 2000 WHERE monster_id = 2331 AND grade = 3;
UPDATE monster_grades SET experience = 2200 WHERE monster_id = 2331 AND grade = 4;
UPDATE monster_grades SET experience = 2400 WHERE monster_id = 2331 AND grade = 5;
-- Larchimaide la Poussée : Larve Verte (34)
UPDATE monster_grades SET experience = 1200 WHERE monster_id = 2332 AND grade = 1;
UPDATE monster_grades SET experience = 1400 WHERE monster_id = 2332 AND grade = 2;
UPDATE monster_grades SET experience = 1600 WHERE monster_id = 2332 AND grade = 3;
UPDATE monster_grades SET experience = 1800 WHERE monster_id = 2332 AND grade = 4;
UPDATE monster_grades SET experience = 2000 WHERE monster_id = 2332 AND grade = 5;
-- Milipatte la Griffe : Milimulou (159)
UPDATE monster_grades SET experience = 5426 WHERE monster_id = 2333 AND grade = 1;
UPDATE monster_grades SET experience = 5810 WHERE monster_id = 2333 AND grade = 2;
UPDATE monster_grades SET experience = 6194 WHERE monster_id = 2333 AND grade = 3;
UPDATE monster_grades SET experience = 6578 WHERE monster_id = 2333 AND grade = 4;
UPDATE monster_grades SET experience = 7368 WHERE monster_id = 2333 AND grade = 5;
-- Milipussien le Géant : Milirat d'Egoutant malade (475)
UPDATE monster_grades SET experience = 820 WHERE monster_id = 2334 AND grade = 1;
UPDATE monster_grades SET experience = 920 WHERE monster_id = 2334 AND grade = 2;
UPDATE monster_grades SET experience = 1020 WHERE monster_id = 2334 AND grade = 3;
UPDATE monster_grades SET experience = 1120 WHERE monster_id = 2334 AND grade = 4;
UPDATE monster_grades SET experience = 1220 WHERE monster_id = 2334 AND grade = 5;
-- Minsinistre l'Elu : Mineur Sombre (118)
UPDATE monster_grades SET experience = 3660 WHERE monster_id = 2335 AND grade = 1;
UPDATE monster_grades SET experience = 4830 WHERE monster_id = 2335 AND grade = 2;
UPDATE monster_grades SET experience = 5720 WHERE monster_id = 2335 AND grade = 3;
UPDATE monster_grades SET experience = 6400 WHERE monster_id = 2335 AND grade = 4;
UPDATE monster_grades SET experience = 7360 WHERE monster_id = 2335 AND grade = 5;
-- Mosketère le Dévoué : Moskito (61)
UPDATE monster_grades SET experience = 170 WHERE monster_id = 2336 AND grade = 1;
UPDATE monster_grades SET experience = 184 WHERE monster_id = 2336 AND grade = 2;
UPDATE monster_grades SET experience = 198 WHERE monster_id = 2336 AND grade = 3;
UPDATE monster_grades SET experience = 378 WHERE monster_id = 2336 AND grade = 4;
UPDATE monster_grades SET experience = 392 WHERE monster_id = 2336 AND grade = 5;
-- Muloufok l'Hilarant : Mulou (102)
UPDATE monster_grades SET experience = 27000 WHERE monster_id = 2337 AND grade = 1;
UPDATE monster_grades SET experience = 30000 WHERE monster_id = 2337 AND grade = 2;
UPDATE monster_grades SET experience = 33000 WHERE monster_id = 2337 AND grade = 3;
UPDATE monster_grades SET experience = 36000 WHERE monster_id = 2337 AND grade = 4;
UPDATE monster_grades SET experience = 39000 WHERE monster_id = 2337 AND grade = 5;
-- Pichdourse le Puissant : Pichon Bleu (921)
UPDATE monster_grades SET experience = 2400 WHERE monster_id = 2338 AND grade = 1;
UPDATE monster_grades SET experience = 4200 WHERE monster_id = 2338 AND grade = 2;
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2338 AND grade = 3;
UPDATE monster_grades SET experience = 7800 WHERE monster_id = 2338 AND grade = 4;
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2338 AND grade = 5;
-- Picht le Brioché : Pichon Kloune (924)
UPDATE monster_grades SET experience = 8000 WHERE monster_id = 2339 AND grade = 1;
UPDATE monster_grades SET experience = 10000 WHERE monster_id = 2339 AND grade = 2;
UPDATE monster_grades SET experience = 12000 WHERE monster_id = 2339 AND grade = 3;
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2339 AND grade = 4;
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2339 AND grade = 5;
-- Pichtoire l'Erudit : Pichon Orange (920)
UPDATE monster_grades SET experience = 2400 WHERE monster_id = 2340 AND grade = 1;
UPDATE monster_grades SET experience = 4200 WHERE monster_id = 2340 AND grade = 2;
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2340 AND grade = 3;
UPDATE monster_grades SET experience = 7800 WHERE monster_id = 2340 AND grade = 4;
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2340 AND grade = 5;
-- Pioustone le Problème : Piou Jaune (493)
UPDATE monster_grades SET experience = 100 WHERE monster_id = 2341 AND grade = 1;
UPDATE monster_grades SET experience = 110 WHERE monster_id = 2341 AND grade = 2;
UPDATE monster_grades SET experience = 120 WHERE monster_id = 2341 AND grade = 3;
UPDATE monster_grades SET experience = 130 WHERE monster_id = 2341 AND grade = 4;
UPDATE monster_grades SET experience = 140 WHERE monster_id = 2341 AND grade = 5;
-- Pioulbrineur le Mercenaire : Piou Jaune (493)
UPDATE monster_grades SET experience = 100 WHERE monster_id = 2342 AND grade = 1;
UPDATE monster_grades SET experience = 110 WHERE monster_id = 2342 AND grade = 2;
UPDATE monster_grades SET experience = 120 WHERE monster_id = 2342 AND grade = 3;
UPDATE monster_grades SET experience = 130 WHERE monster_id = 2342 AND grade = 4;
UPDATE monster_grades SET experience = 140 WHERE monster_id = 2342 AND grade = 5;
-- Pioufe la Maquillée : Piou Rose (492)
UPDATE monster_grades SET experience = 150 WHERE monster_id = 2343 AND grade = 1;
UPDATE monster_grades SET experience = 200 WHERE monster_id = 2343 AND grade = 2;
UPDATE monster_grades SET experience = 250 WHERE monster_id = 2343 AND grade = 3;
UPDATE monster_grades SET experience = 300 WHERE monster_id = 2343 AND grade = 4;
UPDATE monster_grades SET experience = 350 WHERE monster_id = 2343 AND grade = 5;
-- Pioulette la Coquine : Piou Jaune (493)
UPDATE monster_grades SET experience = 100 WHERE monster_id = 2344 AND grade = 1;
UPDATE monster_grades SET experience = 110 WHERE monster_id = 2344 AND grade = 2;
UPDATE monster_grades SET experience = 120 WHERE monster_id = 2344 AND grade = 3;
UPDATE monster_grades SET experience = 130 WHERE monster_id = 2344 AND grade = 4;
UPDATE monster_grades SET experience = 140 WHERE monster_id = 2344 AND grade = 5;
-- Pioukas la Plante : Piou Jaune (493)
UPDATE monster_grades SET experience = 100 WHERE monster_id = 2345 AND grade = 1;
UPDATE monster_grades SET experience = 110 WHERE monster_id = 2345 AND grade = 2;
UPDATE monster_grades SET experience = 120 WHERE monster_id = 2345 AND grade = 3;
UPDATE monster_grades SET experience = 130 WHERE monster_id = 2345 AND grade = 4;
UPDATE monster_grades SET experience = 140 WHERE monster_id = 2345 AND grade = 5;
-- Pichduitre le Totem : Pichon Blanc (922)
UPDATE monster_grades SET experience = 2400 WHERE monster_id = 2346 AND grade = 1;
UPDATE monster_grades SET experience = 4200 WHERE monster_id = 2346 AND grade = 2;
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2346 AND grade = 3;
UPDATE monster_grades SET experience = 7800 WHERE monster_id = 2346 AND grade = 4;
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2346 AND grade = 5;
-- Pioussokrim le Délétère : Piou Jaune (493)
UPDATE monster_grades SET experience = 100 WHERE monster_id = 2347 AND grade = 1;
UPDATE monster_grades SET experience = 110 WHERE monster_id = 2347 AND grade = 2;
UPDATE monster_grades SET experience = 120 WHERE monster_id = 2347 AND grade = 3;
UPDATE monster_grades SET experience = 130 WHERE monster_id = 2347 AND grade = 4;
UPDATE monster_grades SET experience = 140 WHERE monster_id = 2347 AND grade = 5;
-- Pissdane l'Insipide : Pissenlit Diabolique (79)
UPDATE monster_grades SET experience = 396 WHERE monster_id = 2348 AND grade = 1;
UPDATE monster_grades SET experience = 598 WHERE monster_id = 2348 AND grade = 2;
UPDATE monster_grades SET experience = 800 WHERE monster_id = 2348 AND grade = 3;
UPDATE monster_grades SET experience = 1682 WHERE monster_id = 2348 AND grade = 4;
UPDATE monster_grades SET experience = 1894 WHERE monster_id = 2348 AND grade = 5;
-- Preskapwal le Tendancieux : Prespic (103)
UPDATE monster_grades SET experience = 3600 WHERE monster_id = 2349 AND grade = 1;
UPDATE monster_grades SET experience = 4600 WHERE monster_id = 2349 AND grade = 2;
UPDATE monster_grades SET experience = 5600 WHERE monster_id = 2349 AND grade = 3;
UPDATE monster_grades SET experience = 6600 WHERE monster_id = 2349 AND grade = 4;
UPDATE monster_grades SET experience = 7600 WHERE monster_id = 2349 AND grade = 5;
-- Radoutable le Craint : Rat d'Egoutant malade (465)
UPDATE monster_grades SET experience = 5000 WHERE monster_id = 2350 AND grade = 1;
UPDATE monster_grades SET experience = 5000 WHERE monster_id = 2350 AND grade = 2;
UPDATE monster_grades SET experience = 5000 WHERE monster_id = 2350 AND grade = 3;
UPDATE monster_grades SET experience = 5000 WHERE monster_id = 2350 AND grade = 4;
UPDATE monster_grades SET experience = 5000 WHERE monster_id = 2350 AND grade = 5;
-- Rauligo le Sale : Raul Mops (926)
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2351 AND grade = 1;
UPDATE monster_grades SET experience = 23000 WHERE monster_id = 2351 AND grade = 2;
UPDATE monster_grades SET experience = 30000 WHERE monster_id = 2351 AND grade = 3;
UPDATE monster_grades SET experience = 37000 WHERE monster_id = 2351 AND grade = 4;
UPDATE monster_grades SET experience = 44000 WHERE monster_id = 2351 AND grade = 5;
-- Roz la Magicienne : Rose Démoniaque (78)
UPDATE monster_grades SET experience = 802 WHERE monster_id = 2352 AND grade = 1;
UPDATE monster_grades SET experience = 1062 WHERE monster_id = 2352 AND grade = 2;
UPDATE monster_grades SET experience = 1262 WHERE monster_id = 2352 AND grade = 3;
UPDATE monster_grades SET experience = 1462 WHERE monster_id = 2352 AND grade = 4;
UPDATE monster_grades SET experience = 1664 WHERE monster_id = 2352 AND grade = 5;
-- Sangria le Fruité : Sanglier (104)
UPDATE monster_grades SET experience = 2402 WHERE monster_id = 2353 AND grade = 1;
UPDATE monster_grades SET experience = 2874 WHERE monster_id = 2353 AND grade = 2;
UPDATE monster_grades SET experience = 3086 WHERE monster_id = 2353 AND grade = 3;
UPDATE monster_grades SET experience = 3618 WHERE monster_id = 2353 AND grade = 4;
UPDATE monster_grades SET experience = 5396 WHERE monster_id = 2353 AND grade = 5;
-- Sourizoto le Collant : Souris Grise (126)
UPDATE monster_grades SET experience = 170 WHERE monster_id = 2354 AND grade = 1;
UPDATE monster_grades SET experience = 174 WHERE monster_id = 2354 AND grade = 2;
UPDATE monster_grades SET experience = 178 WHERE monster_id = 2354 AND grade = 3;
UPDATE monster_grades SET experience = 182 WHERE monster_id = 2354 AND grade = 4;
UPDATE monster_grades SET experience = 186 WHERE monster_id = 2354 AND grade = 5;
-- Tofuldebeu l'Explosif : Tofu (98)
UPDATE monster_grades SET experience = 202 WHERE monster_id = 2355 AND grade = 1;
UPDATE monster_grades SET experience = 364 WHERE monster_id = 2355 AND grade = 2;
UPDATE monster_grades SET experience = 526 WHERE monster_id = 2355 AND grade = 3;
UPDATE monster_grades SET experience = 688 WHERE monster_id = 2355 AND grade = 4;
UPDATE monster_grades SET experience = 850 WHERE monster_id = 2355 AND grade = 5;
-- Tofurapin le Pétri : Tofu Malade (473)
UPDATE monster_grades SET experience = 140 WHERE monster_id = 2356 AND grade = 1;
UPDATE monster_grades SET experience = 252 WHERE monster_id = 2356 AND grade = 2;
UPDATE monster_grades SET experience = 364 WHERE monster_id = 2356 AND grade = 3;
UPDATE monster_grades SET experience = 476 WHERE monster_id = 2356 AND grade = 4;
UPDATE monster_grades SET experience = 588 WHERE monster_id = 2356 AND grade = 5;
-- Tofumanchou l'Empereur : Tofu Maléfique (111)
UPDATE monster_grades SET experience = 386 WHERE monster_id = 2357 AND grade = 1;
UPDATE monster_grades SET experience = 402 WHERE monster_id = 2357 AND grade = 2;
UPDATE monster_grades SET experience = 578 WHERE monster_id = 2357 AND grade = 3;
UPDATE monster_grades SET experience = 590 WHERE monster_id = 2357 AND grade = 4;
UPDATE monster_grades SET experience = 602 WHERE monster_id = 2357 AND grade = 5;
-- Tour le Vice : Tournesol Sauvage (48)
UPDATE monster_grades SET experience = 1682 WHERE monster_id = 2358 AND grade = 1;
UPDATE monster_grades SET experience = 2396 WHERE monster_id = 2358 AND grade = 2;
UPDATE monster_grades SET experience = 2910 WHERE monster_id = 2358 AND grade = 3;
UPDATE monster_grades SET experience = 3364 WHERE monster_id = 2358 AND grade = 4;
UPDATE monster_grades SET experience = 3618 WHERE monster_id = 2358 AND grade = 5;
-- Maître Onom le Régulier : Maître Bolet (371)
UPDATE monster_grades SET experience = 14596 WHERE monster_id = 2359 AND grade = 1;
UPDATE monster_grades SET experience = 15906 WHERE monster_id = 2359 AND grade = 2;
UPDATE monster_grades SET experience = 17216 WHERE monster_id = 2359 AND grade = 3;
UPDATE monster_grades SET experience = 18526 WHERE monster_id = 2359 AND grade = 4;
UPDATE monster_grades SET experience = 19836 WHERE monster_id = 2359 AND grade = 5;
-- Ecorfé la Vive : Fécorce (1075)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2360 AND grade = 1;
UPDATE monster_grades SET experience = 45000 WHERE monster_id = 2360 AND grade = 2;
UPDATE monster_grades SET experience = 50000 WHERE monster_id = 2360 AND grade = 3;
UPDATE monster_grades SET experience = 55000 WHERE monster_id = 2360 AND grade = 4;
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2360 AND grade = 5;
-- Tourbiket le Virevoletant : Tourbassingue (1058)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2361 AND grade = 1;
UPDATE monster_grades SET experience = 50000 WHERE monster_id = 2361 AND grade = 2;
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2361 AND grade = 3;
UPDATE monster_grades SET experience = 70000 WHERE monster_id = 2361 AND grade = 4;
UPDATE monster_grades SET experience = 80000 WHERE monster_id = 2361 AND grade = 5;
-- Bouliver le Géant : Bourbassingue (1059)
UPDATE monster_grades SET experience = 46000 WHERE monster_id = 2363 AND grade = 1;
UPDATE monster_grades SET experience = 51000 WHERE monster_id = 2363 AND grade = 2;
UPDATE monster_grades SET experience = 56000 WHERE monster_id = 2363 AND grade = 3;
UPDATE monster_grades SET experience = 61000 WHERE monster_id = 2363 AND grade = 4;
UPDATE monster_grades SET experience = 66000 WHERE monster_id = 2363 AND grade = 5;
-- Dragstore le Généraliste : DragOeuf Doré immature (75)
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2367 AND grade = 1;
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2367 AND grade = 2;
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2367 AND grade = 3;
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2367 AND grade = 4;
UPDATE monster_grades SET experience = 22000 WHERE monster_id = 2367 AND grade = 5;
-- Dragtula l'Ancien : DragOeuf de Saphir immature (170)
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2368 AND grade = 1;
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2368 AND grade = 2;
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2368 AND grade = 3;
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2368 AND grade = 4;
UPDATE monster_grades SET experience = 22000 WHERE monster_id = 2368 AND grade = 5;
-- Dragstik le Frustre : DragOeuf Blanc immature (90)
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2369 AND grade = 1;
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2369 AND grade = 2;
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2369 AND grade = 3;
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2369 AND grade = 4;
UPDATE monster_grades SET experience = 22000 WHERE monster_id = 2369 AND grade = 5;
-- Fansissla l'Âne : Fantôme Léopardo (586)
UPDATE monster_grades SET experience = 146000 WHERE monster_id = 2370 AND grade = 1;
UPDATE monster_grades SET experience = 156000 WHERE monster_id = 2370 AND grade = 2;
UPDATE monster_grades SET experience = 166000 WHERE monster_id = 2370 AND grade = 3;
UPDATE monster_grades SET experience = 176000 WHERE monster_id = 2370 AND grade = 4;
UPDATE monster_grades SET experience = 186000 WHERE monster_id = 2370 AND grade = 5;
-- Geloliaine l'Aérien : Gelée Menthe (56)
UPDATE monster_grades SET experience = 760 WHERE monster_id = 2371 AND grade = 1;
UPDATE monster_grades SET experience = 1250 WHERE monster_id = 2371 AND grade = 2;
UPDATE monster_grades SET experience = 1620 WHERE monster_id = 2371 AND grade = 3;
UPDATE monster_grades SET experience = 2850 WHERE monster_id = 2371 AND grade = 4;
UPDATE monster_grades SET experience = 3200 WHERE monster_id = 2371 AND grade = 5;
-- Dragmoclaiss le Fataliste : DragOeuf de Saphir (88)
UPDATE monster_grades SET experience = 24000 WHERE monster_id = 2372 AND grade = 1;
UPDATE monster_grades SET experience = 26000 WHERE monster_id = 2372 AND grade = 2;
UPDATE monster_grades SET experience = 28000 WHERE monster_id = 2372 AND grade = 3;
UPDATE monster_grades SET experience = 30000 WHERE monster_id = 2372 AND grade = 4;
UPDATE monster_grades SET experience = 32000 WHERE monster_id = 2372 AND grade = 5;
-- Champoul l'Illuminé : Champbis (1157)
UPDATE monster_grades SET experience = 110000 WHERE monster_id = 2373 AND grade = 1;
UPDATE monster_grades SET experience = 134000 WHERE monster_id = 2373 AND grade = 2;
UPDATE monster_grades SET experience = 158000 WHERE monster_id = 2373 AND grade = 3;
UPDATE monster_grades SET experience = 182000 WHERE monster_id = 2373 AND grade = 4;
UPDATE monster_grades SET experience = 206000 WHERE monster_id = 2373 AND grade = 5;
-- Fanhopruno le Gourmet : Fantôme Soryo Firefoux (585)
UPDATE monster_grades SET experience = 350000 WHERE monster_id = 2374 AND grade = 1;
UPDATE monster_grades SET experience = 350000 WHERE monster_id = 2374 AND grade = 2;
UPDATE monster_grades SET experience = 350000 WHERE monster_id = 2374 AND grade = 3;
UPDATE monster_grades SET experience = 350000 WHERE monster_id = 2374 AND grade = 4;
UPDATE monster_grades SET experience = 350000 WHERE monster_id = 2374 AND grade = 5;
-- Gelaviv le Glaçon : Gelée Fraise (57)
UPDATE monster_grades SET experience = 6400 WHERE monster_id = 2376 AND grade = 1;
UPDATE monster_grades SET experience = 7190 WHERE monster_id = 2376 AND grade = 2;
UPDATE monster_grades SET experience = 7930 WHERE monster_id = 2376 AND grade = 3;
UPDATE monster_grades SET experience = 8304 WHERE monster_id = 2376 AND grade = 4;
UPDATE monster_grades SET experience = 9740 WHERE monster_id = 2376 AND grade = 5;
-- Dragstayr le Fonceur : DragOeuf Blanc (76)
UPDATE monster_grades SET experience = 24000 WHERE monster_id = 2377 AND grade = 1;
UPDATE monster_grades SET experience = 26000 WHERE monster_id = 2377 AND grade = 2;
UPDATE monster_grades SET experience = 28000 WHERE monster_id = 2377 AND grade = 3;
UPDATE monster_grades SET experience = 30000 WHERE monster_id = 2377 AND grade = 4;
UPDATE monster_grades SET experience = 32000 WHERE monster_id = 2377 AND grade = 5;
-- Cromikay le Néophyte : Croc Gland (299)
UPDATE monster_grades SET experience = 3316 WHERE monster_id = 2378 AND grade = 1;
UPDATE monster_grades SET experience = 3500 WHERE monster_id = 2378 AND grade = 2;
UPDATE monster_grades SET experience = 3684 WHERE monster_id = 2378 AND grade = 3;
UPDATE monster_grades SET experience = 3868 WHERE monster_id = 2378 AND grade = 4;
UPDATE monster_grades SET experience = 4052 WHERE monster_id = 2378 AND grade = 5;
-- Draglida la Disparue : Dragodinde Amande Sauvage (171)
UPDATE monster_grades SET experience = 3800 WHERE monster_id = 2379 AND grade = 1;
UPDATE monster_grades SET experience = 4100 WHERE monster_id = 2379 AND grade = 2;
UPDATE monster_grades SET experience = 4400 WHERE monster_id = 2379 AND grade = 3;
UPDATE monster_grades SET experience = 4700 WHERE monster_id = 2379 AND grade = 4;
UPDATE monster_grades SET experience = 5000 WHERE monster_id = 2379 AND grade = 5;
-- Abrinos le Clair : Abrakleur Clair (1047)
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2381 AND grade = 1;
UPDATE monster_grades SET experience = 74000 WHERE monster_id = 2381 AND grade = 2;
UPDATE monster_grades SET experience = 88000 WHERE monster_id = 2381 AND grade = 3;
UPDATE monster_grades SET experience = 102000 WHERE monster_id = 2381 AND grade = 4;
UPDATE monster_grades SET experience = 116000 WHERE monster_id = 2381 AND grade = 5;
-- Toutouf le Velu : Bitouf Aérien (1020)
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2382 AND grade = 1;
UPDATE monster_grades SET experience = 70000 WHERE monster_id = 2382 AND grade = 2;
UPDATE monster_grades SET experience = 80000 WHERE monster_id = 2382 AND grade = 3;
UPDATE monster_grades SET experience = 90000 WHERE monster_id = 2382 AND grade = 4;
UPDATE monster_grades SET experience = 100000 WHERE monster_id = 2382 AND grade = 5;
-- Poolopo la Traditionnelle : Poolay (1043)
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2383 AND grade = 1;
UPDATE monster_grades SET experience = 66000 WHERE monster_id = 2383 AND grade = 2;
UPDATE monster_grades SET experience = 72000 WHERE monster_id = 2383 AND grade = 3;
UPDATE monster_grades SET experience = 78000 WHERE monster_id = 2383 AND grade = 4;
UPDATE monster_grades SET experience = 84000 WHERE monster_id = 2383 AND grade = 5;
-- Aboudbra le Porteur : Aboub (384)
UPDATE monster_grades SET experience = 12600 WHERE monster_id = 2384 AND grade = 1;
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2384 AND grade = 2;
UPDATE monster_grades SET experience = 15400 WHERE monster_id = 2384 AND grade = 3;
UPDATE monster_grades SET experience = 16800 WHERE monster_id = 2384 AND grade = 4;
UPDATE monster_grades SET experience = 18200 WHERE monster_id = 2384 AND grade = 5;
-- Abrakadnuzar : Abrakne (650)
UPDATE monster_grades SET experience = 8000 WHERE monster_id = 2385 AND grade = 1;
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2385 AND grade = 2;
UPDATE monster_grades SET experience = 11200 WHERE monster_id = 2385 AND grade = 3;
UPDATE monster_grades SET experience = 12800 WHERE monster_id = 2385 AND grade = 4;
UPDATE monster_grades SET experience = 14400 WHERE monster_id = 2385 AND grade = 5;
-- Abraklette le Fondant : Abrakne Sombre (651)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2386 AND grade = 1;
UPDATE monster_grades SET experience = 43000 WHERE monster_id = 2386 AND grade = 2;
UPDATE monster_grades SET experience = 46000 WHERE monster_id = 2386 AND grade = 3;
UPDATE monster_grades SET experience = 49000 WHERE monster_id = 2386 AND grade = 4;
UPDATE monster_grades SET experience = 52000 WHERE monster_id = 2386 AND grade = 5;
-- Abrakanette l'Encapsulé : Abraknyde Sombre (253)
UPDATE monster_grades SET experience = 34600 WHERE monster_id = 2388 AND grade = 1;
UPDATE monster_grades SET experience = 36200 WHERE monster_id = 2388 AND grade = 2;
UPDATE monster_grades SET experience = 37800 WHERE monster_id = 2388 AND grade = 3;
UPDATE monster_grades SET experience = 39400 WHERE monster_id = 2388 AND grade = 4;
UPDATE monster_grades SET experience = 41000 WHERE monster_id = 2388 AND grade = 5;
-- Abrakildas le Vénérable : Abraknyde Vénérable (254)
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2389 AND grade = 1;
UPDATE monster_grades SET experience = 17000 WHERE monster_id = 2389 AND grade = 2;
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2389 AND grade = 3;
UPDATE monster_grades SET experience = 19000 WHERE monster_id = 2389 AND grade = 4;
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2389 AND grade = 5;
-- Ameur la Laide : Amlub (385)
UPDATE monster_grades SET experience = 12600 WHERE monster_id = 2391 AND grade = 1;
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2391 AND grade = 2;
UPDATE monster_grades SET experience = 15400 WHERE monster_id = 2391 AND grade = 3;
UPDATE monster_grades SET experience = 16800 WHERE monster_id = 2391 AND grade = 4;
UPDATE monster_grades SET experience = 18200 WHERE monster_id = 2391 AND grade = 5;
-- Arakozette l'Intrépide : Araknawa (520)
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2392 AND grade = 1;
UPDATE monster_grades SET experience = 9000 WHERE monster_id = 2392 AND grade = 2;
UPDATE monster_grades SET experience = 11000 WHERE monster_id = 2392 AND grade = 3;
UPDATE monster_grades SET experience = 13000 WHERE monster_id = 2392 AND grade = 4;
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2392 AND grade = 5;
-- Araknay la Galopante : Arakne Agressive (255)
UPDATE monster_grades SET experience = 640 WHERE monster_id = 2393 AND grade = 1;
UPDATE monster_grades SET experience = 820 WHERE monster_id = 2393 AND grade = 2;
UPDATE monster_grades SET experience = 1000 WHERE monster_id = 2393 AND grade = 3;
UPDATE monster_grades SET experience = 1180 WHERE monster_id = 2393 AND grade = 4;
UPDATE monster_grades SET experience = 1360 WHERE monster_id = 2393 AND grade = 5;
-- Bistou le Quêteur : Biblop Indigo (277)
UPDATE monster_grades SET experience = 3000 WHERE monster_id = 2396 AND grade = 1;
UPDATE monster_grades SET experience = 4000 WHERE monster_id = 2396 AND grade = 2;
UPDATE monster_grades SET experience = 5000 WHERE monster_id = 2396 AND grade = 3;
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2396 AND grade = 4;
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2396 AND grade = 5;
-- Porfavor le Quémandeur : Berger Porkass (344)
UPDATE monster_grades SET experience = 3370 WHERE monster_id = 2397 AND grade = 1;
UPDATE monster_grades SET experience = 3792 WHERE monster_id = 2397 AND grade = 2;
UPDATE monster_grades SET experience = 5792 WHERE monster_id = 2397 AND grade = 3;
UPDATE monster_grades SET experience = 7792 WHERE monster_id = 2397 AND grade = 4;
UPDATE monster_grades SET experience = 9792 WHERE monster_id = 2397 AND grade = 5;
-- Bambono le Divin : Bambouto Sacré (546)
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2398 AND grade = 1;
UPDATE monster_grades SET experience = 38000 WHERE monster_id = 2398 AND grade = 2;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2398 AND grade = 3;
UPDATE monster_grades SET experience = 46000 WHERE monster_id = 2398 AND grade = 4;
UPDATE monster_grades SET experience = 50000 WHERE monster_id = 2398 AND grade = 5;
-- Bilvoezé le Bonimenteur : Biblop Coco (278)
UPDATE monster_grades SET experience = 3000 WHERE monster_id = 2399 AND grade = 1;
UPDATE monster_grades SET experience = 4000 WHERE monster_id = 2399 AND grade = 2;
UPDATE monster_grades SET experience = 5000 WHERE monster_id = 2399 AND grade = 3;
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2399 AND grade = 4;
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2399 AND grade = 5;
-- Bi le Partageur : Biblop Griotte (279)
UPDATE monster_grades SET experience = 3000 WHERE monster_id = 2400 AND grade = 1;
UPDATE monster_grades SET experience = 4000 WHERE monster_id = 2400 AND grade = 2;
UPDATE monster_grades SET experience = 5000 WHERE monster_id = 2400 AND grade = 3;
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2400 AND grade = 4;
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2400 AND grade = 5;
-- Bistou le Rieur : Biblop Reinette (280)
UPDATE monster_grades SET experience = 3000 WHERE monster_id = 2401 AND grade = 1;
UPDATE monster_grades SET experience = 4000 WHERE monster_id = 2401 AND grade = 2;
UPDATE monster_grades SET experience = 5000 WHERE monster_id = 2401 AND grade = 3;
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2401 AND grade = 4;
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2401 AND grade = 5;
-- Tiwa'Missou le Gateux : Black Tiwabbit (68)
UPDATE monster_grades SET experience = 1600 WHERE monster_id = 2402 AND grade = 1;
UPDATE monster_grades SET experience = 1800 WHERE monster_id = 2402 AND grade = 2;
UPDATE monster_grades SET experience = 2000 WHERE monster_id = 2402 AND grade = 3;
UPDATE monster_grades SET experience = 2200 WHERE monster_id = 2402 AND grade = 4;
UPDATE monster_grades SET experience = 2400 WHERE monster_id = 2402 AND grade = 5;
-- Wagnagnah le Sanglant : Black Wabbit (65)
UPDATE monster_grades SET experience = 5802 WHERE monster_id = 2403 AND grade = 1;
UPDATE monster_grades SET experience = 5990 WHERE monster_id = 2403 AND grade = 2;
UPDATE monster_grades SET experience = 6178 WHERE monster_id = 2403 AND grade = 3;
UPDATE monster_grades SET experience = 6366 WHERE monster_id = 2403 AND grade = 4;
UPDATE monster_grades SET experience = 6554 WHERE monster_id = 2403 AND grade = 5;
-- Blorie L'assourdissante : Blop Coco (273)
UPDATE monster_grades SET experience = 14200 WHERE monster_id = 2404 AND grade = 1;
UPDATE monster_grades SET experience = 15200 WHERE monster_id = 2404 AND grade = 2;
UPDATE monster_grades SET experience = 16200 WHERE monster_id = 2404 AND grade = 3;
UPDATE monster_grades SET experience = 17200 WHERE monster_id = 2404 AND grade = 4;
UPDATE monster_grades SET experience = 18200 WHERE monster_id = 2404 AND grade = 5;
-- Blordur l'Infect : Blop Griotte (275)
UPDATE monster_grades SET experience = 14200 WHERE monster_id = 2405 AND grade = 1;
UPDATE monster_grades SET experience = 15200 WHERE monster_id = 2405 AND grade = 2;
UPDATE monster_grades SET experience = 16200 WHERE monster_id = 2405 AND grade = 3;
UPDATE monster_grades SET experience = 17200 WHERE monster_id = 2405 AND grade = 4;
UPDATE monster_grades SET experience = 18200 WHERE monster_id = 2405 AND grade = 5;
-- Bloporte le Veule : Blop Indigo (274)
UPDATE monster_grades SET experience = 14200 WHERE monster_id = 2406 AND grade = 1;
UPDATE monster_grades SET experience = 15200 WHERE monster_id = 2406 AND grade = 2;
UPDATE monster_grades SET experience = 16200 WHERE monster_id = 2406 AND grade = 3;
UPDATE monster_grades SET experience = 17200 WHERE monster_id = 2406 AND grade = 4;
UPDATE monster_grades SET experience = 18200 WHERE monster_id = 2406 AND grade = 5;
-- Blof l'Apathique : Blop Reinette (276)
UPDATE monster_grades SET experience = 14200 WHERE monster_id = 2407 AND grade = 1;
UPDATE monster_grades SET experience = 15200 WHERE monster_id = 2407 AND grade = 2;
UPDATE monster_grades SET experience = 16200 WHERE monster_id = 2407 AND grade = 3;
UPDATE monster_grades SET experience = 17200 WHERE monster_id = 2407 AND grade = 4;
UPDATE monster_grades SET experience = 18200 WHERE monster_id = 2407 AND grade = 5;
-- Boombata le Garde : Boomba (228)
UPDATE monster_grades SET experience = 8904 WHERE monster_id = 2408 AND grade = 1;
UPDATE monster_grades SET experience = 10366 WHERE monster_id = 2408 AND grade = 2;
UPDATE monster_grades SET experience = 11828 WHERE monster_id = 2408 AND grade = 3;
UPDATE monster_grades SET experience = 13290 WHERE monster_id = 2408 AND grade = 4;
UPDATE monster_grades SET experience = 14752 WHERE monster_id = 2408 AND grade = 5;
-- Bulleur le Dormeur : Bulbambou (548)
UPDATE monster_grades SET experience = 4000 WHERE monster_id = 2411 AND grade = 1;
UPDATE monster_grades SET experience = 4600 WHERE monster_id = 2411 AND grade = 2;
UPDATE monster_grades SET experience = 5200 WHERE monster_id = 2411 AND grade = 3;
UPDATE monster_grades SET experience = 5800 WHERE monster_id = 2411 AND grade = 4;
UPDATE monster_grades SET experience = 6400 WHERE monster_id = 2411 AND grade = 5;
-- Bramin le Bicéphale : Braconnier (525)
UPDATE monster_grades SET experience = 30000 WHERE monster_id = 2412 AND grade = 1;
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2412 AND grade = 2;
UPDATE monster_grades SET experience = 38000 WHERE monster_id = 2412 AND grade = 3;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2412 AND grade = 4;
UPDATE monster_grades SET experience = 46000 WHERE monster_id = 2412 AND grade = 5;
-- Buldeflore le Pénétrant : Bulbiflore (515)
UPDATE monster_grades SET experience = 3800 WHERE monster_id = 2413 AND grade = 1;
UPDATE monster_grades SET experience = 4600 WHERE monster_id = 2413 AND grade = 2;
UPDATE monster_grades SET experience = 5400 WHERE monster_id = 2413 AND grade = 3;
UPDATE monster_grades SET experience = 6200 WHERE monster_id = 2413 AND grade = 4;
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2413 AND grade = 5;
-- Bulgig le Danseur : Bulbig (519)
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2414 AND grade = 1;
UPDATE monster_grades SET experience = 21000 WHERE monster_id = 2414 AND grade = 2;
UPDATE monster_grades SET experience = 22000 WHERE monster_id = 2414 AND grade = 3;
UPDATE monster_grades SET experience = 23000 WHERE monster_id = 2414 AND grade = 4;
UPDATE monster_grades SET experience = 24000 WHERE monster_id = 2414 AND grade = 5;
-- Bulsavon le Gonflé : Bulbuisson (518)
UPDATE monster_grades SET experience = 12000 WHERE monster_id = 2415 AND grade = 1;
UPDATE monster_grades SET experience = 13000 WHERE monster_id = 2415 AND grade = 2;
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2415 AND grade = 3;
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2415 AND grade = 4;
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2415 AND grade = 5;
-- Bworkasse le Dégoutant : Bwork (876)
UPDATE monster_grades SET experience = 6644 WHERE monster_id = 2416 AND grade = 1;
UPDATE monster_grades SET experience = 7550 WHERE monster_id = 2416 AND grade = 2;
UPDATE monster_grades SET experience = 9660 WHERE monster_id = 2416 AND grade = 3;
UPDATE monster_grades SET experience = 11952 WHERE monster_id = 2416 AND grade = 4;
UPDATE monster_grades SET experience = 16226 WHERE monster_id = 2416 AND grade = 5;
-- Barchwork le Multicolore : Bwork Archer (74)
UPDATE monster_grades SET experience = 5436 WHERE monster_id = 2417 AND grade = 1;
UPDATE monster_grades SET experience = 6040 WHERE monster_id = 2417 AND grade = 2;
UPDATE monster_grades SET experience = 6946 WHERE monster_id = 2417 AND grade = 3;
UPDATE monster_grades SET experience = 7852 WHERE monster_id = 2417 AND grade = 4;
UPDATE monster_grades SET experience = 9982 WHERE monster_id = 2417 AND grade = 5;
-- Bwormage le Respectueux : Bwork Mage (53)
UPDATE monster_grades SET experience = 3630 WHERE monster_id = 2418 AND grade = 1;
UPDATE monster_grades SET experience = 5134 WHERE monster_id = 2418 AND grade = 2;
UPDATE monster_grades SET experience = 6200 WHERE monster_id = 2418 AND grade = 3;
UPDATE monster_grades SET experience = 7500 WHERE monster_id = 2418 AND grade = 4;
UPDATE monster_grades SET experience = 9020 WHERE monster_id = 2418 AND grade = 5;
-- Caboume l'Artilleur : Canon Dorf (231)
UPDATE monster_grades SET experience = 18004 WHERE monster_id = 2419 AND grade = 1;
UPDATE monster_grades SET experience = 18396 WHERE monster_id = 2419 AND grade = 2;
UPDATE monster_grades SET experience = 18788 WHERE monster_id = 2419 AND grade = 3;
UPDATE monster_grades SET experience = 19180 WHERE monster_id = 2419 AND grade = 4;
UPDATE monster_grades SET experience = 19572 WHERE monster_id = 2419 AND grade = 5;
-- Cavordemal le Sorcier : Cavalier Porkass (343)
UPDATE monster_grades SET experience = 10000 WHERE monster_id = 2420 AND grade = 1;
UPDATE monster_grades SET experience = 12000 WHERE monster_id = 2420 AND grade = 2;
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2420 AND grade = 3;
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2420 AND grade = 4;
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2420 AND grade = 5;
-- Chaffoin le Sournois : Chafer Fantassin (396)
UPDATE monster_grades SET experience = 9000 WHERE monster_id = 2421 AND grade = 1;
UPDATE monster_grades SET experience = 10300 WHERE monster_id = 2421 AND grade = 2;
UPDATE monster_grades SET experience = 11600 WHERE monster_id = 2421 AND grade = 3;
UPDATE monster_grades SET experience = 12900 WHERE monster_id = 2421 AND grade = 4;
UPDATE monster_grades SET experience = 14200 WHERE monster_id = 2421 AND grade = 5;
-- Chafrit le Barbare : Chafer d'élite (292)
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2422 AND grade = 1;
UPDATE monster_grades SET experience = 19000 WHERE monster_id = 2422 AND grade = 2;
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2422 AND grade = 3;
UPDATE monster_grades SET experience = 21000 WHERE monster_id = 2422 AND grade = 4;
UPDATE monster_grades SET experience = 22000 WHERE monster_id = 2422 AND grade = 5;
-- Chamitant le Dillettante : Chaman d'Egoutant (447)
UPDATE monster_grades SET experience = 16306 WHERE monster_id = 2423 AND grade = 1;
UPDATE monster_grades SET experience = 16736 WHERE monster_id = 2423 AND grade = 2;
UPDATE monster_grades SET experience = 17166 WHERE monster_id = 2423 AND grade = 3;
UPDATE monster_grades SET experience = 17596 WHERE monster_id = 2423 AND grade = 4;
UPDATE monster_grades SET experience = 18026 WHERE monster_id = 2423 AND grade = 5;
-- Champayt l'Odorant : Champa Bleu (654)
UPDATE monster_grades SET experience = 5600 WHERE monster_id = 2424 AND grade = 1;
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2424 AND grade = 2;
UPDATE monster_grades SET experience = 6400 WHERE monster_id = 2424 AND grade = 3;
UPDATE monster_grades SET experience = 6800 WHERE monster_id = 2424 AND grade = 4;
UPDATE monster_grades SET experience = 7200 WHERE monster_id = 2424 AND grade = 5;
-- Chamflay le Ballonné : Champa Marron (655)
UPDATE monster_grades SET experience = 5600 WHERE monster_id = 2425 AND grade = 1;
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2425 AND grade = 2;
UPDATE monster_grades SET experience = 6400 WHERE monster_id = 2425 AND grade = 3;
UPDATE monster_grades SET experience = 6800 WHERE monster_id = 2425 AND grade = 4;
UPDATE monster_grades SET experience = 7200 WHERE monster_id = 2425 AND grade = 5;
-- Chamdblé le Cultivé : Champa Rouge (653)
UPDATE monster_grades SET experience = 5600 WHERE monster_id = 2426 AND grade = 1;
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2426 AND grade = 2;
UPDATE monster_grades SET experience = 6400 WHERE monster_id = 2426 AND grade = 3;
UPDATE monster_grades SET experience = 6800 WHERE monster_id = 2426 AND grade = 4;
UPDATE monster_grades SET experience = 7200 WHERE monster_id = 2426 AND grade = 5;
-- Champayr le Disjoncté : Champa Vert (652)
UPDATE monster_grades SET experience = 2400 WHERE monster_id = 2427 AND grade = 1;
UPDATE monster_grades SET experience = 2800 WHERE monster_id = 2427 AND grade = 2;
UPDATE monster_grades SET experience = 3200 WHERE monster_id = 2427 AND grade = 3;
UPDATE monster_grades SET experience = 3600 WHERE monster_id = 2427 AND grade = 4;
UPDATE monster_grades SET experience = 4000 WHERE monster_id = 2427 AND grade = 5;
-- Crok le Beau : Chef Crocodaille (263)
UPDATE monster_grades SET experience = 26960 WHERE monster_id = 2428 AND grade = 1;
UPDATE monster_grades SET experience = 29706 WHERE monster_id = 2428 AND grade = 2;
UPDATE monster_grades SET experience = 32452 WHERE monster_id = 2428 AND grade = 3;
UPDATE monster_grades SET experience = 35198 WHERE monster_id = 2428 AND grade = 4;
UPDATE monster_grades SET experience = 37944 WHERE monster_id = 2428 AND grade = 5;
-- Koamag'oel le Défiguré : Chevaucheur Koalak (759)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2429 AND grade = 1;
UPDATE monster_grades SET experience = 44000 WHERE monster_id = 2429 AND grade = 2;
UPDATE monster_grades SET experience = 48000 WHERE monster_id = 2429 AND grade = 3;
UPDATE monster_grades SET experience = 52000 WHERE monster_id = 2429 AND grade = 4;
UPDATE monster_grades SET experience = 56000 WHERE monster_id = 2429 AND grade = 5;
-- Chevaustine le Reconstruit : Chevaucheur de Karne (62)
UPDATE monster_grades SET experience = 2896 WHERE monster_id = 2430 AND grade = 1;
UPDATE monster_grades SET experience = 3388 WHERE monster_id = 2430 AND grade = 2;
UPDATE monster_grades SET experience = 3880 WHERE monster_id = 2430 AND grade = 3;
UPDATE monster_grades SET experience = 5180 WHERE monster_id = 2430 AND grade = 4;
UPDATE monster_grades SET experience = 5960 WHERE monster_id = 2430 AND grade = 5;
-- Citassaté le Service : Citwouille (207)
UPDATE monster_grades SET experience = 1000 WHERE monster_id = 2431 AND grade = 1;
UPDATE monster_grades SET experience = 2500 WHERE monster_id = 2431 AND grade = 2;
UPDATE monster_grades SET experience = 4000 WHERE monster_id = 2431 AND grade = 3;
UPDATE monster_grades SET experience = 5500 WHERE monster_id = 2431 AND grade = 4;
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2431 AND grade = 5;
-- Farlon l'Enfant : Cochon de Farle (603)
UPDATE monster_grades SET experience = 10000 WHERE monster_id = 2432 AND grade = 1;
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2432 AND grade = 2;
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2432 AND grade = 3;
UPDATE monster_grades SET experience = 25000 WHERE monster_id = 2432 AND grade = 4;
UPDATE monster_grades SET experience = 30000 WHERE monster_id = 2432 AND grade = 5;
-- Codenlgaz le Problème : Codem (386)
UPDATE monster_grades SET experience = 12600 WHERE monster_id = 2433 AND grade = 1;
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2433 AND grade = 2;
UPDATE monster_grades SET experience = 15400 WHERE monster_id = 2433 AND grade = 3;
UPDATE monster_grades SET experience = 16800 WHERE monster_id = 2433 AND grade = 4;
UPDATE monster_grades SET experience = 18200 WHERE monster_id = 2433 AND grade = 5;
-- Cooligane le Névrosé : Cooleuvre (522)
UPDATE monster_grades SET experience = 14886 WHERE monster_id = 2434 AND grade = 1;
UPDATE monster_grades SET experience = 16406 WHERE monster_id = 2434 AND grade = 2;
UPDATE monster_grades SET experience = 17926 WHERE monster_id = 2434 AND grade = 3;
UPDATE monster_grades SET experience = 19446 WHERE monster_id = 2434 AND grade = 4;
UPDATE monster_grades SET experience = 20966 WHERE monster_id = 2434 AND grade = 5;
-- Crakmitaine le Faucheur : Craqueleur (106)
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2436 AND grade = 1;
UPDATE monster_grades SET experience = 9000 WHERE monster_id = 2436 AND grade = 2;
UPDATE monster_grades SET experience = 11000 WHERE monster_id = 2436 AND grade = 3;
UPDATE monster_grades SET experience = 13000 WHERE monster_id = 2436 AND grade = 4;
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2436 AND grade = 5;
-- Corpat le Vampire : Corbac (281)
UPDATE monster_grades SET experience = 4000 WHERE monster_id = 2437 AND grade = 1;
UPDATE monster_grades SET experience = 5000 WHERE monster_id = 2437 AND grade = 2;
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2437 AND grade = 3;
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2437 AND grade = 4;
UPDATE monster_grades SET experience = 8000 WHERE monster_id = 2437 AND grade = 5;
-- Cramikaz le Suicidaire : Craqueleur des plaines (293)
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2438 AND grade = 1;
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2438 AND grade = 2;
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2438 AND grade = 3;
UPDATE monster_grades SET experience = 17000 WHERE monster_id = 2438 AND grade = 4;
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2438 AND grade = 5;
-- Crolnareff l'Exilé : Crocodaille (261)
UPDATE monster_grades SET experience = 9046 WHERE monster_id = 2439 AND grade = 1;
UPDATE monster_grades SET experience = 9664 WHERE monster_id = 2439 AND grade = 2;
UPDATE monster_grades SET experience = 10282 WHERE monster_id = 2439 AND grade = 3;
UPDATE monster_grades SET experience = 10900 WHERE monster_id = 2439 AND grade = 4;
UPDATE monster_grades SET experience = 11518 WHERE monster_id = 2439 AND grade = 5;
-- Crognan le Barbare : Croc Gland enragé (397)
UPDATE monster_grades SET experience = 3000 WHERE monster_id = 2440 AND grade = 1;
UPDATE monster_grades SET experience = 3000 WHERE monster_id = 2440 AND grade = 2;
UPDATE monster_grades SET experience = 3000 WHERE monster_id = 2440 AND grade = 3;
UPDATE monster_grades SET experience = 3000 WHERE monster_id = 2440 AND grade = 4;
UPDATE monster_grades SET experience = 3000 WHERE monster_id = 2440 AND grade = 5;
-- Doktopuss le Maléfique : DoK Alako (747)
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2442 AND grade = 1;
UPDATE monster_grades SET experience = 17000 WHERE monster_id = 2442 AND grade = 2;
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2442 AND grade = 3;
UPDATE monster_grades SET experience = 19000 WHERE monster_id = 2442 AND grade = 4;
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2442 AND grade = 5;
-- Dragoeth le Penseur : DragOeuf Noir Eveillé (91)
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2445 AND grade = 1;
UPDATE monster_grades SET experience = 36000 WHERE monster_id = 2445 AND grade = 2;
UPDATE monster_grades SET experience = 38000 WHERE monster_id = 2445 AND grade = 3;
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2445 AND grade = 4;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2445 AND grade = 5;
-- Dragma le Bouillant : DragOeuf Doré éveillé (94)
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2446 AND grade = 1;
UPDATE monster_grades SET experience = 36000 WHERE monster_id = 2446 AND grade = 2;
UPDATE monster_grades SET experience = 38000 WHERE monster_id = 2446 AND grade = 3;
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2446 AND grade = 4;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2446 AND grade = 5;
-- Dragtonien le Malvoyant : DragOeuf de Saphir éveillé (95)
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2447 AND grade = 1;
UPDATE monster_grades SET experience = 36000 WHERE monster_id = 2447 AND grade = 2;
UPDATE monster_grades SET experience = 38000 WHERE monster_id = 2447 AND grade = 3;
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2447 AND grade = 4;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2447 AND grade = 5;
-- Dragoo le Cramoisi : DragOeuf Blanc éveillé (93)
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2448 AND grade = 1;
UPDATE monster_grades SET experience = 36000 WHERE monster_id = 2448 AND grade = 2;
UPDATE monster_grades SET experience = 38000 WHERE monster_id = 2448 AND grade = 3;
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2448 AND grade = 4;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2448 AND grade = 5;
-- Dragnostik le Sceptique : DragOeuf Noir (89)
UPDATE monster_grades SET experience = 24000 WHERE monster_id = 2449 AND grade = 1;
UPDATE monster_grades SET experience = 26000 WHERE monster_id = 2449 AND grade = 2;
UPDATE monster_grades SET experience = 28000 WHERE monster_id = 2449 AND grade = 3;
UPDATE monster_grades SET experience = 30000 WHERE monster_id = 2449 AND grade = 4;
UPDATE monster_grades SET experience = 32000 WHERE monster_id = 2449 AND grade = 5;
-- Dragkouine la Déguisée : DragOeuf Doré (87)
UPDATE monster_grades SET experience = 24000 WHERE monster_id = 2450 AND grade = 1;
UPDATE monster_grades SET experience = 26000 WHERE monster_id = 2450 AND grade = 2;
UPDATE monster_grades SET experience = 28000 WHERE monster_id = 2450 AND grade = 3;
UPDATE monster_grades SET experience = 30000 WHERE monster_id = 2450 AND grade = 4;
UPDATE monster_grades SET experience = 32000 WHERE monster_id = 2450 AND grade = 5;
-- Dragsta le Détendu : DragOeuf Noir immature (82)
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2451 AND grade = 1;
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2451 AND grade = 2;
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2451 AND grade = 3;
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2451 AND grade = 4;
UPDATE monster_grades SET experience = 22000 WHERE monster_id = 2451 AND grade = 5;
-- Dragobert le Monarque : Dragoeuf Volant (862)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2452 AND grade = 1;
UPDATE monster_grades SET experience = 44000 WHERE monster_id = 2452 AND grade = 2;
UPDATE monster_grades SET experience = 48000 WHERE monster_id = 2452 AND grade = 3;
UPDATE monster_grades SET experience = 52000 WHERE monster_id = 2452 AND grade = 4;
UPDATE monster_grades SET experience = 56000 WHERE monster_id = 2452 AND grade = 5;
-- Dragtopaile l'Excavateur : Dragoss Doré (886)
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2453 AND grade = 1;
UPDATE monster_grades SET experience = 22000 WHERE monster_id = 2453 AND grade = 2;
UPDATE monster_grades SET experience = 24000 WHERE monster_id = 2453 AND grade = 3;
UPDATE monster_grades SET experience = 26000 WHERE monster_id = 2453 AND grade = 4;
UPDATE monster_grades SET experience = 28000 WHERE monster_id = 2453 AND grade = 5;
-- Dragminster le Magicien : Dragoss de Saphir Eveillé (905)
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2454 AND grade = 1;
UPDATE monster_grades SET experience = 62000 WHERE monster_id = 2454 AND grade = 2;
UPDATE monster_grades SET experience = 64000 WHERE monster_id = 2454 AND grade = 3;
UPDATE monster_grades SET experience = 66000 WHERE monster_id = 2454 AND grade = 4;
UPDATE monster_grades SET experience = 68000 WHERE monster_id = 2454 AND grade = 5;
-- Dragalgan l'Effervescent : Dragoss Doré (886)
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2455 AND grade = 1;
UPDATE monster_grades SET experience = 22000 WHERE monster_id = 2455 AND grade = 2;
UPDATE monster_grades SET experience = 24000 WHERE monster_id = 2455 AND grade = 3;
UPDATE monster_grades SET experience = 26000 WHERE monster_id = 2455 AND grade = 4;
UPDATE monster_grades SET experience = 28000 WHERE monster_id = 2455 AND grade = 5;
-- Dragtarus le Bellâtre : Dragoss de Saphir Eveillé (905)
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2456 AND grade = 1;
UPDATE monster_grades SET experience = 62000 WHERE monster_id = 2456 AND grade = 2;
UPDATE monster_grades SET experience = 64000 WHERE monster_id = 2456 AND grade = 3;
UPDATE monster_grades SET experience = 66000 WHERE monster_id = 2456 AND grade = 4;
UPDATE monster_grades SET experience = 68000 WHERE monster_id = 2456 AND grade = 5;
-- Dragybuss le Sucré : Dragoss Doré (886)
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2457 AND grade = 1;
UPDATE monster_grades SET experience = 22000 WHERE monster_id = 2457 AND grade = 2;
UPDATE monster_grades SET experience = 24000 WHERE monster_id = 2457 AND grade = 3;
UPDATE monster_grades SET experience = 26000 WHERE monster_id = 2457 AND grade = 4;
UPDATE monster_grades SET experience = 28000 WHERE monster_id = 2457 AND grade = 5;
-- Draquetteur le Voleur : Dragoss de Saphir Eveillé (905)
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2458 AND grade = 1;
UPDATE monster_grades SET experience = 62000 WHERE monster_id = 2458 AND grade = 2;
UPDATE monster_grades SET experience = 64000 WHERE monster_id = 2458 AND grade = 3;
UPDATE monster_grades SET experience = 66000 WHERE monster_id = 2458 AND grade = 4;
UPDATE monster_grades SET experience = 68000 WHERE monster_id = 2458 AND grade = 5;
-- Dragioli le Succulent : Dragoss Doré (886)
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2459 AND grade = 1;
UPDATE monster_grades SET experience = 22000 WHERE monster_id = 2459 AND grade = 2;
UPDATE monster_grades SET experience = 24000 WHERE monster_id = 2459 AND grade = 3;
UPDATE monster_grades SET experience = 26000 WHERE monster_id = 2459 AND grade = 4;
UPDATE monster_grades SET experience = 28000 WHERE monster_id = 2459 AND grade = 5;
-- Drageaufol la Joyeuse : Dragoss de Saphir Eveillé (905)
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2460 AND grade = 1;
UPDATE monster_grades SET experience = 62000 WHERE monster_id = 2460 AND grade = 2;
UPDATE monster_grades SET experience = 64000 WHERE monster_id = 2460 AND grade = 3;
UPDATE monster_grades SET experience = 66000 WHERE monster_id = 2460 AND grade = 4;
UPDATE monster_grades SET experience = 68000 WHERE monster_id = 2460 AND grade = 5;
-- Dragonienne l'Econome : Dragueuse (855)
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2461 AND grade = 1;
UPDATE monster_grades SET experience = 36000 WHERE monster_id = 2461 AND grade = 2;
UPDATE monster_grades SET experience = 38000 WHERE monster_id = 2461 AND grade = 3;
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2461 AND grade = 4;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2461 AND grade = 5;
-- Drakolage le Tentateur : Drakoalak (763)
UPDATE monster_grades SET experience = 80000 WHERE monster_id = 2462 AND grade = 1;
UPDATE monster_grades SET experience = 86000 WHERE monster_id = 2462 AND grade = 2;
UPDATE monster_grades SET experience = 92000 WHERE monster_id = 2462 AND grade = 3;
UPDATE monster_grades SET experience = 98000 WHERE monster_id = 2462 AND grade = 4;
UPDATE monster_grades SET experience = 104000 WHERE monster_id = 2462 AND grade = 5;
-- Dragdikal le Décisif : Dragoeuf Guerrier (853)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2464 AND grade = 1;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2464 AND grade = 2;
UPDATE monster_grades SET experience = 44000 WHERE monster_id = 2464 AND grade = 3;
UPDATE monster_grades SET experience = 46000 WHERE monster_id = 2464 AND grade = 4;
UPDATE monster_grades SET experience = 48000 WHERE monster_id = 2464 AND grade = 5;
-- Dragnoute l'Irascible : Dragodinde Rousse Sauvage (200)
UPDATE monster_grades SET experience = 5800 WHERE monster_id = 2465 AND grade = 1;
UPDATE monster_grades SET experience = 6050 WHERE monster_id = 2465 AND grade = 2;
UPDATE monster_grades SET experience = 6300 WHERE monster_id = 2465 AND grade = 3;
UPDATE monster_grades SET experience = 6550 WHERE monster_id = 2465 AND grade = 4;
UPDATE monster_grades SET experience = 6800 WHERE monster_id = 2465 AND grade = 5;
-- Fanlabiz le Véloce : Fantôme Apero (932)
UPDATE monster_grades SET experience = 21998 WHERE monster_id = 2466 AND grade = 1;
UPDATE monster_grades SET experience = 23000 WHERE monster_id = 2466 AND grade = 2;
UPDATE monster_grades SET experience = 24002 WHERE monster_id = 2466 AND grade = 3;
UPDATE monster_grades SET experience = 25004 WHERE monster_id = 2466 AND grade = 4;
UPDATE monster_grades SET experience = 26006 WHERE monster_id = 2466 AND grade = 5;
-- Fandanleuil le Précis : Fantôme Ardent (378)
UPDATE monster_grades SET experience = 23780 WHERE monster_id = 2467 AND grade = 1;
UPDATE monster_grades SET experience = 25960 WHERE monster_id = 2467 AND grade = 2;
UPDATE monster_grades SET experience = 28140 WHERE monster_id = 2467 AND grade = 3;
UPDATE monster_grades SET experience = 30320 WHERE monster_id = 2467 AND grade = 4;
UPDATE monster_grades SET experience = 32500 WHERE monster_id = 2467 AND grade = 5;
-- Fantrask le Rêveur : Fantôme Brave (379)
UPDATE monster_grades SET experience = 23780 WHERE monster_id = 2468 AND grade = 1;
UPDATE monster_grades SET experience = 25136 WHERE monster_id = 2468 AND grade = 2;
UPDATE monster_grades SET experience = 26492 WHERE monster_id = 2468 AND grade = 3;
UPDATE monster_grades SET experience = 27848 WHERE monster_id = 2468 AND grade = 4;
UPDATE monster_grades SET experience = 29204 WHERE monster_id = 2468 AND grade = 5;
-- Fanstatik l'Etonnant : Fantôme Pandikaze (583)
UPDATE monster_grades SET experience = 84000 WHERE monster_id = 2469 AND grade = 1;
UPDATE monster_grades SET experience = 88500 WHERE monster_id = 2469 AND grade = 2;
UPDATE monster_grades SET experience = 93000 WHERE monster_id = 2469 AND grade = 3;
UPDATE monster_grades SET experience = 97500 WHERE monster_id = 2469 AND grade = 4;
UPDATE monster_grades SET experience = 102000 WHERE monster_id = 2469 AND grade = 5;
-- Fansiss la Brêle : Fantôme Pandore (597)
UPDATE monster_grades SET experience = 1000000 WHERE monster_id = 2470 AND grade = 1;
UPDATE monster_grades SET experience = 1080000 WHERE monster_id = 2470 AND grade = 2;
UPDATE monster_grades SET experience = 1160000 WHERE monster_id = 2470 AND grade = 3;
UPDATE monster_grades SET experience = 1240000 WHERE monster_id = 2470 AND grade = 4;
UPDATE monster_grades SET experience = 1320000 WHERE monster_id = 2470 AND grade = 5;
-- Fandouich l'Hautain : Fantôme Pandule (589)
UPDATE monster_grades SET experience = 211000 WHERE monster_id = 2471 AND grade = 1;
UPDATE monster_grades SET experience = 260000 WHERE monster_id = 2471 AND grade = 2;
UPDATE monster_grades SET experience = 309000 WHERE monster_id = 2471 AND grade = 3;
UPDATE monster_grades SET experience = 358000 WHERE monster_id = 2471 AND grade = 4;
UPDATE monster_grades SET experience = 407000 WHERE monster_id = 2471 AND grade = 5;
-- Fanlmyl l'Acuité : Fantôme Tanuki Chan (598)
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2472 AND grade = 1;
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2472 AND grade = 2;
UPDATE monster_grades SET experience = 8000 WHERE monster_id = 2472 AND grade = 3;
UPDATE monster_grades SET experience = 9000 WHERE monster_id = 2472 AND grade = 4;
UPDATE monster_grades SET experience = 10000 WHERE monster_id = 2472 AND grade = 5;
-- Fanhnatur le Simple : Fantôme Tanuki Chan (598)
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2473 AND grade = 1;
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2473 AND grade = 2;
UPDATE monster_grades SET experience = 8000 WHERE monster_id = 2473 AND grade = 3;
UPDATE monster_grades SET experience = 9000 WHERE monster_id = 2473 AND grade = 4;
UPDATE monster_grades SET experience = 10000 WHERE monster_id = 2473 AND grade = 5;
-- Fanfancisco le Cosmopolite : Fantôme Tanuki Chan (598)
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2474 AND grade = 1;
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2474 AND grade = 2;
UPDATE monster_grades SET experience = 8000 WHERE monster_id = 2474 AND grade = 3;
UPDATE monster_grades SET experience = 9000 WHERE monster_id = 2474 AND grade = 4;
UPDATE monster_grades SET experience = 10000 WHERE monster_id = 2474 AND grade = 5;
-- Fanjo le Pilote : Fantôme Tanuki Chan (598)
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2475 AND grade = 1;
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2475 AND grade = 2;
UPDATE monster_grades SET experience = 8000 WHERE monster_id = 2475 AND grade = 3;
UPDATE monster_grades SET experience = 9000 WHERE monster_id = 2475 AND grade = 4;
UPDATE monster_grades SET experience = 10000 WHERE monster_id = 2475 AND grade = 5;
-- Fanjipann le Sucré : Fantôme Tanuki Chan (598)
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2476 AND grade = 1;
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2476 AND grade = 2;
UPDATE monster_grades SET experience = 8000 WHERE monster_id = 2476 AND grade = 3;
UPDATE monster_grades SET experience = 9000 WHERE monster_id = 2476 AND grade = 4;
UPDATE monster_grades SET experience = 10000 WHERE monster_id = 2476 AND grade = 5;
-- Fanburn le Viril : Fantôme Tanukouï San (588)
UPDATE monster_grades SET experience = 1000000 WHERE monster_id = 2477 AND grade = 1;
UPDATE monster_grades SET experience = 1080000 WHERE monster_id = 2477 AND grade = 2;
UPDATE monster_grades SET experience = 1160000 WHERE monster_id = 2477 AND grade = 3;
UPDATE monster_grades SET experience = 1240000 WHERE monster_id = 2477 AND grade = 4;
UPDATE monster_grades SET experience = 1320000 WHERE monster_id = 2477 AND grade = 5;
-- Fossamoel le Juteux : Fossoyeur Koalak (761)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2482 AND grade = 1;
UPDATE monster_grades SET experience = 46000 WHERE monster_id = 2482 AND grade = 2;
UPDATE monster_grades SET experience = 52000 WHERE monster_id = 2482 AND grade = 3;
UPDATE monster_grades SET experience = 58000 WHERE monster_id = 2482 AND grade = 4;
UPDATE monster_grades SET experience = 64000 WHERE monster_id = 2482 AND grade = 5;
-- Fantassein le Soldat : Fantôme Yokai Firefoux (587)
UPDATE monster_grades SET experience = 200000 WHERE monster_id = 2483 AND grade = 1;
UPDATE monster_grades SET experience = 220000 WHERE monster_id = 2483 AND grade = 2;
UPDATE monster_grades SET experience = 240000 WHERE monster_id = 2483 AND grade = 3;
UPDATE monster_grades SET experience = 260000 WHERE monster_id = 2483 AND grade = 4;
UPDATE monster_grades SET experience = 280000 WHERE monster_id = 2483 AND grade = 5;
-- Fourapin le Chaud : Fourbasse (217)
UPDATE monster_grades SET experience = 5600 WHERE monster_id = 2484 AND grade = 1;
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2484 AND grade = 2;
UPDATE monster_grades SET experience = 6400 WHERE monster_id = 2484 AND grade = 3;
UPDATE monster_grades SET experience = 6800 WHERE monster_id = 2484 AND grade = 4;
UPDATE monster_grades SET experience = 7200 WHERE monster_id = 2484 AND grade = 5;
-- Garsim le Mort : Gargrouille (498)
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2486 AND grade = 1;
UPDATE monster_grades SET experience = 7000 WHERE monster_id = 2486 AND grade = 2;
UPDATE monster_grades SET experience = 8000 WHERE monster_id = 2486 AND grade = 3;
UPDATE monster_grades SET experience = 9000 WHERE monster_id = 2486 AND grade = 4;
UPDATE monster_grades SET experience = 10000 WHERE monster_id = 2486 AND grade = 5;
-- Gelanal le Huileux : Gelée Bleue (55)
UPDATE monster_grades SET experience = 400 WHERE monster_id = 2487 AND grade = 1;
UPDATE monster_grades SET experience = 600 WHERE monster_id = 2487 AND grade = 2;
UPDATE monster_grades SET experience = 800 WHERE monster_id = 2487 AND grade = 3;
UPDATE monster_grades SET experience = 1000 WHERE monster_id = 2487 AND grade = 4;
UPDATE monster_grades SET experience = 1200 WHERE monster_id = 2487 AND grade = 5;
-- Ginsenk le Stimulant : Gink (387)
UPDATE monster_grades SET experience = 12600 WHERE monster_id = 2493 AND grade = 1;
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2493 AND grade = 2;
UPDATE monster_grades SET experience = 15400 WHERE monster_id = 2493 AND grade = 3;
UPDATE monster_grades SET experience = 16800 WHERE monster_id = 2493 AND grade = 4;
UPDATE monster_grades SET experience = 18200 WHERE monster_id = 2493 AND grade = 5;
-- Gobstiniais le Têtu : Gobelin (178)
UPDATE monster_grades SET experience = 1900 WHERE monster_id = 2494 AND grade = 1;
UPDATE monster_grades SET experience = 2210 WHERE monster_id = 2494 AND grade = 2;
UPDATE monster_grades SET experience = 2520 WHERE monster_id = 2494 AND grade = 3;
UPDATE monster_grades SET experience = 2830 WHERE monster_id = 2494 AND grade = 4;
UPDATE monster_grades SET experience = 3140 WHERE monster_id = 2494 AND grade = 5;
-- Gloubibou le Gars : Gloutovore (216)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2495 AND grade = 1;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2495 AND grade = 2;
UPDATE monster_grades SET experience = 44000 WHERE monster_id = 2495 AND grade = 3;
UPDATE monster_grades SET experience = 46000 WHERE monster_id = 2495 AND grade = 4;
UPDATE monster_grades SET experience = 48000 WHERE monster_id = 2495 AND grade = 5;
-- Guerrite le Veilleur : Guerrier Koalak (749)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2497 AND grade = 1;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2497 AND grade = 2;
UPDATE monster_grades SET experience = 44000 WHERE monster_id = 2497 AND grade = 3;
UPDATE monster_grades SET experience = 46000 WHERE monster_id = 2497 AND grade = 4;
UPDATE monster_grades SET experience = 48000 WHERE monster_id = 2497 AND grade = 5;
-- Grandilok le Clameur : Grand Pa Wabbit (99)
UPDATE monster_grades SET experience = 8200 WHERE monster_id = 2498 AND grade = 1;
UPDATE monster_grades SET experience = 8640 WHERE monster_id = 2498 AND grade = 2;
UPDATE monster_grades SET experience = 9900 WHERE monster_id = 2498 AND grade = 3;
UPDATE monster_grades SET experience = 11160 WHERE monster_id = 2498 AND grade = 4;
UPDATE monster_grades SET experience = 12420 WHERE monster_id = 2498 AND grade = 5;
-- Kannibal le Lecteur : Kanniboul Archer (211)
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2502 AND grade = 1;
UPDATE monster_grades SET experience = 16500 WHERE monster_id = 2502 AND grade = 2;
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2502 AND grade = 3;
UPDATE monster_grades SET experience = 19500 WHERE monster_id = 2502 AND grade = 4;
UPDATE monster_grades SET experience = 21000 WHERE monster_id = 2502 AND grade = 5;
-- Kanasukr le Mielleux : Kanigrou (287)
UPDATE monster_grades SET experience = 32000 WHERE monster_id = 2503 AND grade = 1;
UPDATE monster_grades SET experience = 35000 WHERE monster_id = 2503 AND grade = 2;
UPDATE monster_grades SET experience = 38000 WHERE monster_id = 2503 AND grade = 3;
UPDATE monster_grades SET experience = 41000 WHERE monster_id = 2503 AND grade = 4;
UPDATE monster_grades SET experience = 44000 WHERE monster_id = 2503 AND grade = 5;
-- Kannémik le Maigre : Kanniboul Sarbak (214)
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2505 AND grade = 1;
UPDATE monster_grades SET experience = 16500 WHERE monster_id = 2505 AND grade = 2;
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2505 AND grade = 3;
UPDATE monster_grades SET experience = 19500 WHERE monster_id = 2505 AND grade = 4;
UPDATE monster_grades SET experience = 21000 WHERE monster_id = 2505 AND grade = 5;
-- Kannisterik le Forcené : Kanniboul Thierry (212)
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2506 AND grade = 1;
UPDATE monster_grades SET experience = 16500 WHERE monster_id = 2506 AND grade = 2;
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2506 AND grade = 3;
UPDATE monster_grades SET experience = 19500 WHERE monster_id = 2506 AND grade = 4;
UPDATE monster_grades SET experience = 21000 WHERE monster_id = 2506 AND grade = 5;
-- Kapota la Fraise : Kanniboul Jav (213)
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2507 AND grade = 1;
UPDATE monster_grades SET experience = 16500 WHERE monster_id = 2507 AND grade = 2;
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2507 AND grade = 3;
UPDATE monster_grades SET experience = 19500 WHERE monster_id = 2507 AND grade = 4;
UPDATE monster_grades SET experience = 21000 WHERE monster_id = 2507 AND grade = 5;
-- Kiroyal le Sirupeux : Kirevam (388)
UPDATE monster_grades SET experience = 12600 WHERE monster_id = 2508 AND grade = 1;
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2508 AND grade = 2;
UPDATE monster_grades SET experience = 15400 WHERE monster_id = 2508 AND grade = 3;
UPDATE monster_grades SET experience = 16800 WHERE monster_id = 2508 AND grade = 4;
UPDATE monster_grades SET experience = 18200 WHERE monster_id = 2508 AND grade = 5;
-- Koaskette la Chapelière : Koalak Reinette (754)
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2509 AND grade = 1;
UPDATE monster_grades SET experience = 36000 WHERE monster_id = 2509 AND grade = 2;
UPDATE monster_grades SET experience = 38000 WHERE monster_id = 2509 AND grade = 3;
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2509 AND grade = 4;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2509 AND grade = 5;
-- Kitsoudbra le Malodorant : Kitsou Nae (531)
UPDATE monster_grades SET experience = 15960 WHERE monster_id = 2510 AND grade = 1;
UPDATE monster_grades SET experience = 17620 WHERE monster_id = 2510 AND grade = 2;
UPDATE monster_grades SET experience = 19280 WHERE monster_id = 2510 AND grade = 3;
UPDATE monster_grades SET experience = 20940 WHERE monster_id = 2510 AND grade = 4;
UPDATE monster_grades SET experience = 22600 WHERE monster_id = 2510 AND grade = 5;
-- Kitsoupopulère le Généreux : Kitsou Nere (530)
UPDATE monster_grades SET experience = 33600 WHERE monster_id = 2511 AND grade = 1;
UPDATE monster_grades SET experience = 35800 WHERE monster_id = 2511 AND grade = 2;
UPDATE monster_grades SET experience = 38000 WHERE monster_id = 2511 AND grade = 3;
UPDATE monster_grades SET experience = 40200 WHERE monster_id = 2511 AND grade = 4;
UPDATE monster_grades SET experience = 42400 WHERE monster_id = 2511 AND grade = 5;
-- Kitsoufre l'Explosif : Kitsou Nufeu (532)
UPDATE monster_grades SET experience = 59200 WHERE monster_id = 2512 AND grade = 1;
UPDATE monster_grades SET experience = 62400 WHERE monster_id = 2512 AND grade = 2;
UPDATE monster_grades SET experience = 65600 WHERE monster_id = 2512 AND grade = 3;
UPDATE monster_grades SET experience = 68800 WHERE monster_id = 2512 AND grade = 4;
UPDATE monster_grades SET experience = 72000 WHERE monster_id = 2512 AND grade = 5;
-- Koamaembair le Coulant : Koalak Reinette (754)
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2513 AND grade = 1;
UPDATE monster_grades SET experience = 36000 WHERE monster_id = 2513 AND grade = 2;
UPDATE monster_grades SET experience = 38000 WHERE monster_id = 2513 AND grade = 3;
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2513 AND grade = 4;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2513 AND grade = 5;
-- Koalaboi le Calorifère : Koalak Farouche (756)
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2514 AND grade = 1;
UPDATE monster_grades SET experience = 62000 WHERE monster_id = 2514 AND grade = 2;
UPDATE monster_grades SET experience = 64000 WHERE monster_id = 2514 AND grade = 3;
UPDATE monster_grades SET experience = 66000 WHERE monster_id = 2514 AND grade = 4;
UPDATE monster_grades SET experience = 68000 WHERE monster_id = 2514 AND grade = 5;
-- Koasossyal le Psychopathe : Koalak Forestier (785)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2515 AND grade = 1;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2515 AND grade = 2;
UPDATE monster_grades SET experience = 44000 WHERE monster_id = 2515 AND grade = 3;
UPDATE monster_grades SET experience = 46000 WHERE monster_id = 2515 AND grade = 4;
UPDATE monster_grades SET experience = 48000 WHERE monster_id = 2515 AND grade = 5;
-- Koakofrui le Confit : Koalak Reinette (754)
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2516 AND grade = 1;
UPDATE monster_grades SET experience = 36000 WHERE monster_id = 2516 AND grade = 2;
UPDATE monster_grades SET experience = 38000 WHERE monster_id = 2516 AND grade = 3;
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2516 AND grade = 4;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2516 AND grade = 5;
-- Koalastrof la Naturelle : Koalak Immature (748)
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2517 AND grade = 1;
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2517 AND grade = 2;
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2517 AND grade = 3;
UPDATE monster_grades SET experience = 17000 WHERE monster_id = 2517 AND grade = 4;
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2517 AND grade = 5;
-- Koarmit la Batracienne : Koalak Reinette (754)
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2518 AND grade = 1;
UPDATE monster_grades SET experience = 36000 WHERE monster_id = 2518 AND grade = 2;
UPDATE monster_grades SET experience = 38000 WHERE monster_id = 2518 AND grade = 3;
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2518 AND grade = 4;
UPDATE monster_grades SET experience = 42000 WHERE monster_id = 2518 AND grade = 5;
-- Koalvissie le Chauve : Koalak Sanguin (744)
UPDATE monster_grades SET experience = 50000 WHERE monster_id = 2519 AND grade = 1;
UPDATE monster_grades SET experience = 54000 WHERE monster_id = 2519 AND grade = 2;
UPDATE monster_grades SET experience = 58000 WHERE monster_id = 2519 AND grade = 3;
UPDATE monster_grades SET experience = 62000 WHERE monster_id = 2519 AND grade = 4;
UPDATE monster_grades SET experience = 66000 WHERE monster_id = 2519 AND grade = 5;
-- Kolforthe l'Indécollable : Kolérat (300)
UPDATE monster_grades SET experience = 1000 WHERE monster_id = 2520 AND grade = 1;
UPDATE monster_grades SET experience = 1400 WHERE monster_id = 2520 AND grade = 2;
UPDATE monster_grades SET experience = 1800 WHERE monster_id = 2520 AND grade = 3;
UPDATE monster_grades SET experience = 2200 WHERE monster_id = 2520 AND grade = 4;
UPDATE monster_grades SET experience = 2600 WHERE monster_id = 2520 AND grade = 5;
-- Krapahut le Randonneur : Kraméléhon (836)
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2521 AND grade = 1;
UPDATE monster_grades SET experience = 9800 WHERE monster_id = 2521 AND grade = 2;
UPDATE monster_grades SET experience = 10000 WHERE monster_id = 2521 AND grade = 3;
UPDATE monster_grades SET experience = 10200 WHERE monster_id = 2521 AND grade = 4;
UPDATE monster_grades SET experience = 10400 WHERE monster_id = 2521 AND grade = 5;
-- Kwoanneur le Frimeur : Kwoan (154)
UPDATE monster_grades SET experience = 1044 WHERE monster_id = 2522 AND grade = 1;
UPDATE monster_grades SET experience = 1222 WHERE monster_id = 2522 AND grade = 2;
UPDATE monster_grades SET experience = 1460 WHERE monster_id = 2522 AND grade = 3;
UPDATE monster_grades SET experience = 1698 WHERE monster_id = 2522 AND grade = 4;
UPDATE monster_grades SET experience = 3162 WHERE monster_id = 2522 AND grade = 5;
-- Ouassébo l'Esthète : Le Ouassingue (496)
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2524 AND grade = 1;
UPDATE monster_grades SET experience = 16400 WHERE monster_id = 2524 AND grade = 2;
UPDATE monster_grades SET experience = 17800 WHERE monster_id = 2524 AND grade = 3;
UPDATE monster_grades SET experience = 19200 WHERE monster_id = 2524 AND grade = 4;
UPDATE monster_grades SET experience = 20600 WHERE monster_id = 2524 AND grade = 5;
-- Let le Rond : Let Emoliug (389)
UPDATE monster_grades SET experience = 12600 WHERE monster_id = 2525 AND grade = 1;
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2525 AND grade = 2;
UPDATE monster_grades SET experience = 15400 WHERE monster_id = 2525 AND grade = 3;
UPDATE monster_grades SET experience = 16800 WHERE monster_id = 2525 AND grade = 4;
UPDATE monster_grades SET experience = 18200 WHERE monster_id = 2525 AND grade = 5;
-- Mahoku le Botté : Maho Firefoux (529)
UPDATE monster_grades SET experience = 80000 WHERE monster_id = 2526 AND grade = 1;
UPDATE monster_grades SET experience = 80000 WHERE monster_id = 2526 AND grade = 2;
UPDATE monster_grades SET experience = 80000 WHERE monster_id = 2526 AND grade = 3;
UPDATE monster_grades SET experience = 80000 WHERE monster_id = 2526 AND grade = 4;
UPDATE monster_grades SET experience = 80000 WHERE monster_id = 2526 AND grade = 5;
-- Léopolnor le Barde : Léopardo (535)
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2527 AND grade = 1;
UPDATE monster_grades SET experience = 21000 WHERE monster_id = 2527 AND grade = 2;
UPDATE monster_grades SET experience = 22000 WHERE monster_id = 2527 AND grade = 3;
UPDATE monster_grades SET experience = 23000 WHERE monster_id = 2527 AND grade = 4;
UPDATE monster_grades SET experience = 24000 WHERE monster_id = 2527 AND grade = 5;
-- Mamakomou l'Âge : Mama Koalak (755)
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2528 AND grade = 1;
UPDATE monster_grades SET experience = 64000 WHERE monster_id = 2528 AND grade = 2;
UPDATE monster_grades SET experience = 68000 WHERE monster_id = 2528 AND grade = 3;
UPDATE monster_grades SET experience = 72000 WHERE monster_id = 2528 AND grade = 4;
UPDATE monster_grades SET experience = 76000 WHERE monster_id = 2528 AND grade = 5;
-- Mandalo l'Aqueuse : Mandrine (835)
UPDATE monster_grades SET experience = 5600 WHERE monster_id = 2529 AND grade = 1;
UPDATE monster_grades SET experience = 5800 WHERE monster_id = 2529 AND grade = 2;
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2529 AND grade = 3;
UPDATE monster_grades SET experience = 6200 WHERE monster_id = 2529 AND grade = 4;
UPDATE monster_grades SET experience = 6400 WHERE monster_id = 2529 AND grade = 5;
-- Maître Koantik le Théoricien : Maître Koalak (758)
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2531 AND grade = 1;
UPDATE monster_grades SET experience = 66000 WHERE monster_id = 2531 AND grade = 2;
UPDATE monster_grades SET experience = 72000 WHERE monster_id = 2531 AND grade = 3;
UPDATE monster_grades SET experience = 78000 WHERE monster_id = 2531 AND grade = 4;
UPDATE monster_grades SET experience = 84000 WHERE monster_id = 2531 AND grade = 5;
-- Maître Amboat le Moqueur : Maître Vampire (124)
UPDATE monster_grades SET experience = 5294 WHERE monster_id = 2532 AND grade = 1;
UPDATE monster_grades SET experience = 5902 WHERE monster_id = 2532 AND grade = 2;
UPDATE monster_grades SET experience = 6550 WHERE monster_id = 2532 AND grade = 3;
UPDATE monster_grades SET experience = 7172 WHERE monster_id = 2532 AND grade = 4;
UPDATE monster_grades SET experience = 8112 WHERE monster_id = 2532 AND grade = 5;
-- Minoskour le Sauveur : Minoskito (834)
UPDATE monster_grades SET experience = 6000 WHERE monster_id = 2533 AND grade = 1;
UPDATE monster_grades SET experience = 6200 WHERE monster_id = 2533 AND grade = 2;
UPDATE monster_grades SET experience = 6400 WHERE monster_id = 2533 AND grade = 3;
UPDATE monster_grades SET experience = 6600 WHERE monster_id = 2533 AND grade = 4;
UPDATE monster_grades SET experience = 6800 WHERE monster_id = 2533 AND grade = 5;
-- Momikonos la Bandelette : Momie Koalak (760)
UPDATE monster_grades SET experience = 52000 WHERE monster_id = 2534 AND grade = 1;
UPDATE monster_grades SET experience = 54000 WHERE monster_id = 2534 AND grade = 2;
UPDATE monster_grades SET experience = 56000 WHERE monster_id = 2534 AND grade = 3;
UPDATE monster_grades SET experience = 58000 WHERE monster_id = 2534 AND grade = 4;
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2534 AND grade = 5;
-- Nakuneuye le Borgne : Nakunbra (229)
UPDATE monster_grades SET experience = 20050 WHERE monster_id = 2538 AND grade = 1;
UPDATE monster_grades SET experience = 23968 WHERE monster_id = 2538 AND grade = 2;
UPDATE monster_grades SET experience = 27886 WHERE monster_id = 2538 AND grade = 3;
UPDATE monster_grades SET experience = 31804 WHERE monster_id = 2538 AND grade = 4;
UPDATE monster_grades SET experience = 35722 WHERE monster_id = 2538 AND grade = 5;
-- Nelvin le Boulet : Nebgib (390)
UPDATE monster_grades SET experience = 12600 WHERE monster_id = 2539 AND grade = 1;
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2539 AND grade = 2;
UPDATE monster_grades SET experience = 15400 WHERE monster_id = 2539 AND grade = 3;
UPDATE monster_grades SET experience = 16800 WHERE monster_id = 2539 AND grade = 4;
UPDATE monster_grades SET experience = 18200 WHERE monster_id = 2539 AND grade = 5;
-- Nipulnislip l'Exhibitionniste : Nipul (391)
UPDATE monster_grades SET experience = 12600 WHERE monster_id = 2540 AND grade = 1;
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2540 AND grade = 2;
UPDATE monster_grades SET experience = 15400 WHERE monster_id = 2540 AND grade = 3;
UPDATE monster_grades SET experience = 16800 WHERE monster_id = 2540 AND grade = 4;
UPDATE monster_grades SET experience = 18200 WHERE monster_id = 2540 AND grade = 5;
-- NodKoku le Trahi : NodKoko (218)
UPDATE monster_grades SET experience = 2000 WHERE monster_id = 2541 AND grade = 1;
UPDATE monster_grades SET experience = 2200 WHERE monster_id = 2541 AND grade = 2;
UPDATE monster_grades SET experience = 2400 WHERE monster_id = 2541 AND grade = 3;
UPDATE monster_grades SET experience = 2600 WHERE monster_id = 2541 AND grade = 4;
UPDATE monster_grades SET experience = 2800 WHERE monster_id = 2541 AND grade = 5;
-- Neufedur le Flottant : Noeul (150)
UPDATE monster_grades SET experience = 4400 WHERE monster_id = 2542 AND grade = 1;
UPDATE monster_grades SET experience = 4600 WHERE monster_id = 2542 AND grade = 2;
UPDATE monster_grades SET experience = 4800 WHERE monster_id = 2542 AND grade = 3;
UPDATE monster_grades SET experience = 5000 WHERE monster_id = 2542 AND grade = 4;
UPDATE monster_grades SET experience = 5200 WHERE monster_id = 2542 AND grade = 5;
-- Onihylis le Destructeur : Oni (249)
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2543 AND grade = 1;
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2543 AND grade = 2;
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2543 AND grade = 3;
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2543 AND grade = 4;
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2543 AND grade = 5;
-- Abrakine le Sombre : Abrakleur Sombre (1077)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2544 AND grade = 1;
UPDATE monster_grades SET experience = 50000 WHERE monster_id = 2544 AND grade = 2;
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2544 AND grade = 3;
UPDATE monster_grades SET experience = 70000 WHERE monster_id = 2544 AND grade = 4;
UPDATE monster_grades SET experience = 80000 WHERE monster_id = 2544 AND grade = 5;
-- Barebourd le Comte : Barbroussa (1049)
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2545 AND grade = 1;
UPDATE monster_grades SET experience = 25000 WHERE monster_id = 2545 AND grade = 2;
UPDATE monster_grades SET experience = 30000 WHERE monster_id = 2545 AND grade = 3;
UPDATE monster_grades SET experience = 35000 WHERE monster_id = 2545 AND grade = 4;
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2545 AND grade = 5;
-- Bitoven le Musicien : Bitouf Sombre (1041)
UPDATE monster_grades SET experience = 32000 WHERE monster_id = 2546 AND grade = 1;
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2546 AND grade = 2;
UPDATE monster_grades SET experience = 48000 WHERE monster_id = 2546 AND grade = 3;
UPDATE monster_grades SET experience = 56000 WHERE monster_id = 2546 AND grade = 4;
UPDATE monster_grades SET experience = 64000 WHERE monster_id = 2546 AND grade = 5;
-- Toufou le Benêt : Bitouf des Plaines (1019)
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2547 AND grade = 1;
UPDATE monster_grades SET experience = 27000 WHERE monster_id = 2547 AND grade = 2;
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2547 AND grade = 3;
UPDATE monster_grades SET experience = 41000 WHERE monster_id = 2547 AND grade = 4;
UPDATE monster_grades SET experience = 48000 WHERE monster_id = 2547 AND grade = 5;
-- Bambouské le Camouflé : Bambouto (524)
UPDATE monster_grades SET experience = 3820 WHERE monster_id = 2548 AND grade = 1;
UPDATE monster_grades SET experience = 4190 WHERE monster_id = 2548 AND grade = 2;
UPDATE monster_grades SET experience = 4560 WHERE monster_id = 2548 AND grade = 3;
UPDATE monster_grades SET experience = 4930 WHERE monster_id = 2548 AND grade = 4;
UPDATE monster_grades SET experience = 5300 WHERE monster_id = 2548 AND grade = 5;
-- Boostif l'Affamé : Boo (112)
UPDATE monster_grades SET experience = 3600 WHERE monster_id = 2549 AND grade = 1;
UPDATE monster_grades SET experience = 3800 WHERE monster_id = 2549 AND grade = 2;
UPDATE monster_grades SET experience = 4000 WHERE monster_id = 2549 AND grade = 3;
UPDATE monster_grades SET experience = 4200 WHERE monster_id = 2549 AND grade = 4;
UPDATE monster_grades SET experience = 4400 WHERE monster_id = 2549 AND grade = 5;
-- Brouste l'Humiliant : Brouture (1073)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2550 AND grade = 1;
UPDATE monster_grades SET experience = 44000 WHERE monster_id = 2550 AND grade = 2;
UPDATE monster_grades SET experience = 48000 WHERE monster_id = 2550 AND grade = 3;
UPDATE monster_grades SET experience = 52000 WHERE monster_id = 2550 AND grade = 4;
UPDATE monster_grades SET experience = 56000 WHERE monster_id = 2550 AND grade = 5;
-- Champolyon le Polyglotte : Champ à Gnons (1158)
UPDATE monster_grades SET experience = 120000 WHERE monster_id = 2551 AND grade = 1;
UPDATE monster_grades SET experience = 140000 WHERE monster_id = 2551 AND grade = 2;
UPDATE monster_grades SET experience = 160000 WHERE monster_id = 2551 AND grade = 3;
UPDATE monster_grades SET experience = 180000 WHERE monster_id = 2551 AND grade = 4;
UPDATE monster_grades SET experience = 200000 WHERE monster_id = 2551 AND grade = 5;
-- Chamoute le Duveteux : Champodonte (1155)
UPDATE monster_grades SET experience = 98000 WHERE monster_id = 2552 AND grade = 1;
UPDATE monster_grades SET experience = 119000 WHERE monster_id = 2552 AND grade = 2;
UPDATE monster_grades SET experience = 140000 WHERE monster_id = 2552 AND grade = 3;
UPDATE monster_grades SET experience = 161000 WHERE monster_id = 2552 AND grade = 4;
UPDATE monster_grades SET experience = 182000 WHERE monster_id = 2552 AND grade = 5;
-- Chamilero le Malchanceux : Champaknyde (1154)
UPDATE monster_grades SET experience = 70000 WHERE monster_id = 2553 AND grade = 1;
UPDATE monster_grades SET experience = 90000 WHERE monster_id = 2553 AND grade = 2;
UPDATE monster_grades SET experience = 110000 WHERE monster_id = 2553 AND grade = 3;
UPDATE monster_grades SET experience = 130000 WHERE monster_id = 2553 AND grade = 4;
UPDATE monster_grades SET experience = 150000 WHERE monster_id = 2553 AND grade = 5;
-- Chiendanlémin l'Illusionniste : Chiendent (1076)
UPDATE monster_grades SET experience = 22000 WHERE monster_id = 2554 AND grade = 1;
UPDATE monster_grades SET experience = 25000 WHERE monster_id = 2554 AND grade = 2;
UPDATE monster_grades SET experience = 28000 WHERE monster_id = 2554 AND grade = 3;
UPDATE monster_grades SET experience = 31000 WHERE monster_id = 2554 AND grade = 4;
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2554 AND grade = 5;
-- Corboyard l'Enigmatique : Corailleur (1022)
UPDATE monster_grades SET experience = 19000 WHERE monster_id = 2555 AND grade = 1;
UPDATE monster_grades SET experience = 21000 WHERE monster_id = 2555 AND grade = 2;
UPDATE monster_grades SET experience = 23000 WHERE monster_id = 2555 AND grade = 3;
UPDATE monster_grades SET experience = 25000 WHERE monster_id = 2555 AND grade = 4;
UPDATE monster_grades SET experience = 27000 WHERE monster_id = 2555 AND grade = 5;
-- Craquetou le Fissuré : Craqueboule Poli (1026)
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2556 AND grade = 1;
UPDATE monster_grades SET experience = 15600 WHERE monster_id = 2556 AND grade = 2;
UPDATE monster_grades SET experience = 17200 WHERE monster_id = 2556 AND grade = 3;
UPDATE monster_grades SET experience = 18800 WHERE monster_id = 2556 AND grade = 4;
UPDATE monster_grades SET experience = 20400 WHERE monster_id = 2556 AND grade = 5;
-- Crustterus l'Organique : Crustorail Kouraçao (1060)
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2557 AND grade = 1;
UPDATE monster_grades SET experience = 11600 WHERE monster_id = 2557 AND grade = 2;
UPDATE monster_grades SET experience = 13600 WHERE monster_id = 2557 AND grade = 3;
UPDATE monster_grades SET experience = 15600 WHERE monster_id = 2557 AND grade = 4;
UPDATE monster_grades SET experience = 17600 WHERE monster_id = 2557 AND grade = 5;
-- Crustensyl le Pragmatique : Crustorail Malibout (1061)
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2558 AND grade = 1;
UPDATE monster_grades SET experience = 11600 WHERE monster_id = 2558 AND grade = 2;
UPDATE monster_grades SET experience = 13600 WHERE monster_id = 2558 AND grade = 3;
UPDATE monster_grades SET experience = 15600 WHERE monster_id = 2558 AND grade = 4;
UPDATE monster_grades SET experience = 17600 WHERE monster_id = 2558 AND grade = 5;
-- Cruskof le Rustre : Crustorail Morito (1063)
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2559 AND grade = 1;
UPDATE monster_grades SET experience = 11600 WHERE monster_id = 2559 AND grade = 2;
UPDATE monster_grades SET experience = 13600 WHERE monster_id = 2559 AND grade = 3;
UPDATE monster_grades SET experience = 15600 WHERE monster_id = 2559 AND grade = 4;
UPDATE monster_grades SET experience = 17600 WHERE monster_id = 2559 AND grade = 5;
-- Crusmeyer le Pervers : Crustorail Passaoh (1062)
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2560 AND grade = 1;
UPDATE monster_grades SET experience = 11600 WHERE monster_id = 2560 AND grade = 2;
UPDATE monster_grades SET experience = 13600 WHERE monster_id = 2560 AND grade = 3;
UPDATE monster_grades SET experience = 15600 WHERE monster_id = 2560 AND grade = 4;
UPDATE monster_grades SET experience = 17600 WHERE monster_id = 2560 AND grade = 5;
-- Crathdogue le Cruel : Craqueleur Poli (1025)
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2561 AND grade = 1;
UPDATE monster_grades SET experience = 28000 WHERE monster_id = 2561 AND grade = 2;
UPDATE monster_grades SET experience = 36000 WHERE monster_id = 2561 AND grade = 3;
UPDATE monster_grades SET experience = 44000 WHERE monster_id = 2561 AND grade = 4;
UPDATE monster_grades SET experience = 52000 WHERE monster_id = 2561 AND grade = 5;
-- Diskord le Belliqueux : Disciple Zoth (1055)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2562 AND grade = 1;
UPDATE monster_grades SET experience = 45000 WHERE monster_id = 2562 AND grade = 2;
UPDATE monster_grades SET experience = 50000 WHERE monster_id = 2562 AND grade = 3;
UPDATE monster_grades SET experience = 55000 WHERE monster_id = 2562 AND grade = 4;
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2562 AND grade = 5;
-- Fantoch le Pantin : Fantôme Apero (932)
UPDATE monster_grades SET experience = 21998 WHERE monster_id = 2563 AND grade = 1;
UPDATE monster_grades SET experience = 23000 WHERE monster_id = 2563 AND grade = 2;
UPDATE monster_grades SET experience = 24002 WHERE monster_id = 2563 AND grade = 3;
UPDATE monster_grades SET experience = 25004 WHERE monster_id = 2563 AND grade = 4;
UPDATE monster_grades SET experience = 26006 WHERE monster_id = 2563 AND grade = 5;
-- Fanlagoel le Comique : Fantôme Maho Firefoux (584)
UPDATE monster_grades SET experience = 280000 WHERE monster_id = 2564 AND grade = 1;
UPDATE monster_grades SET experience = 290000 WHERE monster_id = 2564 AND grade = 2;
UPDATE monster_grades SET experience = 300000 WHERE monster_id = 2564 AND grade = 3;
UPDATE monster_grades SET experience = 310000 WHERE monster_id = 2564 AND grade = 4;
UPDATE monster_grades SET experience = 320000 WHERE monster_id = 2564 AND grade = 5;
-- Floanna la Blonde : Floribonde (1029)
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2565 AND grade = 1;
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2565 AND grade = 2;
UPDATE monster_grades SET experience = 46000 WHERE monster_id = 2565 AND grade = 3;
UPDATE monster_grades SET experience = 52000 WHERE monster_id = 2565 AND grade = 4;
UPDATE monster_grades SET experience = 58000 WHERE monster_id = 2565 AND grade = 5;
-- Gastroth la Contagieuse : Gamine Zoth (1053)
UPDATE monster_grades SET experience = 50000 WHERE monster_id = 2566 AND grade = 1;
UPDATE monster_grades SET experience = 55000 WHERE monster_id = 2566 AND grade = 2;
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2566 AND grade = 3;
UPDATE monster_grades SET experience = 65000 WHERE monster_id = 2566 AND grade = 4;
UPDATE monster_grades SET experience = 70000 WHERE monster_id = 2566 AND grade = 5;
-- Faufoll la Joyeuse : Fauchalak (783)
UPDATE monster_grades SET experience = 80000 WHERE monster_id = 2567 AND grade = 1;
UPDATE monster_grades SET experience = 86000 WHERE monster_id = 2567 AND grade = 2;
UPDATE monster_grades SET experience = 92000 WHERE monster_id = 2567 AND grade = 3;
UPDATE monster_grades SET experience = 98000 WHERE monster_id = 2567 AND grade = 4;
UPDATE monster_grades SET experience = 104000 WHERE monster_id = 2567 AND grade = 5;
-- Germinol l'Indigent : Gamino (668)
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2568 AND grade = 1;
UPDATE monster_grades SET experience = 14600 WHERE monster_id = 2568 AND grade = 2;
UPDATE monster_grades SET experience = 15200 WHERE monster_id = 2568 AND grade = 3;
UPDATE monster_grades SET experience = 15800 WHERE monster_id = 2568 AND grade = 4;
UPDATE monster_grades SET experience = 16400 WHERE monster_id = 2568 AND grade = 5;
-- Guerumoth le Collant : Guerrier Zoth (1054)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2569 AND grade = 1;
UPDATE monster_grades SET experience = 50000 WHERE monster_id = 2569 AND grade = 2;
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2569 AND grade = 3;
UPDATE monster_grades SET experience = 70000 WHERE monster_id = 2569 AND grade = 4;
UPDATE monster_grades SET experience = 80000 WHERE monster_id = 2569 AND grade = 5;
-- Kaskapointhe la Couverte : Kaskargo (1044)
UPDATE monster_grades SET experience = 60000 WHERE monster_id = 2570 AND grade = 1;
UPDATE monster_grades SET experience = 68000 WHERE monster_id = 2570 AND grade = 2;
UPDATE monster_grades SET experience = 76000 WHERE monster_id = 2570 AND grade = 3;
UPDATE monster_grades SET experience = 84000 WHERE monster_id = 2570 AND grade = 4;
UPDATE monster_grades SET experience = 92000 WHERE monster_id = 2570 AND grade = 5;
-- Kido l'Âtre : Kido (1069)
UPDATE monster_grades SET experience = 22000 WHERE monster_id = 2571 AND grade = 1;
UPDATE monster_grades SET experience = 29000 WHERE monster_id = 2571 AND grade = 2;
UPDATE monster_grades SET experience = 36000 WHERE monster_id = 2571 AND grade = 3;
UPDATE monster_grades SET experience = 43000 WHERE monster_id = 2571 AND grade = 4;
UPDATE monster_grades SET experience = 50000 WHERE monster_id = 2571 AND grade = 5;
-- Kilimanj'haro le Grimpeur : Kilibriss (1070)
UPDATE monster_grades SET experience = 23000 WHERE monster_id = 2572 AND grade = 1;
UPDATE monster_grades SET experience = 30000 WHERE monster_id = 2572 AND grade = 2;
UPDATE monster_grades SET experience = 37000 WHERE monster_id = 2572 AND grade = 3;
UPDATE monster_grades SET experience = 44000 WHERE monster_id = 2572 AND grade = 4;
UPDATE monster_grades SET experience = 51000 WHERE monster_id = 2572 AND grade = 5;
-- Koktèle le Secoué : Kokoko (209)
UPDATE monster_grades SET experience = 12000 WHERE monster_id = 2573 AND grade = 1;
UPDATE monster_grades SET experience = 12400 WHERE monster_id = 2573 AND grade = 2;
UPDATE monster_grades SET experience = 12800 WHERE monster_id = 2573 AND grade = 3;
UPDATE monster_grades SET experience = 13200 WHERE monster_id = 2573 AND grade = 4;
UPDATE monster_grades SET experience = 13600 WHERE monster_id = 2573 AND grade = 5;
-- Larvonika l'Instrument : Larve Bleue (31)
UPDATE monster_grades SET experience = 400 WHERE monster_id = 2574 AND grade = 1;
UPDATE monster_grades SET experience = 500 WHERE monster_id = 2574 AND grade = 2;
UPDATE monster_grades SET experience = 600 WHERE monster_id = 2574 AND grade = 3;
UPDATE monster_grades SET experience = 700 WHERE monster_id = 2574 AND grade = 4;
UPDATE monster_grades SET experience = 800 WHERE monster_id = 2574 AND grade = 5;
-- Ouashouash l'Exubérant : Le Ouassingue Entourbé (1096)
UPDATE monster_grades SET experience = 13000 WHERE monster_id = 2575 AND grade = 1;
UPDATE monster_grades SET experience = 14600 WHERE monster_id = 2575 AND grade = 2;
UPDATE monster_grades SET experience = 16200 WHERE monster_id = 2575 AND grade = 3;
UPDATE monster_grades SET experience = 17800 WHERE monster_id = 2575 AND grade = 4;
UPDATE monster_grades SET experience = 19400 WHERE monster_id = 2575 AND grade = 5;
-- Meuroup le Prêtre : Meupette (1046)
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2577 AND grade = 1;
UPDATE monster_grades SET experience = 43000 WHERE monster_id = 2577 AND grade = 2;
UPDATE monster_grades SET experience = 46000 WHERE monster_id = 2577 AND grade = 3;
UPDATE monster_grades SET experience = 49000 WHERE monster_id = 2577 AND grade = 4;
UPDATE monster_grades SET experience = 52000 WHERE monster_id = 2577 AND grade = 5;
-- Don Kizoth l'Obstiné : Maître Zoth (1052)
UPDATE monster_grades SET experience = 70000 WHERE monster_id = 2578 AND grade = 1;
UPDATE monster_grades SET experience = 82000 WHERE monster_id = 2578 AND grade = 2;
UPDATE monster_grades SET experience = 94000 WHERE monster_id = 2578 AND grade = 3;
UPDATE monster_grades SET experience = 106000 WHERE monster_id = 2578 AND grade = 4;
UPDATE monster_grades SET experience = 118000 WHERE monster_id = 2578 AND grade = 5;
-- Nerdeubeu le Flagellant : Nerbe (1074)
UPDATE monster_grades SET experience = 24000 WHERE monster_id = 2579 AND grade = 1;
UPDATE monster_grades SET experience = 28000 WHERE monster_id = 2579 AND grade = 2;
UPDATE monster_grades SET experience = 32000 WHERE monster_id = 2579 AND grade = 3;
UPDATE monster_grades SET experience = 36000 WHERE monster_id = 2579 AND grade = 4;
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2579 AND grade = 5;
-- Mufguedin le Suprême : Mufafah (1068)
UPDATE monster_grades SET experience = 28000 WHERE monster_id = 2580 AND grade = 1;
UPDATE monster_grades SET experience = 31000 WHERE monster_id = 2580 AND grade = 2;
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2580 AND grade = 3;
UPDATE monster_grades SET experience = 37000 WHERE monster_id = 2580 AND grade = 4;
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2580 AND grade = 5;
-- Palmbytch la Bronzée : Palmifleur Kouraçao (1064)
UPDATE monster_grades SET experience = 10000 WHERE monster_id = 2581 AND grade = 1;
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2581 AND grade = 2;
UPDATE monster_grades SET experience = 22000 WHERE monster_id = 2581 AND grade = 3;
UPDATE monster_grades SET experience = 28000 WHERE monster_id = 2581 AND grade = 4;
UPDATE monster_grades SET experience = 34000 WHERE monster_id = 2581 AND grade = 5;
-- Palmito le Menteur : Palmifleur Malibout (1065)
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2582 AND grade = 1;
UPDATE monster_grades SET experience = 13600 WHERE monster_id = 2582 AND grade = 2;
UPDATE monster_grades SET experience = 17600 WHERE monster_id = 2582 AND grade = 3;
UPDATE monster_grades SET experience = 21600 WHERE monster_id = 2582 AND grade = 4;
UPDATE monster_grades SET experience = 25600 WHERE monster_id = 2582 AND grade = 5;
-- Palmiche le Serein : Palmifleur Morito (1067)
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2583 AND grade = 1;
UPDATE monster_grades SET experience = 13600 WHERE monster_id = 2583 AND grade = 2;
UPDATE monster_grades SET experience = 17600 WHERE monster_id = 2583 AND grade = 3;
UPDATE monster_grades SET experience = 21600 WHERE monster_id = 2583 AND grade = 4;
UPDATE monster_grades SET experience = 25600 WHERE monster_id = 2583 AND grade = 5;
-- Palmiflette le Convivial : Palmifleur Passaoh (1066)
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2584 AND grade = 1;
UPDATE monster_grades SET experience = 13600 WHERE monster_id = 2584 AND grade = 2;
UPDATE monster_grades SET experience = 17600 WHERE monster_id = 2584 AND grade = 3;
UPDATE monster_grades SET experience = 21600 WHERE monster_id = 2584 AND grade = 4;
UPDATE monster_grades SET experience = 25600 WHERE monster_id = 2584 AND grade = 5;
-- Osuxion le Vampirique : Osurc (392)
UPDATE monster_grades SET experience = 12600 WHERE monster_id = 2585 AND grade = 1;
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2585 AND grade = 2;
UPDATE monster_grades SET experience = 15400 WHERE monster_id = 2585 AND grade = 3;
UPDATE monster_grades SET experience = 16800 WHERE monster_id = 2585 AND grade = 4;
UPDATE monster_grades SET experience = 18200 WHERE monster_id = 2585 AND grade = 5;
-- Seripoth l'Ennemi : Sergent Zoth (1056)
UPDATE monster_grades SET experience = 62000 WHERE monster_id = 2587 AND grade = 1;
UPDATE monster_grades SET experience = 70000 WHERE monster_id = 2587 AND grade = 2;
UPDATE monster_grades SET experience = 78000 WHERE monster_id = 2587 AND grade = 3;
UPDATE monster_grades SET experience = 86000 WHERE monster_id = 2587 AND grade = 4;
UPDATE monster_grades SET experience = 94000 WHERE monster_id = 2587 AND grade = 5;
-- Sparoket le Lanceur : Sparo (1048)
UPDATE monster_grades SET experience = 17000 WHERE monster_id = 2588 AND grade = 1;
UPDATE monster_grades SET experience = 23000 WHERE monster_id = 2588 AND grade = 2;
UPDATE monster_grades SET experience = 29000 WHERE monster_id = 2588 AND grade = 3;
UPDATE monster_grades SET experience = 35000 WHERE monster_id = 2588 AND grade = 4;
UPDATE monster_grades SET experience = 41000 WHERE monster_id = 2588 AND grade = 5;
-- Ougaould le Parasite : Ouginak (301)
UPDATE monster_grades SET experience = 12500 WHERE monster_id = 2589 AND grade = 1;
UPDATE monster_grades SET experience = 14500 WHERE monster_id = 2589 AND grade = 2;
UPDATE monster_grades SET experience = 16500 WHERE monster_id = 2589 AND grade = 3;
UPDATE monster_grades SET experience = 18500 WHERE monster_id = 2589 AND grade = 4;
UPDATE monster_grades SET experience = 20500 WHERE monster_id = 2589 AND grade = 5;
-- Pandanlagl la Saoule : Pandalette Ivre (547)
UPDATE monster_grades SET experience = 8000 WHERE monster_id = 2590 AND grade = 1;
UPDATE monster_grades SET experience = 14000 WHERE monster_id = 2590 AND grade = 2;
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2590 AND grade = 3;
UPDATE monster_grades SET experience = 26000 WHERE monster_id = 2590 AND grade = 4;
UPDATE monster_grades SET experience = 32000 WHERE monster_id = 2590 AND grade = 5;
-- Pandouille le Titubant : Pandawa Ivre (534)
UPDATE monster_grades SET experience = 16000 WHERE monster_id = 2591 AND grade = 1;
UPDATE monster_grades SET experience = 24000 WHERE monster_id = 2591 AND grade = 2;
UPDATE monster_grades SET experience = 32000 WHERE monster_id = 2591 AND grade = 3;
UPDATE monster_grades SET experience = 40000 WHERE monster_id = 2591 AND grade = 4;
UPDATE monster_grades SET experience = 48000 WHERE monster_id = 2591 AND grade = 5;
-- Pandimaensh l'Animateur : Pandit (517)
UPDATE monster_grades SET experience = 18000 WHERE monster_id = 2592 AND grade = 1;
UPDATE monster_grades SET experience = 19000 WHERE monster_id = 2592 AND grade = 2;
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2592 AND grade = 3;
UPDATE monster_grades SET experience = 21000 WHERE monster_id = 2592 AND grade = 4;
UPDATE monster_grades SET experience = 22000 WHERE monster_id = 2592 AND grade = 5;
-- Pandimy le Contagieux : Pandikaze (566)
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2593 AND grade = 1;
UPDATE monster_grades SET experience = 23000 WHERE monster_id = 2593 AND grade = 2;
UPDATE monster_grades SET experience = 26000 WHERE monster_id = 2593 AND grade = 3;
UPDATE monster_grades SET experience = 29000 WHERE monster_id = 2593 AND grade = 4;
UPDATE monster_grades SET experience = 32000 WHERE monster_id = 2593 AND grade = 5;
-- Pandive le Végétarien : Maître Pandore (612)
UPDATE monster_grades SET experience = 400000 WHERE monster_id = 2597 AND grade = 1;
UPDATE monster_grades SET experience = 420000 WHERE monster_id = 2597 AND grade = 2;
UPDATE monster_grades SET experience = 440000 WHERE monster_id = 2597 AND grade = 3;
UPDATE monster_grades SET experience = 460000 WHERE monster_id = 2597 AND grade = 4;
UPDATE monster_grades SET experience = 480000 WHERE monster_id = 2597 AND grade = 5;
-- Pangraive le Militant : Pandule (549)
UPDATE monster_grades SET experience = 20000 WHERE monster_id = 2598 AND grade = 1;
UPDATE monster_grades SET experience = 28000 WHERE monster_id = 2598 AND grade = 2;
UPDATE monster_grades SET experience = 36000 WHERE monster_id = 2598 AND grade = 3;
UPDATE monster_grades SET experience = 44000 WHERE monster_id = 2598 AND grade = 4;
UPDATE monster_grades SET experience = 52000 WHERE monster_id = 2598 AND grade = 5;
-- Champmé le Méchant : Champmane (1156)
UPDATE monster_grades SET experience = 120000 WHERE monster_id = 2600 AND grade = 1;
UPDATE monster_grades SET experience = 150000 WHERE monster_id = 2600 AND grade = 2;
UPDATE monster_grades SET experience = 180000 WHERE monster_id = 2600 AND grade = 3;
UPDATE monster_grades SET experience = 210000 WHERE monster_id = 2600 AND grade = 4;
UPDATE monster_grades SET experience = 240000 WHERE monster_id = 2600 AND grade = 5;
-- Tromplamor le Survivant : Tromperelle (1153)
UPDATE monster_grades SET experience = 88000 WHERE monster_id = 2601 AND grade = 1;
UPDATE monster_grades SET experience = 108000 WHERE monster_id = 2601 AND grade = 2;
UPDATE monster_grades SET experience = 128000 WHERE monster_id = 2601 AND grade = 3;
UPDATE monster_grades SET experience = 148000 WHERE monster_id = 2601 AND grade = 4;
UPDATE monster_grades SET experience = 168000 WHERE monster_id = 2601 AND grade = 5;
-- Roy le Merlin : Roissingue (1057)
UPDATE monster_grades SET experience = 200000 WHERE monster_id = 2614 AND grade = 1;
UPDATE monster_grades SET experience = 220000 WHERE monster_id = 2614 AND grade = 2;
UPDATE monster_grades SET experience = 240000 WHERE monster_id = 2614 AND grade = 3;
UPDATE monster_grades SET experience = 260000 WHERE monster_id = 2614 AND grade = 4;
UPDATE monster_grades SET experience = 280000 WHERE monster_id = 2614 AND grade = 5;
-- Scaratyn l'huitre : Scaratos (830)
UPDATE monster_grades SET experience = 9600 WHERE monster_id = 2615 AND grade = 1;
UPDATE monster_grades SET experience = 9800 WHERE monster_id = 2615 AND grade = 2;
UPDATE monster_grades SET experience = 10000 WHERE monster_id = 2615 AND grade = 3;
UPDATE monster_grades SET experience = 10200 WHERE monster_id = 2615 AND grade = 4;
UPDATE monster_grades SET experience = 10400 WHERE monster_id = 2615 AND grade = 5;
-- Ouature la Mobile : La Ouassingue (495)
UPDATE monster_grades SET experience = 15000 WHERE monster_id = 2616 AND grade = 1;
UPDATE monster_grades SET experience = 16400 WHERE monster_id = 2616 AND grade = 2;
UPDATE monster_grades SET experience = 17800 WHERE monster_id = 2616 AND grade = 3;
UPDATE monster_grades SET experience = 19200 WHERE monster_id = 2616 AND grade = 4;
UPDATE monster_grades SET experience = 20600 WHERE monster_id = 2616 AND grade = 5;
