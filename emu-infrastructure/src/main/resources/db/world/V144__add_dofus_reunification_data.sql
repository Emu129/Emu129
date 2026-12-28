-- Réunification des six Dofus (EMU129-286).
-- Généré par tools/generate_retro_content_migration.py avec tools/retro_content/dofus_reunification.json :
-- textes du Dofus Retro 1.50 et base publique de StarLoco. Estimé, faute de source : expérience et kamas des monstres, niveaux de chasseur.

INSERT INTO item_types VALUES
    (130, 13, 'Fragment de Dofus');

INSERT INTO item_templates (id, type_id, name, level, weight, price) VALUES
    (13081, 130, 'Fragment d''Aerafal', 1, 1, 1),
    (13082, 130, 'Fragment d''Ignemikhal', 1, 1, 1),
    (13083, 130, 'Fragment d''Aguabrial', 1, 1, 1),
    (13084, 130, 'Fragment de Terrakourial', 1, 1, 1),
    (13085, 130, 'Fragment de Dardondakal', 1, 1, 1),
    (13086, 130, 'Fragment de Grougalorasalar', 1, 1, 1),
    (13087, 130, 'Fragment d''Aerafal éclatant', 1, 1, 1),
    (13088, 130, 'Fragment d''Ignemikhal éclatant', 1, 1, 1),
    (13089, 130, 'Fragment d''Aguabrial éclatant', 1, 1, 1),
    (13090, 130, 'Fragment de Terrakourial éclatant', 1, 1, 1),
    (13091, 130, 'Fragment de Dardondakal éclatant', 1, 1, 1),
    (13092, 130, 'Fragment de Grougalorasalar éclatant', 1, 1, 1),
    (13093, 82, 'Bouclier des âmes', 1, 1, 1),
    (13094, 50, 'Bouclier des âmes éclatant', 1, 1, 1),
    (13095, 113, 'Dofusteuse Éclatante', 1, 0, 200000);

INSERT INTO item_template_effects VALUES
    (13081, 0, 2146, 0, 0),
    (13082, 0, 2146, 0, 0),
    (13083, 0, 2146, 0, 0),
    (13084, 0, 2146, 0, 0),
    (13085, 0, 2146, 0, 0),
    (13086, 0, 2146, 0, 0),
    (13093, 0, 2146, 0, 0),
    (13095, 0, 973, 0, 0),
    (13095, 1, 971, 0, 0),
    (13095, 2, 972, 0, 0),
    (13095, 3, 808, 1, 600),
    (13095, 4, 974, 0, 0),
    (13095, 5, 975, 0, 0),
    (13095, 6, 724, 1, 1),
    (13095, 7, 723, 0, 0);

INSERT INTO item_template_conditions VALUES
    (13081, 'PO=737'),
    (13082, 'PO=694'),
    (13083, 'PO=739'),
    (13084, 'PO=7754'),
    (13085, 'PO=7115'),
    (13086, 'PO=7114'),
    (13093, 'PO=737&PO=694&PO=739&PO=7754&PO=7115&PO=7114'),
    (13095, 'PO=737&PO=694&PO=739&PO=7754&PO=7115&PO=7114');

INSERT INTO recipe_ingredients VALUES
    (13095, 958, 1),
    (13095, 13087, 1),
    (13095, 13088, 1),
    (13095, 13089, 1),
    (13095, 13090, 1),
    (13095, 13091, 1),
    (13095, 13092, 1),
    (13095, 13094, 1);

INSERT INTO skill_recipes VALUES
    (64, 13095);

INSERT INTO dialog_questions VALUES
    (9869, 'Bonjour #1, tu arrives plus tôt que je l''avais prévu.'),
    (9870, 'Tu es surpris que je connaisse ton nom ? Saches qu''aucun secret n''échappe à la vigilance de Jack ! Ta destinée, jeune aventurier, est toute tracée... et je peux te la conter si tu le souhaites.'),
    (9871, 'Hm. Je pense que je t''ai mal jugé. Je t''invite à aller mâcher des pousses de bambou et arrêter de me faire perdre mon temps.'),
    (9872, 'Hé hé hé... De l''audace, j''aime ça. Tu es à la recherche d''une puissance dépassant tout ce que tu as connu jusqu''à présent, pas vrai ? Laisse-moi te guider.'),
    (9873, 'Alors, reprenons ton parcours depuis le début. Tu t''es rendu en Pandala afin de découvrir les secrets des Dofus. Durant ton aventure...'),
    (9874, '... Un de mes semblables a essayé de te rouler en te donnant un faux Dofus...'),
    (9875, '... Tu as réussi à tromper les Wabbits en dérobant leur précieux trophée...'),
    (9876, '... Le Skeunk n''est plus le même depuis que tu es passé lui subtiliser son Dofus Kaliptus...'),
    (9877, '... Tu as renversé le terrible Dark Vlad et obtenu son Dofus Emeraude ...'),
    (9878, '... Le labyrinthe du Minotoror ne t''a pas ralenti, tu es même parvenu à voler le Dofus Pourpre à son maître ...'),
    (9879, '... Tu as mis la main sur le fabuleux Dofus Turquoise, c''est la première fois que je le vois de mes propres yeux ...'),
    (9880, '... Otomaï a placé sa confiance en toi, et tu as su lui prouver que tu méritais ce Dofus Ocre ...'),
    (9881, '... Tu as escaladé les plus hautes cimes de Cania, afin d''y trouver Ilyzaelle et son armée d''élite. Mais ils n''ont pas pu t''empêcher de subtiliser son Dofus Ivoire ...'),
    (9882, '... La terrible Crocabulia, mère de Crocoburio n''a pas su protéger le Dofus Vulbis ?  
 
C''est... étonnant...'),
    (9883, '... Le lieutenant d''Uk''Not''Allag, Qu''Tan, se mord encore les doigts de t''avoir laissé partir avec son Dofus Ébène ...'),
    (9884, '... C''est incroyable. Ton parcours est digne des plus grands. Je me sens privilégié de te parler de ces fragments...'),
    (9885, '... Tu as encore du chemin à faire, mais ça ne va pas t''empêcher d''accomplir ton devoir. Celui de redonner l''éclat à ces fragments...'),
    (9886, '... Tu n''as pas fait grand chose de ta vie jusqu''à présent, il est peut-être temps de changer ça. Ton destin est de redonner l''éclat à ces fragments...'),
    (9887, 'Lorsque le démon Uk''Not''Allag a envahi Amakna avec ses sbires pour s''emparer des précieux Dofus, une pluie de météorites s''est abattue sur les montagnes des craqueleurs. De nombreux curieux sont allés voir ce qui se passait, et ils ont découvert ces fragments. Pensant qu''ils étaient d''une manière ou d''une autre liés aux démons, les Amaknéens les ont cachés. J''en ai retrouvés dans ma cave il y a une dizaine d''années et j''ai commencé à les étudier.'),
    (9888, 'Tu vois ce réceptacle à côté de moi ? A première vue, on pourrait penser qu''il s''agit d''une attraction touristique construite de toute pièce pour perpétuer cette rumeur comme quoi il serait possible de réveiller son potentiel en Pandala.  
 
Mais il n''en est rien... ces fragments résonnent vraiment avec cette statue, malheureusement la magie de ces fragments est depuis longtemps inhibée.'),
    (9889, 'Un grand nombre d''âmes est nécessaire pour raviver leur éclat d''antan. Proches de leur Dofus respectif, ils sont capables d''absorber l''énergie vitale d''un être juste avant qu''il disparaisse en Externam.'),
    (9890, 'Si tu me ramènes un fragment débordant d''âmes, je prierai en ton nom auprès du réceptacle afin de lui réinsuffler sa magie. 
 
Accomplis l''exploit avec les 6 fragments et peut-être qu''un objet d''une aura divine te sera accessible...'),
    (9891, '#1, choisis un fragment et je te le remettrai, mais uniquement si tu me présentes le Dofus correspondant.'),
    (9892, 'Hm... Non, je pense que ce n''est pas une bonne idée. Tu n''as pas encore ce qu''il faut pour te frotter à ces créatures.'),
    (9893, 'Bien, n''oublie pas que tant que ce fragment n''est pas chargé, je ne pourrais pas te l''échanger contre un autre. Es-tu sûr de ton choix ?'),
    (9894, 'Bien, n''oublie pas que tant que ce fragment n''est pas chargé, je ne pourrais pas te l''échanger contre un autre. Es-tu sûr de ton choix ?'),
    (9895, 'Bien, n''oublie pas que tant que ce fragment n''est pas chargé, je ne pourrais pas te l''échanger contre un autre. Es-tu sûr de ton choix ?'),
    (9896, 'Bien, n''oublie pas que tant que ce fragment n''est pas chargé, je ne pourrais pas te l''échanger contre un autre. Es-tu sûr de ton choix ?'),
    (9897, 'Bien, n''oublie pas que tant que ce fragment n''est pas chargé, je ne pourrais pas te l''échanger contre un autre. Es-tu sûr de ton choix ?'),
    (9898, 'Bien, n''oublie pas que tant que ce fragment n''est pas chargé, je ne pourrais pas te l''échanger contre un autre. Es-tu sûr de ton choix ?'),
    (9899, 'Il y a certaines règles à respecter pour que le fragment puisse accueillir les âmes des monstres que tu occis : premièrement il faut que le Dofus correspondant soit à côté de lui. 
 
Ensuite, l''âme doit être "fraîche" : si le monstre était enfermé dans une pierre d''âme elle perd toutes ses propriétés. 
 
Dernièrement, plus le monstre a une âme puissante, plus le fragment réagirait à celle-ci.'),
    (9900, 'Il faut que tu fasses appel à ta connaissance de la faune. Chaque fragment résonne avec son Dofus, et donc son ancien propriétaire. Par exemple, le Dofus Emeraude provenant du Dark Vlad, les monstres de sa forêt maléfique, du cimetière et les bandits sont naturellement attirés vers le fragment. 
 
Dans tous les cas, il te suffit d''observer le fragment et voir si il réagit après un combat.'),
    (9901, '#1, avances-tu sur ta quête ?'),
    (9902, 'Bien... Ne perd pas de vue ton objectif. A plus tard.'),
    (9903, 'Oh ! Ce fragment est plein à craquer, il est prêt à être insufflé de la magie du réceptacle.'),
    (9904, '*Murmure une incantation dans une langue allochtone*'),
    (9905, '#1, tu l''as fais. Te voilà maître des 6 fragments de Dofus. Comment te sens-tu ?'),
    (9906, 'L''aventure est une récompense suffisante. N''est-ce pas une métaphore sur notre existence même ?  
 
Prends ce moment pour refléter sur ce parcours qui t''a mené à ce moment de ta vie.'),
    (9907, 'Houlà ! Ne t''emballe pas ! Tu as accompli un grand exploit, certes, mais il te reste une dernière étape à accomplir afin de concrétiser tout cela.'),
    (9908, 'Lorsqu''un fragment retrouvait sa magie, j''en ai profité pour enfermer une partie de celle-ci dans une gemme que j''ai ensuite sertie sur un bouclier spécial.'),
    (9909, 'Équipé des 6 Dofus Primordiaux, ce bouclier est capable d''absorber à son tour des âmes. Ceci fait, il deviendra un ingrédient essentiel afin de fabriquer cet objet légendaire qui te permettra de t''élever parmi les tiens. 
 
Je suis le propriétaire du bouclier, je te laisse donc deviner le type d''âmes qui sont attirées par celui-ci...'),
    (9910, '#1, te voilà proche du sommet.'),
    (9911, 'Bien... Ne perd pas de vue ton objectif. A plus tard.'),
    (9912, 'Tu y es enfin parvenu ! De mon côté je suis prêt à incanter une toute dernière fois la magie de mes aïeuls.'),
    (9913, 'Voilà, tu as entre tes mains la dernière pièce pour obtenir la légendaire Dofusteuse Éclatante.'),
    (9914, 'Hé hé, oui, c''est ce que la plupart des gens pensent. Mais il ne s''agit que d''un modèle appauvri. Bien qu''elle dispose de propriétés puissantes, il lui manque les ingrédients clés pour lui redonner son éclat. 
 
Comprends-tu mieux la finalité de ce périple ?'),
    (9915, 'Hm. Laisse-moi être plus explicite, écoute attentivement : 
 
Afin de dévoiler la véritable forme de la Dofusteuse, tu auras besoin de la cape originale, bien entendu, des 6 fragments chargés ainsi que du Bouclier des âmes. 
 
Un maître tailleur est indispensable pour la concevoir.'),
    (9916, 'Tu as bien compris ce que t''ai expliqué ?'),
    (9917, 'Parfait. 
 
C''est ainsi que nos chemins se séparent #1. Mon destin était de croiser le tien et de guider le véritable détenteur de la Dofusteuse.  
Ceci étant accompli, je peux enfin aller reposer auprès des miens.  
 
Adieu, #1.'),
    (9918, 'Voici le fragment, bonne chance, jeune aventurier.'),
    (9919, '... Tu n''es pas parvenu à mettre la main sur le Dofawa ...'),
    (9920, '... Tu n''es pas parvenu à mettre la main sur le Dofus Cawotte ...'),
    (9921, '... Tu n''es pas parvenu à mettre la main sur le Dofus Kaliptus ...'),
    (9922, '... Tu n''es pas parvenu à mettre la main sur le Dofus Emeraude ...'),
    (9923, '... Tu n''es pas parvenu à mettre la main sur le Dofus Pourpre ...'),
    (9924, '... Tu n''es pas parvenu à mettre la main sur le Dofus Turquoise ...'),
    (9925, '... Tu n''es pas parvenu à mettre la main sur le Dofus Ocre ...'),
    (9926, '... Tu n''es pas parvenu à mettre la main sur le Dofus Ivoire ...'),
    (9927, '... Tu n''es pas parvenu à mettre la main sur le Dofus Vulbis ...'),
    (9928, '... Tu n''es pas parvenu à mettre la main sur le Dofus Ébène ...'),
    (9929, 'Bonjour jeune aventurier, tu n''es pas encore en mesure d''accomplir ce que le destin te réserve... revient quand tu seras plus expérimenté.');

INSERT INTO dialog_answers VALUES
    (9904, 'Hausser les sourcils'),
    (9905, 'Non, pas vraiment.'),
    (9906, 'Croiser les bras'),
    (9907, 'Non, pas vraiment.'),
    (9908, 'Oui !'),
    (9909, 'Oui !'),
    (9910, 'Continuer la discussion'),
    (9911, 'Continuer la discussion'),
    (9912, 'Continuer la discussion'),
    (9913, 'Continuer la discussion'),
    (9914, 'Continuer la discussion'),
    (9915, 'Continuer la discussion'),
    (9916, 'Continuer la discussion'),
    (9917, 'Continuer la discussion'),
    (9918, 'Continuer la discussion'),
    (9919, 'Continuer la discussion'),
    (9920, 'Continuer la discussion'),
    (9923, 'Des fragments ?'),
    (9924, 'Des fragments ?'),
    (9925, 'Des fragments ?'),
    (9926, 'Continuer la discussion'),
    (9927, 'Que faire ?'),
    (9928, 'Continuer la discussion'),
    (9929, 'Là, ça devient intéressant, en route !'),
    (9930, 'Fragment d''Aerafal (niveau 60)'),
    (9931, 'Fragment d''Ignemikhal (niveau 90)'),
    (9932, 'Fragment d''Aguabrial (niveau 120)'),
    (9933, 'Fragment de Terrakourial (niveau 140)'),
    (9934, 'Fragment de Dardondakal (niveau 160)'),
    (9935, 'Fragment de Grougalorasalar (niveau 180)'),
    (9936, 'Non'),
    (9937, 'Oui'),
    (9938, 'Oui'),
    (9939, 'Oui'),
    (9940, 'Oui'),
    (9941, 'Oui'),
    (9942, 'Oui'),
    (9943, 'Comment charger le fragment ?'),
    (9944, 'Quels sont les monstres à vaincre ?'),
    (9945, 'Montrer le fragment débordant d''âmes'),
    (9946, 'Revenir plus tard'),
    (9947, 'Comment charger le fragment ?'),
    (9948, 'Léguer le fragment'),
    (9949, 'Le laisser faire'),
    (9950, 'C''est tout ?'),
    (9951, 'Un peu dépité'),
    (9952, 'Et qu''est-ce que ça change ?'),
    (9953, 'C''est surtout mon poing qui va se refléter sur ta tête'),
    (9954, 'Continuer la discussion'),
    (9955, 'Un bouclier ?'),
    (9956, 'Tendre les mains et récupérer le Bouclier des âmes'),
    (9957, 'Montrer le Bouclier débordant d''âmes'),
    (9958, 'Revenir plus tard'),
    (9959, 'Le laisser faire'),
    (9960, 'La Dofusteuse n''est-elle pas déjà une cape connue ?'),
    (9961, 'Je crois... ?'),
    (9962, 'Continuer la discussion'),
    (9963, 'Pas vraiment...'),
    (9964, 'Oui !'),
    (9965, 'Présenter ses respects'),
    (9966, 'Non'),
    (9967, 'Non'),
    (9968, 'Non'),
    (9969, 'Non'),
    (9970, 'Non'),
    (9971, 'Continuer la discussion'),
    (9972, 'Continuer la discussion'),
    (9973, 'Continuer la discussion'),
    (9974, 'Continuer la discussion'),
    (9975, 'Continuer la discussion'),
    (9976, 'Continuer la discussion'),
    (9977, 'Continuer la discussion'),
    (9978, 'Continuer la discussion'),
    (9979, 'Continuer la discussion'),
    (9980, 'Continuer la discussion');

INSERT INTO npc_templates VALUES
    (1485, 'Jack Kitshan', 120, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 9929);

INSERT INTO quests VALUES
    (556, 'Jack a dit : « Réunifiez ! »'),
    (557, 'Imprégner le fragment d''Aerafal'),
    (558, 'Imprégner le fragment d''Ignemikhal'),
    (559, 'Imprégner le fragment d''Aguabrial'),
    (560, 'Imprégner le fragment de Terrakourial'),
    (561, 'Imprégner le fragment de Dardondakal'),
    (562, 'Imprégner le fragment de Grougalorasalar');

INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES
    (1250, 556, 0, 'Un long périple', 0, 0),
    (1257, 556, 1, 'La dernière étape', 4000000, 0),
    (1251, 557, 0, 'Redonner l''éclat au fragment', 500000, 0),
    (1252, 558, 0, 'Redonner l''éclat au fragment', 1000000, 0),
    (1253, 559, 0, 'Redonner l''éclat au fragment', 1500000, 0),
    (1254, 560, 0, 'Redonner l''éclat au fragment', 2000000, 0),
    (1255, 561, 0, 'Redonner l''éclat au fragment', 2500000, 0),
    (1256, 562, 0, 'Redonner l''éclat au fragment', 3000000, 0);

INSERT INTO quest_step_reward_items VALUES
    (1257, 0, 13094, 1),
    (1251, 0, 13087, 1),
    (1252, 0, 13088, 1),
    (1253, 0, 13089, 1),
    (1254, 0, 13090, 1),
    (1255, 0, 13091, 1),
    (1256, 0, 13092, 1);

INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES
    (3990, 1250, 0, 0, NULL, NULL, NULL, 1),
    (3991, 1250, 1, 0, NULL, NULL, NULL, 1),
    (3992, 1250, 2, 0, NULL, NULL, NULL, 1),
    (3993, 1250, 3, 0, NULL, NULL, NULL, 1),
    (3994, 1250, 4, 0, NULL, NULL, NULL, 1),
    (3995, 1250, 5, 0, NULL, NULL, NULL, 1),
    (3996, 1250, 6, 9, 1485, NULL, NULL, 1),
    (3997, 1257, 0, 0, NULL, NULL, NULL, 1),
    (4004, 1257, 1, 9, 1485, NULL, NULL, 1),
    (3998, 1251, 0, 0, NULL, NULL, NULL, 1),
    (3999, 1252, 0, 0, NULL, NULL, NULL, 1),
    (4000, 1253, 0, 0, NULL, NULL, NULL, 1),
    (4001, 1254, 0, 0, NULL, NULL, NULL, 1),
    (4002, 1255, 0, 0, NULL, NULL, NULL, 1),
    (4003, 1256, 0, 0, NULL, NULL, NULL, 1);
