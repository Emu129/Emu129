# TODO : rendre le client jouable sous Ruffle

## Constats (2026-12-15)

- Chrome : on entre en jeu, carte, déplacement, équipements et bulle de chat OK.
- Firefox : bloquait sur `spells` (localStorage plafonné à 5 Mo). Cache du lang passé en IndexedDB dans `index.html`, pas encore revérifié. Globalement Firefox tourne moins bien que Chrome.
- Ouvrir l'inventaire fige le jeu 2 à 3 s, à chaque ouverture. Ce n'est ni le stockage ni la console (mesuré) : c'est le temps de calcul de Ruffle.
- Chat : il n'était pas vide, Ruffle le remettait en haut. Corrigé le 2026-12-15 (patch dans Emu129-client-ruffle), comme la police (Arial au lieu de Verdana). Reste : la molette ne fait pas défiler le chat.
- « Chargement de la carte » restait affiché : corrigé le 2026-12-15 (patch `core-message-carte.pl` dans Emu129-client-ruffle), vérifié sur 6 changements de carte.
- Mémoire : environ 2,6 Go après une dizaine de minutes de jeu dans Ruffle Desktop (vu une fois, à surveiller).
- Pas testé : combat, son, échanges, raccourcis clavier, multicompte.

## Pistes, de la plus simple à la plus lourde

1. **Qualité et résolution** (sans compiler). Ruffle dessine à la résolution de l'écran : sur un écran haute densité (Retina), 4 fois plus de pixels pour un rendu identique. Forcer la qualité basse garde la résolution native et règle la lenteur (constaté sur Mac avec le client Ashes Wakfu, oct. 2026). À faire ici : `quality: "low"` et rendu en 1x dans `index.html`, puis remesurer l'inventaire.
2. **Limite de setInterval** (recompiler Ruffle, donc installer Rust : demander avant). Ruffle limite à 20 les rappels de minuteur ; au-delà il perd la synchro et abandonne. Monter la limite à 4000 avait corrigé le problème sur le client Ashes Wakfu. Le client 1.29 utilise beaucoup de minuteurs : peut expliquer saccades et comportements bizarres.
3. **Ruffle Desktop** (FAIT le 2026-12-15 sous Windows : `LancerDesktop.bat`, inventaire 0,6 s au lieu de 2-3 s, chat et police corrigés ; reste le Mac) (.exe natif au lieu de WebAssembly) : plus rapide, vraies connexions TCP (plus de passerelle ni de limite de stockage). Perd le « sans rien télécharger », mais remplacerait le projecteur Flash.
4. **Profiler Ruffle** sur l'ouverture de l'inventaire, corriger le moteur et proposer le correctif en amont (profite aussi à Dofus Retro).
5. **Retoucher le SWF du client** si un bout de code précis est lent ou mal géré par Ruffle (comme `outils\ElargirImports.java` pour les imports).
6. Molette de la souris sans effet sur le chat (la barre de défilement marche).

## Contexte

- Post forum Dofus Retro de RawZ06 (sept. 2026) : Retro lancé nativement sur Mac ARM avec Ruffle dans Electron, à la place de PepperFlash + flash-player-loader. Dépôt : https://github.com/RawZ06/Dofus-retro-ruffle
- Réponse d'Ankama : leurs développeurs avaient essayé, certains éléments étaient cassés et les performances trop basses, surtout en multicompte.
- Rosetta disparaît en septembre 2027 : Retro ne tournera plus sur un Mac à jour sans une solution de ce type.
