-- Légende Lénalde (EMU129-222), générés par tools/generate_quest_dialogs_migration.py lenalde_legend.
-- Ne pas modifier à la main : relancer le générateur.

-- Le sage Lenald envoie d'abord sur l'île des Wabbits, et ne parle du Dark Vlad qu'ensuite.
INSERT INTO dialog_questions (id, text) VALUES
    (2560, 'Je vois à ton oeil injectlé de sang que tu tles acquittlé de ta mission ! Tu méritles de connaîtle l''histoile de notle peuple. ');
UPDATE npc_quest_greetings SET question_id = 2560
WHERE npc_template_id = 633 AND quest_id = 100 AND situation = 'VISITED';
UPDATE npc_quest_greetings SET finished_quest_id = 106
WHERE npc_template_id = 633 AND quest_id = 107 AND situation = 'AVAILABLE';

INSERT INTO dialog_questions (id, text) VALUES
    (2561, 'Les Lénalds étaient jadlis les plotecteurs d''un Dofus. Jalousés par les Pandawas de Feudala, ceux-ci complotèrent avec ces infâmes Wabbits ! Et nous, les Lénalds, fûmes chassés de notle île... Mais la vélité est ailleuls... Lends-toi sur l''île des Wabbits, et tu saulas !'),
    (2562, 'Palmi les Dofus se cachent des faux... Les authentiques Dofus sont pondus pal des dlagons. Il faut vraiment êtle naïf pour penser qu''une Cawotle pond des oeufs ! Le Dofus Cawotle est une Cawotle enchantée par le Wa en personne, ce qui lui confèle tout de même des pouvoils puissants...'),
    (2563, 'Hé oui ! Les Dofus étaient naguèle galdés par des dlagons... Mais l''Histoire s''est chalgée de les dispelser aux quatle coins du Monde. Ils sont désolmais aux mains de créatules sans foi ni loi, folles et destluctlices... Jadis les Dofus étaient polteuls d''une aula d''halmonie sul le monde. Désolmais ce temps est lévolu...'),
    (2564, 'Je sais que l''une d''entle elles vit dans la folêt maléfique. Trouve-la, et elle te dila quel Dofus elle galde... enfin si tu ne sombles pas dans la folie ! Suis mon conseil et va te recueillir dans ton temple pour te préparer à cette aventure. 
Lolsque tu seras en face de cette créature, pose lui cette simple question : "dans les plunelles de Lazeliane se leflétait jadis une couleul... Quelle est cette couleul ?" Et polte la réponse au Sage Lénald de Feudala ! Bonne chance !'),
    (2586, 'Ta route a été longue, disciple, mais tu es sur la bonne voie : celle qui mène à la forêt maléfique...  Avant de t''y aventurer, tu devrais discuter avec notre dresseur de Dopeuls. Si tu le peux, fais toi la main sur l''une de ses bestioles: rien de tel pour améliorer tes techniques de combat ! Tu risques d''en avoir besoin une fois là-bas : on dit que cette forêt est oubliée des dieux...'),
    (2588, 'Ta route a été longue, disciple, mais tu es sur la bonne voie : celle qui mène à la forêt maléfique...  Avant de t''y aventurer, tu devrais discuter avec notre dresseur de Dopeuls. Si tu le peux, fais toi la main sur l''une de ses bestioles: rien de tel pour améliorer tes techniques de combat ! Tu risques d''en avoir besoin une fois là-bas : on dit que cette forêt est oubliée des dieux...'),
    (2589, 'Ta route a été longue, disciple, mais tu es sur la bonne voie : celle qui mène à la forêt maléfique...  Avant de t''y aventurer, tu devrais discuter avec notre dresseur de Dopeuls. Si tu le peux, fais toi la main sur l''une de ses bestioles: rien de tel pour améliorer tes techniques de combat ! Tu risques d''en avoir besoin une fois là-bas : on dit que cette forêt est oubliée des dieux...'),
    (2590, 'Ta route a été longue, disciple, mais tu es sur la bonne voie : celle qui mène à la forêt maléfique...  Avant de t''y aventurer, tu devrais discuter avec notre dresseur de Dopeuls. Si tu le peux, fais toi la main sur l''une de ses bestioles: rien de tel pour améliorer tes techniques de combat ! Tu risques d''en avoir besoin une fois là-bas : on dit que cette forêt est oubliée des dieux...'),
    (2591, 'Ta route a été longue, disciple, mais tu es sur la bonne voie : celle qui mène à la forêt maléfique...  Avant de t''y aventurer, tu devrais discuter avec notre dresseur de Dopeuls. Si tu le peux, fais toi la main sur l''une de ses bestioles: rien de tel pour améliorer tes techniques de combat ! Tu risques d''en avoir besoin une fois là-bas : on dit que cette forêt est oubliée des dieux...'),
    (2592, 'Ta route a été longue, disciple, mais tu es sur la bonne voie : celle qui mène à la forêt maléfique...  Avant de t''y aventurer, tu devrais discuter avec notre dresseur de Dopeuls. Si tu le peux, fais toi la main sur l''une de ses bestioles: rien de tel pour améliorer tes techniques de combat ! Tu risques d''en avoir besoin une fois là-bas : on dit que cette forêt est oubliée des dieux...'),
    (2593, 'Ta route a été longue, disciple, mais tu es sur la bonne voie : celle qui mène à la forêt maléfique...  Avant de t''y aventurer, tu devrais discuter avec notre dresseur de Dopeuls. Si tu le peux, fais toi la main sur l''une de ses bestioles: rien de tel pour améliorer tes techniques de combat ! Tu risques d''en avoir besoin une fois là-bas : on dit que cette forêt est oubliée des dieux...'),
    (2594, 'Ta route a été longue, disciple, mais tu es sur la bonne voie : celle qui mène à la forêt maléfique...  Avant de t''y aventurer, tu devrais discuter avec notre dresseur de Dopeuls. Si tu le peux, fais toi la main sur l''une de ses bestioles: rien de tel pour améliorer tes techniques de combat ! Tu risques d''en avoir besoin une fois là-bas : on dit que cette forêt est oubliée des dieux...'),
    (2595, 'Ta route a été longue, disciple, mais tu es sur la bonne voie : celle qui mène à la forêt maléfique...  Avant de t''y aventurer, tu devrais discuter avec notre dresseur de Dopeuls. Si tu le peux, fais toi la main sur l''une de ses bestioles: rien de tel pour améliorer tes techniques de combat ! Tu risques d''en avoir besoin une fois là-bas : on dit que cette forêt est oubliée des dieux...'),
    (2596, 'Ta route a été longue, disciple, mais tu es sur la bonne voie : celle qui mène à la forêt maléfique...  Avant de t''y aventurer, tu devrais discuter avec notre dresseur de Dopeuls. Si tu le peux, fais toi la main sur l''une de ses bestioles: rien de tel pour améliorer tes techniques de combat ! Tu risques d''en avoir besoin une fois là-bas : on dit que cette forêt est oubliée des dieux...'),
    (2597, 'Ta route a été longue, disciple, mais tu es sur la bonne voie : celle qui mène à la forêt maléfique...  Avant de t''y aventurer, tu devrais discuter avec notre dresseur de Dopeuls. Si tu le peux, fais toi la main sur l''une de ses bestioles: rien de tel pour améliorer tes techniques de combat ! Tu risques d''en avoir besoin une fois là-bas : on dit que cette forêt est oubliée des dieux...'),
    (2598, 'Ta route a été longue, disciple, mais tu es sur la bonne voie : celle qui mène à la forêt maléfique...  Avant de t''y aventurer, tu devrais discuter avec notre dresseur de Dopeuls. Si tu le peux, fais toi la main sur l''une de ses bestioles: rien de tel pour améliorer tes techniques de combat ! Tu risques d''en avoir besoin une fois là-bas : on dit que cette forêt est oubliée des dieux...'),
    (2720, 'On le dit. Ses chemins sont tortueux et les créatures qui la hantent sont peu amicales. Mais un certain Wally Elconom a réussi à en dresser la carte. Il serait utile que tu le rencontres. On le voit souvent du côté d''Amakna.'),
    (2721, 'On le dit. Ses chemins sont tortueux et les créatures qui la hantent sont peu amicales. Mais un certain Wally Elconom à réussi à en dresser la carte. Il serait utile que tu le rencontres. On le voit souvent du côté d''Amakna.'),
    (2722, 'On le dit. Ses chemins sont tortueux et les créatures qui la hantent sont peu amicales. Mais un certain Wally Elconom à réussi à en dresser la carte. Il serait utile que tu le rencontres. On le voit souvent du côté d''Amakna.'),
    (2723, 'On le dit. Ses chemins sont tortueux et les créatures qui la hantent sont peu amicales. Mais un certain Wally Elconom à réussi à en dresser la carte. Il serait utile que tu le rencontres. On le voit souvent du côté d''Amakna.'),
    (2724, 'On le dit. Ses chemins sont tortueux et les créatures qui la hantent sont peu amicales. Mais un certain Wally Elconom à réussi à en dresser la carte. Il serait utile que tu le rencontres. On le voit souvent du côté d''Amakna.'),
    (2725, 'On le dit. Ses chemins sont tortueux et les créatures qui la hantent sont peu amicales. Mais un certain Wally Elconom à réussi à en dresser la carte. Il serait utile que tu le rencontres. On le voit souvent du côté d''Amakna.'),
    (2726, 'On le dit. Ses chemins sont tortueux et les créatures qui la hantent sont peu amicales. Mais un certain Wally Elconom à réussi à en dresser la carte. Il serait utile que tu le rencontres. On le voit souvent du côté d''Amakna.'),
    (2727, 'On le dit. Ses chemins sont tortueux et les créatures qui la hantent sont peu amicales. Mais un certain Wally Elconom à réussi à en dresser la carte. Il serait utile que tu le rencontres. On le voit souvent du côté d''Amakna.'),
    (2728, 'On le dit. Ses chemins sont tortueux et les créatures qui la hantent sont peu amicales. Mais un certain Wally Elconom à réussi à en dresser la carte. Il serait utile que tu le rencontres. On le voit souvent du côté d''Amakna.'),
    (2729, 'On le dit. Ses chemins sont tortueux et les créatures qui la hantent sont peu amicales. Mais un certain Wally Elconom a réussi à en dresser la carte. Il serait utile que tu le rencontres. On le voit souvent du côté d''Amakna.'),
    (2730, 'On le dit. Ses chemins sont tortueux et les créatures qui la hantent sont peu amicales. Mais un certain Wally Elconom à réussi à en dresser la carte. Il serait utile que tu le rencontres. On le voit souvent du côté d''Amakna.'),
    (2731, 'On le dit. Ses chemins sont tortueux et les créatures qui la hantent sont peu amicales. Mais un certain Wally Elconom à réussi à en dresser la carte. Il serait utile que tu le rencontres. On le voit souvent du côté d''Amakna.'),
    (2733, 'Vous êtes bien sûr de vous pour m''aborder de cette façon. De quoi s''agit-il ?'),
    (2734, 'Une carte ? N''exagérons rien ! Disons un simple aide-mémoire... A dire vrai, je n''ai pas encore eu le temps de dessiner une carte de la forêt maléfique qui soit digne de ce nom...Ce que je désirais faire c''est un livre qui rassemble toutes les bonnes balades qu''il y a à faire là-bas. C''est un endroit idéal pour les aventuriers vous savez.'),
    (2735, 'Mettre les pieds dans un endroit pareil, moi ? Jamais ! Mais je me suis enquis de la route la plus courte auprès des autochtones. Je tiens à préciser que j''ai été très sélectif dans mes recherches : je n''ai interrogé que ceux qui disaient être revenus de la forêt ET A QUI IL MANQUAIT DES MEMBRES. 
Comme vous m''êtes presque sympathique, je vous confie cet ouvrage. Jamais eu le temps de le finir, il n''y a que cette route qui vous ménera à la clairière du Dark Vlad, de toute façon je doute qu''il y ait autre chose d''intéressant là-bas.'),
    (2745, 'Je vois, laisse-moi te laconter l''histoile du Dofus Cawotte  : Lolsque le Wa Wabbit nous a chassé de notle île, il a lépendu la lumeur qu''il détenait un Dofus, attilant ainsi de nombleux aventuliers qu''il pouvait facilement dépouiller glâce à ses glands pouvoirs. Se diveltil en s''enlichissant, voilà une activité qui lendait le Wa heuleux.'),
    (2746, 'Oui, une lumeul. Le Wa a affilmé qu''il détenait le Dofus d''une Cawotte Dlaconesque : le Dofus Cawotte. Et je plécise bien lumeul, cal nul ne pouvait décemment confilmer ou infilmer la chose. Petit à petit celtains aventuliers sont levenus d''un intletien avec le Wa en ayant vu un oeuf magique, ce qui a contlibué à rendle clédible la lumeul...poultant, il ne faut jamais êtle sûl de soi, et c''est là la molale de mon histoile.'),
    (2749, 'Je vois dans tes yeux que tu désires te rendre à la forêt maléfique, exact ?'),
    (2750, 'Tu désires te balader dans la forêt maudite ? Il faut que tu passes une petite épreuve pour cela : Bats ce dopeul et tu nous prouveras que tu es digne de t''aventurer dans la forêt maudite. Et uniquement faire un petit tour, hein, n''espère pas provoquer le Dark Vlad en duel !'),
    (2776, 'Ah je vois, si tu viens avec les recommandations d''un maître de temple, je veux bien te laisser passer. 
Mais uniquement cette fois ci !'),
    (2777, 'Si tu réussis le test et que tu obtiens assez de renseignements auprès de Wally, va parler à Lanseuft, il garde l''entrée de la forêt maudite. Dis lui que tu nous connais et il te laissera passer. Un dernier conseil : Si tu connais d''autres aventuriers, formez un groupe solide pour la forêt : ainsi te reverrais-je peut-être un jour.'),
    (2790, 'Je parie que tu veux aller dans la forêt maléfique toi !'),
    (2791, 'Serais-tu en quête de la protection ultime avant de pénétrer dans la forêt maudite ?'),
    (2792, 'Toi, tu as envie de dresser les monstres de la forêt maudite !'),
    (2793, 'Je vois dans tes yeux que tu es attiré par les trésors secrets de la forêt maudite.'),
    (2794, 'Ne dis rien ! Je sens la mort rôder prêt de toi... tu désires rentrer dans l''obscurité de la forêt interdite... n''est-ce pas ?'),
    (2795, 'Ainsi le temps est venu pour toi d''aller là où le temps s''est arrêté pour "celle dont on doit taire le nom"...'),
    (2796, 'Hmm, je ressens chez toi l''envie de fouler les terres maudites du labyrinthe, serais-tu assez fou pour envisager de soigner Dark Vlad ?'),
    (2797, 'Je sens en toi l''envie de te mesurer à Vlad ! Ou simplement d''affronter les dangers de la forêt maudite ?'),
    (2798, 'L''appel de la forêt, même maudite, t''appelle me semble-t-il...'),
    (2799, 'L''appel de la forêt, même maudite, te fait vibrer disciple.'),
    (2800, 'Ton sang bouillonne à l''idée de se répandre dans un endroit maudit...Chercherais-tu à entrer dans le labyrinthe ?');
DELETE FROM dialog_question_answers WHERE question_id IN (243, 2560, 2561, 2562, 2563, 2564, 2586, 2588, 2589, 2590, 2591, 2592, 2593, 2594, 2595, 2596, 2597, 2598, 2720, 2721, 2722, 2723, 2724, 2725, 2726, 2727, 2728, 2729, 2730, 2731, 2733, 2734, 2735, 2744, 2745, 2749, 2750, 2776, 2777, 2790, 2791, 2792, 2793, 2794, 2795, 2796, 2797, 2798, 2799, 2800);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (243, 0, 2408),
    (243, 1, 196),
    (243, 2, 195),
    (243, 3, 566),
    (2560, 0, 2197),
    (2561, 0, 2203),
    (2562, 0, 2198),
    (2563, 0, 2199),
    (2564, 0, 2200),
    (2586, 0, 2329),
    (2588, 0, 2331),
    (2589, 0, 2333),
    (2590, 0, 2335),
    (2591, 0, 2337),
    (2592, 0, 2339),
    (2593, 0, 2341),
    (2594, 0, 2343),
    (2595, 0, 2345),
    (2596, 0, 2347),
    (2597, 0, 2349),
    (2598, 0, 2351),
    (2720, 0, 2330),
    (2721, 0, 2332),
    (2722, 0, 2334),
    (2723, 0, 2336),
    (2724, 0, 2338),
    (2725, 0, 2340),
    (2726, 0, 2342),
    (2727, 0, 2344),
    (2728, 0, 2346),
    (2729, 0, 2348),
    (2730, 0, 2350),
    (2731, 0, 2352),
    (2733, 0, 2355),
    (2734, 0, 2356),
    (2735, 0, 2357),
    (2744, 0, 2365),
    (2744, 1, 2366),
    (2745, 0, 2363),
    (2749, 0, 2412),
    (2750, 0, 2370),
    (2776, 0, 2393),
    (2777, 0, 2397),
    (2790, 0, 2412),
    (2791, 0, 2412),
    (2792, 0, 2412),
    (2793, 0, 2412),
    (2794, 0, 2412),
    (2795, 0, 2412),
    (2796, 0, 2412),
    (2797, 0, 2412),
    (2798, 0, 2412),
    (2799, 0, 2412),
    (2800, 0, 2412);
DELETE FROM dialog_answer_cost_items WHERE answer_id IN (2197, 2198, 2199, 2200, 2203, 2329, 2330, 2331, 2332, 2333, 2334, 2335, 2336, 2337, 2338, 2339, 2340, 2341, 2342, 2343, 2344, 2345, 2346, 2347, 2348, 2349, 2350, 2351, 2352, 2355, 2356, 2357, 2363, 2365, 2370, 2393, 2397, 2408, 2412);
DELETE FROM dialog_answer_costs WHERE answer_id IN (2197, 2198, 2199, 2200, 2203, 2329, 2330, 2331, 2332, 2333, 2334, 2335, 2336, 2337, 2338, 2339, 2340, 2341, 2342, 2343, 2344, 2345, 2346, 2347, 2348, 2349, 2350, 2351, 2352, 2355, 2356, 2357, 2363, 2365, 2370, 2393, 2397, 2408, 2412);
DELETE FROM dialog_answer_effects WHERE answer_id IN (2197, 2198, 2199, 2200, 2203, 2329, 2330, 2331, 2332, 2333, 2334, 2335, 2336, 2337, 2338, 2339, 2340, 2341, 2342, 2343, 2344, 2345, 2346, 2347, 2348, 2349, 2350, 2351, 2352, 2355, 2356, 2357, 2363, 2365, 2370, 2393, 2397, 2408, 2412);
DELETE FROM dialog_answer_rewards WHERE answer_id IN (2197, 2198, 2199, 2200, 2203, 2329, 2330, 2331, 2332, 2333, 2334, 2335, 2336, 2337, 2338, 2339, 2340, 2341, 2342, 2343, 2344, 2345, 2346, 2347, 2348, 2349, 2350, 2351, 2352, 2355, 2356, 2357, 2363, 2365, 2370, 2393, 2397, 2408, 2412);
DELETE FROM dialog_answer_quests WHERE answer_id IN (2197, 2198, 2199, 2200, 2203, 2329, 2330, 2331, 2332, 2333, 2334, 2335, 2336, 2337, 2338, 2339, 2340, 2341, 2342, 2343, 2344, 2345, 2346, 2347, 2348, 2349, 2350, 2351, 2352, 2355, 2356, 2357, 2363, 2365, 2370, 2393, 2397, 2408, 2412);
DELETE FROM dialog_answer_fights WHERE answer_id IN (2197, 2198, 2199, 2200, 2203, 2329, 2330, 2331, 2332, 2333, 2334, 2335, 2336, 2337, 2338, 2339, 2340, 2341, 2342, 2343, 2344, 2345, 2346, 2347, 2348, 2349, 2350, 2351, 2352, 2355, 2356, 2357, 2363, 2365, 2370, 2393, 2397, 2408, 2412);
DELETE FROM dialog_answer_experience WHERE answer_id IN (2197, 2198, 2199, 2200, 2203, 2329, 2330, 2331, 2332, 2333, 2334, 2335, 2336, 2337, 2338, 2339, 2340, 2341, 2342, 2343, 2344, 2345, 2346, 2347, 2348, 2349, 2350, 2351, 2352, 2355, 2356, 2357, 2363, 2365, 2370, 2393, 2397, 2408, 2412);
DELETE FROM dialog_answer_jobs WHERE answer_id IN (2197, 2198, 2199, 2200, 2203, 2329, 2330, 2331, 2332, 2333, 2334, 2335, 2336, 2337, 2338, 2339, 2340, 2341, 2342, 2343, 2344, 2345, 2346, 2347, 2348, 2349, 2350, 2351, 2352, 2355, 2356, 2357, 2363, 2365, 2370, 2393, 2397, 2408, 2412);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (2197, 0, 'ASK_QUESTION', 2561, NULL, NULL),
    (2198, 0, 'ASK_QUESTION', 2563, NULL, NULL),
    (2199, 0, 'ASK_QUESTION', 2564, NULL, NULL),
    (2200, 0, 'CLOSE', NULL, NULL, NULL),
    (2203, 0, 'CLOSE', NULL, NULL, NULL),
    (2329, 0, 'ASK_QUESTION', 2720, NULL, NULL),
    (2330, 0, 'CLOSE', NULL, NULL, NULL),
    (2331, 0, 'ASK_QUESTION', 2721, NULL, NULL),
    (2332, 0, 'CLOSE', NULL, NULL, NULL),
    (2333, 0, 'ASK_QUESTION', 2722, NULL, NULL),
    (2334, 0, 'CLOSE', NULL, NULL, NULL),
    (2335, 0, 'ASK_QUESTION', 2723, NULL, NULL),
    (2336, 0, 'CLOSE', NULL, NULL, NULL),
    (2337, 0, 'ASK_QUESTION', 2724, NULL, NULL),
    (2338, 0, 'CLOSE', NULL, NULL, NULL),
    (2339, 0, 'ASK_QUESTION', 2725, NULL, NULL),
    (2340, 0, 'CLOSE', NULL, NULL, NULL),
    (2341, 0, 'ASK_QUESTION', 2726, NULL, NULL),
    (2342, 0, 'CLOSE', NULL, NULL, NULL),
    (2343, 0, 'ASK_QUESTION', 2727, NULL, NULL),
    (2344, 0, 'CLOSE', NULL, NULL, NULL),
    (2345, 0, 'ASK_QUESTION', 2728, NULL, NULL),
    (2346, 0, 'CLOSE', NULL, NULL, NULL),
    (2347, 0, 'ASK_QUESTION', 2729, NULL, NULL),
    (2348, 0, 'CLOSE', NULL, NULL, NULL),
    (2349, 0, 'ASK_QUESTION', 2730, NULL, NULL),
    (2350, 0, 'CLOSE', NULL, NULL, NULL),
    (2351, 0, 'ASK_QUESTION', 2731, NULL, NULL),
    (2352, 0, 'CLOSE', NULL, NULL, NULL),
    (2355, 0, 'ASK_QUESTION', 2734, NULL, NULL),
    (2356, 0, 'ASK_QUESTION', 2735, NULL, NULL),
    (2357, 0, 'CLOSE', NULL, NULL, NULL),
    (2363, 0, 'ASK_QUESTION', 2746, NULL, NULL),
    (2365, 0, 'ASK_QUESTION', 2745, NULL, NULL),
    (2370, 0, 'ASK_QUESTION', 2777, NULL, NULL),
    (2393, 0, 'TELEPORT', NULL, 624, 175),
    (2397, 0, 'CLOSE', NULL, NULL, NULL),
    (2408, 0, 'ASK_QUESTION', 2776, NULL, NULL),
    (2412, 0, 'ASK_QUESTION', 2750, NULL, NULL);
INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity, kamas) VALUES
    (2357, 0, 7179, 1, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES
    (2203, 0, 'START_QUEST', 106, NULL),
    (2393, 0, 'START_QUEST', 107, NULL),
    (2357, 1, 'COMPLETE_OBJECTIVE', NULL, 399),
    (2393, 1, 'COMPLETE_OBJECTIVE', NULL, 400);
INSERT INTO dialog_answer_fights (answer_id, position, monster_id, grade) VALUES
    (2397, 0, 505, 1);
DELETE FROM dialog_answer_conditions WHERE answer_id IN (2203, 2408);
INSERT INTO dialog_answer_conditions (answer_id, expression) VALUES
    (2203, 'Qa!106'),
    (2408, 'Qa=106&Qo=398&Qo=399');
DELETE FROM npc_quest_greetings WHERE npc_template_id IN (37, 38, 40, 41, 42, 43, 45, 46, 47, 79, 384, 433, 434, 435, 436, 437, 438, 439, 440, 441, 442, 443, 447, 633, 640, 644, 672);
DELETE FROM npc_quest_greetings WHERE quest_id IN (106);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id, step_id, breed_id, min_level, item_template_id, map_id, finished_quest_id, expression) VALUES
    (37, 0, 106, 'VISITED', 2591, 188, 5, NULL, NULL, NULL, NULL, NULL),
    (37, 1, 106, 'ONGOING', 2591, 188, 5, NULL, NULL, NULL, NULL, NULL),
    (38, 0, 106, 'VISITED', 2594, 188, 8, NULL, NULL, NULL, NULL, NULL),
    (38, 1, 106, 'ONGOING', 2594, 188, 8, NULL, NULL, NULL, NULL, NULL),
    (40, 0, 106, 'VISITED', 2592, 188, 6, NULL, NULL, NULL, NULL, NULL),
    (40, 1, 106, 'ONGOING', 2592, 188, 6, NULL, NULL, NULL, NULL, NULL),
    (41, 0, 106, 'VISITED', 2589, 188, 3, NULL, NULL, NULL, NULL, NULL),
    (41, 1, 106, 'ONGOING', 2589, 188, 3, NULL, NULL, NULL, NULL, NULL),
    (41, 2, 283, 'ONGOING', 6569, 501, NULL, NULL, NULL, NULL, NULL, 'Qo=1108&Qo!1109'),
    (42, 0, 106, 'VISITED', 2588, 188, 2, NULL, NULL, NULL, NULL, NULL),
    (42, 1, 106, 'ONGOING', 2588, 188, 2, NULL, NULL, NULL, NULL, NULL),
    (43, 0, 106, 'VISITED', 2596, 188, 10, NULL, NULL, NULL, NULL, NULL),
    (43, 1, 106, 'ONGOING', 2596, 188, 10, NULL, NULL, NULL, NULL, NULL),
    (45, 0, 106, 'VISITED', 2590, 188, 4, NULL, NULL, NULL, NULL, NULL),
    (45, 1, 106, 'ONGOING', 2590, 188, 4, NULL, NULL, NULL, NULL, NULL),
    (45, 2, 263, 'ONGOING', 4391, 473, NULL, NULL, NULL, NULL, NULL, NULL),
    (45, 3, 263, 'ONGOING', 4392, 474, NULL, NULL, NULL, NULL, NULL, NULL),
    (45, 4, 263, 'ONGOING', 4392, 922, NULL, NULL, NULL, NULL, NULL, NULL),
    (45, 5, 263, 'ONGOING', 4393, 923, NULL, NULL, NULL, NULL, NULL, NULL),
    (46, 0, 106, 'VISITED', 2593, 188, 7, NULL, NULL, NULL, NULL, NULL),
    (46, 1, 106, 'ONGOING', 2593, 188, 7, NULL, NULL, NULL, NULL, NULL),
    (47, 0, 106, 'VISITED', 2595, 188, 9, NULL, NULL, NULL, NULL, NULL),
    (47, 1, 106, 'ONGOING', 2595, 188, 9, NULL, NULL, NULL, NULL, NULL),
    (79, 0, 106, 'VISITED', 2586, 188, 1, NULL, NULL, NULL, NULL, NULL),
    (79, 1, 106, 'ONGOING', 2586, 188, 1, NULL, NULL, NULL, NULL, NULL),
    (384, 0, 106, 'VISITED', 2597, 188, 11, NULL, NULL, NULL, NULL, NULL),
    (384, 1, 106, 'ONGOING', 2597, 188, 11, NULL, NULL, NULL, NULL, NULL),
    (433, 0, 106, 'ONGOING', 2791, 188, NULL, NULL, NULL, NULL, NULL, 'Qo=386&Qo!398'),
    (433, 1, 469, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 469, NULL),
    (433, 2, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (433, 3, 469, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (434, 0, 106, 'ONGOING', 2797, 188, NULL, NULL, NULL, NULL, NULL, 'Qo=393&Qo!398'),
    (434, 1, 460, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 460, NULL),
    (434, 2, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (434, 3, 460, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (435, 0, 106, 'ONGOING', 2796, 188, NULL, NULL, NULL, NULL, NULL, 'Qo=392&Qo!398'),
    (435, 1, 462, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 462, NULL),
    (435, 2, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (435, 3, 462, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (436, 0, 106, 'ONGOING', 2792, 188, NULL, NULL, NULL, NULL, NULL, 'Qo=387&Qo!398'),
    (436, 1, 461, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 461, NULL),
    (436, 2, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (436, 3, 461, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (437, 0, 106, 'ONGOING', 2795, 188, NULL, NULL, NULL, NULL, NULL, 'Qo=390&Qo!398'),
    (437, 1, 468, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 468, NULL),
    (437, 2, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (437, 3, 468, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (438, 0, 106, 'ONGOING', 2790, 188, NULL, NULL, NULL, NULL, NULL, 'Qo=391&Qo!398'),
    (438, 1, 459, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 459, NULL),
    (438, 2, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (438, 3, 459, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (439, 0, 106, 'ONGOING', 2798, 188, NULL, NULL, NULL, NULL, NULL, 'Qo=394&Qo!398'),
    (439, 1, 458, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 458, NULL),
    (439, 2, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (439, 3, 458, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (440, 0, 106, 'ONGOING', 2793, 188, NULL, NULL, NULL, NULL, NULL, 'Qo=388&Qo!398'),
    (440, 1, 464, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 464, NULL),
    (440, 2, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (440, 3, 464, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (441, 0, 106, 'ONGOING', 2794, 188, NULL, NULL, NULL, NULL, NULL, 'Qo=389&Qo!398'),
    (441, 1, 467, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 467, NULL),
    (441, 2, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (441, 3, 467, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (442, 0, 106, 'ONGOING', 2799, 188, NULL, NULL, NULL, NULL, NULL, 'Qo=395&Qo!398'),
    (442, 1, 465, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 465, NULL),
    (442, 2, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (442, 3, 465, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (443, 0, 106, 'ONGOING', 2800, 188, NULL, NULL, NULL, NULL, NULL, 'Qo=396&Qo!398'),
    (443, 1, 463, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 463, NULL),
    (443, 2, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (443, 3, 463, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (447, 0, 106, 'ONGOING', 2733, 188, NULL, NULL, NULL, NULL, NULL, 'Qo!399'),
    (447, 1, 26, 'ONGOING', 1839, 74, NULL, NULL, NULL, NULL, NULL, NULL),
    (447, 2, 26, 'ONGOING', 1839, 80, NULL, NULL, NULL, NULL, NULL, NULL),
    (447, 3, 26, 'ONGOING', 1839, 81, NULL, NULL, NULL, NULL, NULL, NULL),
    (447, 4, 26, 'ONGOING', 1839, 163, NULL, NULL, NULL, NULL, NULL, NULL),
    (447, 5, 26, 'ONGOING', 1839, 164, NULL, NULL, NULL, NULL, NULL, NULL),
    (447, 6, 26, 'ONGOING', 1839, 211, NULL, NULL, NULL, NULL, NULL, NULL),
    (447, 7, 26, 'AVAILABLE', 1838, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (447, 8, 26, 'FINISHED', 2829, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (633, 0, 100, 'VISITED', 2560, NULL, NULL, NULL, NULL, NULL, 100, NULL),
    (633, 1, 107, 'VISITED', 2574, NULL, NULL, NULL, NULL, NULL, 107, NULL),
    (633, 2, 108, 'ONGOING', 2702, 194, NULL, NULL, NULL, NULL, NULL, 'PO!7060'),
    (633, 3, 108, 'VISITED', 2702, 193, NULL, NULL, NULL, NULL, NULL, NULL),
    (633, 4, 108, 'VISITED', 2702, 194, NULL, NULL, NULL, NULL, NULL, NULL),
    (633, 5, 108, 'ONGOING', 2773, 193, NULL, NULL, NULL, NULL, NULL, NULL),
    (633, 6, 108, 'ONGOING', 2704, 194, NULL, NULL, NULL, NULL, NULL, NULL),
    (633, 7, 107, 'ONGOING', 2573, 176, NULL, NULL, NULL, NULL, NULL, NULL),
    (633, 8, 106, 'ONGOING', 2561, 175, NULL, NULL, NULL, NULL, NULL, NULL),
    (633, 9, 106, 'ONGOING', 2561, 188, NULL, NULL, NULL, NULL, NULL, NULL),
    (633, 10, 107, 'AVAILABLE', 2571, NULL, NULL, NULL, NULL, NULL, 106, NULL),
    (633, 11, 106, 'AVAILABLE', 2560, NULL, NULL, NULL, NULL, NULL, 100, NULL),
    (633, 12, 107, 'FINISHED', 2773, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (633, 13, 97, 'VISITED', 2540, 160, NULL, NULL, NULL, NULL, NULL, NULL),
    (633, 14, 97, 'ONGOING', 2542, 160, NULL, NULL, NULL, NULL, NULL, NULL),
    (640, 0, 106, 'VISITED', 2562, 175, NULL, NULL, NULL, NULL, NULL, NULL),
    (640, 1, 106, 'VISITED', 2562, 188, NULL, NULL, NULL, NULL, NULL, NULL),
    (640, 2, 106, 'ONGOING', 2562, 175, NULL, NULL, NULL, NULL, NULL, NULL),
    (640, 3, 106, 'ONGOING', 2562, 188, NULL, NULL, NULL, NULL, NULL, NULL),
    (644, 0, 106, 'VISITED', 2598, 188, 12, NULL, NULL, NULL, NULL, NULL),
    (644, 1, 106, 'ONGOING', 2598, 188, 12, NULL, NULL, NULL, NULL, NULL),
    (672, 0, 106, 'ONGOING', 2749, 188, NULL, NULL, NULL, NULL, NULL, 'Qo=397&Qo!398'),
    (672, 1, 466, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 466, NULL),
    (672, 2, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (672, 3, 466, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL);
UPDATE quest_objectives SET type = 4 WHERE id = 363;
UPDATE quest_objectives SET type = 1, npc_template_id = 79, breed_id = 1 WHERE id = 386;
UPDATE quest_objectives SET type = 1, npc_template_id = 42, breed_id = 2 WHERE id = 387;
UPDATE quest_objectives SET type = 1, npc_template_id = 41, breed_id = 3 WHERE id = 388;
UPDATE quest_objectives SET type = 1, npc_template_id = 45, breed_id = 4 WHERE id = 389;
UPDATE quest_objectives SET type = 1, npc_template_id = 37, breed_id = 5 WHERE id = 390;
UPDATE quest_objectives SET type = 1, npc_template_id = 40, breed_id = 6 WHERE id = 391;
UPDATE quest_objectives SET type = 1, npc_template_id = 46, breed_id = 7 WHERE id = 392;
UPDATE quest_objectives SET type = 1, npc_template_id = 38, breed_id = 8 WHERE id = 393;
UPDATE quest_objectives SET type = 1, npc_template_id = 47, breed_id = 9 WHERE id = 394;
UPDATE quest_objectives SET type = 1, npc_template_id = 43, breed_id = 10 WHERE id = 395;
UPDATE quest_objectives SET type = 1, npc_template_id = 384, breed_id = 11 WHERE id = 396;
UPDATE quest_objectives SET type = 1, npc_template_id = 644, breed_id = 12 WHERE id = 397;
UPDATE quest_objectives SET type = 6, monster_id = 505, quantity = 1 WHERE id = 398;
UPDATE quest_objectives SET type = 0 WHERE id = 399;
UPDATE quest_objectives SET type = 0 WHERE id = 400;
DELETE FROM quest_objective_maps WHERE objective_id IN (363);
INSERT INTO quest_objective_maps (objective_id, map_id) VALUES
    (363, 818);
