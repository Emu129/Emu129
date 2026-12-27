-- Ordres de Bonta et de Brâkmar, et leurs apprentissages (EMU129-193), générés par tools/generate_quest_dialogs_migration.py orders.
-- Ne pas modifier à la main : relancer le générateur.

-- Place dans un ordre que donne la fin d'une quête, telle que le client la numérote.
CREATE TABLE quest_specializations (
    quest_id          INTEGER NOT NULL PRIMARY KEY REFERENCES quests (id),
    specialization_id INTEGER NOT NULL UNIQUE CHECK (specialization_id BETWEEN 1 AND 40)
);
-- Réponses par lesquelles on quitte son ordre.
CREATE TABLE dialog_answer_order_exits (
    answer_id INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id)
);

INSERT INTO dialog_questions (id, text) VALUES
    (1187, 'Le Coeur Vaillant regroupe les plus valeureux guerriers de Bonta. Bravoure, courage et détermination sont nécessaires pour y entrer. 
Notre devise pourrait être : ''Frappons vite et fort, le Mal ne se relèvera pas'''),
    (1188, 'L''Oeil Attentif est chargé au sein de Bonta des missions nécessitant délicatesse et discrétion. Certains disent que nous faisons de l''espionnage ou du sabotage, mais personnellement je préfère parler de prise d''informations et de nettoyage à grande échelle...'),
    (1189, 'L''Ordre de l''Esprit Salvateur est celui qui maîtrise le mieux les arcanes de la magie et de la guérison. 
Nous sommes voués au bien des autres, et à la protection de la cité contre les attaques démoniaques des adeptes d''Hécate de Brâkmar.'),
    (1190, 'Les Ordres sont des groupes armés, chargés de faire respecter l''honneur et l''équité au sein de notre monde. 
Les trois grands Ordres de Bonta sont l''Oeil Attentif, l''Esprit Salvateur et le Coeur Vaillant. 
Bien évidemment, chacun d''entre eux a ses us et coutumes, ses propres méthodes pour arriver à mener sa tâche à bien. 
Il me faudrait des heures pour vous expliquer toutes les subtilités des trois Ordres.'),
    (1191, 'Voyons voir... Oui, tu sembles avoir commencé la formation de ce brave Amayiro. 
Il est peut-être temps pour toi de choisir un ordre et de te spécialiser au mieux pour servir les intérêts de Bonta ! 
 
Je suis moi-même le maître de l''ordre du Coeur Vaillant, pour te renseigner sur un autre ordre, je te conseille de visiter les autres étages de la tour...'),
    (1192, 'Il me semble que tu n''es pas encore prêt à rejoindre nos rangs.  
Il te faut déjà suivre une formation. Va voir Amayiro, à la caserne de la milice. Il t''expliquera la marche à suivre.'),
    (1198, 'Très bien, tu as donc déjà retenu ma première leçon : bien réfléchir aux différents choix avant de prendre une décision définitive. 
Reviens dès que tu seras sûr de toi.'),
    (1199, 'Bien, tu souhaites donc continuer sous ma tutelle, au sein de l''Ordre du Coeur Vaillant. Choix judicieux que tu ne devrais pas regretter. 
Toutefois, pour valider ton adhésion, il te faudra retrouver le greffier de l''Ordre. Depuis que son chat de compagnie l''a quitté, il écume les tavernes. Ramène-le ici et nous confirmerons ta demande.'),
    (1200, 'Bien, tu souhaites donc continuer sous ma tutelle, au sein de l''Ordre de l''Oeil Attentif. Choix judicieux que tu ne devrais pas regretter. 
Toutefois, pour valider ton adhésion, il te faudra retrouver le greffier de l''Ordre de l''Oeil Attentif. Depuis que  sa souris de compagnie l''a quitté, il écume les tavernes. Ramène-le ici et nous confirmerons ta demande.'),
    (1201, 'Bien, tu souhaites donc continuer sous ma tutelle, au sein de l''Ordre de l''Esprit Salvateur. Choix judicieux que tu ne devrais pas regretter. 
Toutefois, pour valider ton adhésion, il te faudra retrouver la greffière de l''Esprit Salvateur. Depuis que ses deux frères ont des états d''âme, elle écume les tavernes pour les retrouver. Ramène-la ici et nous confirmerons ta demande.'),
    (1202, 'Tu as donc tous les éléments pour rejoindre l''Ordre de l''Esprit Salvateur. 
Es-tu toujours sûr de ton choix ?'),
    (1203, 'Tu as donc tous les éléments pour rejoindre l''Ordre de l''Oeil Attentif. 
Es-tu toujours sûr de ton choix ?'),
    (1204, 'Tu as donc tous les éléments pour rejoindre l''Ordre du Coeur Vaillant. 
Es-tu toujours sûr de ton choix ?'),
    (1205, 'Vous venez de la part de Jerhyn ? 
Je n''ai ni la force ni le courage de vous accompagner. 
Mais prenez ce badge, Jerhyn l''utilisera pour ratifier votre adhésion.'),
    (1207, 'Moi ? Vous suivre ? Désolé, je ne peux pas... Tout ceci est trop récent.... 
Mais prenez mon badge, cela devrait suffire !'),
    (1209, 'C''est Elviana qui vous envoie ? Je vous aurais bien suivi, mais je dois retrouver mes deux frères, Aigurraf et Tabach. Ils seraient capables de toutes les folies, au vu de leur détresse. 
Vous avez l''air d''être quelqu''un de confiance. Je vous laisse mon badge, montrez-le à Elviana.'),
    (1210, 'Que fais-tu ici, esclave du bien ? 
Prends garde que le Chaos ne te détruise !'),
    (1211, 'Tu me sembles encore hésiter entre la facilité et la déchéance du bien et la gloire du mal. 
Si le choix est difficile, va voir Oto Mutsam, il t''aidera à te décider.'),
    (1213, 'Salutations #1, je ne t''ai pas vu arriver, je vois que tu as amélioré ta force depuis notre dernière rencontre ! 
Que puis-je faire pour toi ?'),
    (1214, 'Tu es désormais prêt à rejoindre nos lignes. 
Quel Ordre souhaites tu intégrer ? 
Les Guerriers de l''Ordre du Coeur Saignant, les Soigneurs de l''Ordre de l''Esprit Malsain ou encore l''Ordre de l''Oeil Putride ? 
Attention, ce choix est important, il ne te sera pas permis d''en changer par la suite ! 
'),
    (1215, 'Pour rejoindre notre Ordre, montre nous un minimum ta valeur en rapportant 1 oeil de Corbac.'),
    (1216, 'Pour rejoindre notre Ordre, montre nous un minimum ta valeur en rapportant 1 Os de Chafer'),
    (1217, 'Pour rejoindre notre Ordre, montre nous un minimum ta valeur en rapportant 1 Poil de Barbe de Bwork Mage.'),
    (1218, 'Merci, et bienvenue à toi, frère !'),
    (1219, 'Merci, et bienvenue à toi, frère !'),
    (1220, 'Merci, et bienvenue à toi, frère !'),
    (2833, 'Pour quitter notre ordre il te faudra faire don d''une guildalogemme à la cité.'),
    (2834, 'La nuit dernière, des Brâkmariens ont brûlé plusieurs entrepôts de nourriture destinés à l''alimentation des dragodindes de la milice. Comme les réserves s''épuisent rapidement, il faut trouver un moyen de faire pousser les céréales plus vite. Merlan l''Enchaîneur, à l''atelier des alchimistes, pourra peut-être l''aider. 
 
Je compte sur toi !'),
    (2835, 'Voyons voir... Oui, tu sembles avoir commencé la formation de ce brave Amayiro. 
Il est peut-être temps pour toi de choisir un ordre et de te spécialiser au mieux pour servir les intérêts de Bonta ! 
 
Je suis moi-même le maître de l''ordre de l''Oeil Attentif, pour te renseigner sur un autre ordre, je te conseille de visiter les autres étages de la tour...'),
    (2836, 'Salutations #1, je ne t''ai pas vu arriver, je vois que tu as amélioré ta discrétion depuis notre dernière rencontre ! 
Que puis-je faire pour toi ?'),
    (2838, 'Alors comme ça tu veux devenir espion ? Ca tombe bien, j''ai une mission pour toi. 
Tu es sans doute au courant que des Brâkmariens ont incendié les entrepôts de nourriture des dragodindes de la milice. Du coup, tu te demandes pourquoi ils ont fait ça, n''est-ce pas ? Et bien voilà pour toi l''occasion de le savoir. 
Tu vas immédiatement te rendre à la Tour de Brâkmar et trouver des indices sur ce que les Brâkmariens manigancent. Tu profiteras d''être dans la cité ennemie pour rendre visite à Fidji Merline et lui remettre ceci, elle comprendra. Lorsqu''elle aura pris connaissance du contenu de cette lettre, suis ses instructions à la lettre, je compte sur toi.'),
    (2839, 'Salutations #1, tu resplendis tel un phoenix jeune disciple. 
Que puis-je faire pour toi ?'),
    (2840, 'Voyons voir... Oui, tu sembles avoir commencé la formation de ce brave Amayiro. 
Il est peut-être temps pour toi de choisir un ordre et de te spécialiser au mieux pour servir les intérêts de Bonta ! 
 
Je suis moi-même le maître de l''Ordre de l''Esprit Salvateur, pour te renseigner sur un autre ordre, je te conseille de visiter les autres étages de la tour...'),
    (2841, 'Un membre de l''Ordre de l''Oeil Attentif nous a rapporté les dépouilles de trois renégats bontariens. Nous avons besoin de les interroger mais les méthodes classiques de résurrection ne fonctionnent pas. 
Tu vas aller me chercher un ouvrage intitulé "La bénédiction d''Erazal" à la bibliothèque.'),
    (2862, 'Tu es désormais prêt à rejoindre nos lignes. 
Quel Ordre souhaites tu intégrer ? 
Les Guerriers de l''Ordre du Coeur Saignant, les Soigneurs de l''Ordre de l''Esprit Malsain ou encore l''Ordre de l''Oeil Putride ? 
Attention, ce choix est important, il ne te sera pas permis d''en changer par la suite !'),
    (2863, 'Tu es désormais prêt à rejoindre nos lignes. 
Quel Ordre souhaites tu intégrer ? 
Les Guerriers de l''Ordre du Coeur Saignant, les Soigneurs de l''Ordre de l''Esprit Malsain ou encore l''Ordre de l''Oeil Putride ? 
Attention, ce choix est important, il ne te sera pas permis d''en changer par la suite !'),
    (2864, 'Salutations #1, ton aura maléfique grossit de jour en jour, je suis fier de toi ! 
Que puis-je faire pour toi ?'),
    (2865, 'J''avais envoyé des Brâkmariens saigner les dragodindes de la milice de Bonta et voler leur stock de nourriture, mais ces idiots ont été apeurés par les nombreux gardes postés devant les enclos et comme ils étaient sur le point de se faire prendre, ils n''ont rien trouvé de plus intelligent à faire que de brûler les entrepôts de nourriture pour couvrir leur fuite. Par conséquent, les Bontariens disposent toujours de leurs dragodindes et les entrepôts de nourriture de Brâkmar n''ont pas été ravitaillés. 
 
Tu vas aller à Astrub et trouver Raymond Santho, un marchand en relation avec Bonta. Tu dois le gagner à notre cause quelque soit les moyens employés.'),
    (2866, 'Tu arrives à temps pour m''aider. Des miliciens ont capturé une âme et nous devons l''interroger. Comme il va être difficile de la forcer à parler, nous devons d''abord lui redonner son corps. Le souci est que pour une raison inconnue, la méthode de résurrection classique ne fonctionne pas. Si tu parviens à ressusciter l''âme en question, tu intègreras les rangs de mes apprentis.'),
    (2912, 'Que me vaut ta visite fidèle Ecuyer ? 
Ne devrais-tu pas t''entraîner avec la milice à cette heure-ci ?'),
    (2913, 'Je n''aime pas la manière dont Brâkmar agit ces derniers temps. Nous sommes beaucoup trop passifs, il faudrait les attaquer et les anéantir une bonne fois pour toutes... 
Tu voulais me dire quelque chose ?'),
    (2916, 'Tu es peut-être au courant que nous avons capturé et interrogé des renégats bontariens. Ces gredins ont dévoilé à nos ennemis l''existence de deux statuettes symbolisant les biens et les maux de l''humanité. Maimane aurait offert ces statuettes à Sumens et à présent Brâkmar cherche à les récupérer. 
A l''heure actuelle, nous savons que ces statuettes sont liées d''une manière ou d''une autre à la famille Terra. Setag, le maître de classe des Enutrofs, sait sans doute quelque chose à ce sujet c''est pourquoi tu dois aller le voir.'),
    (2917, 'J''espère que tu m''apportes de bonnes nouvelles jeune espion #1 ! 
Que puis-je pour toi ?'),
    (2918, 'Bonjour, tes parties de chasse sont-elles fructueuses?'),
    (2921, 'J''ai une mauvaise nouvelle : des Bontariens se sont ralliés à Brâkmar. Je n''ai aucun chasseur de renégats sous la main donc si tu souhaites intégrer leurs rangs, ramène-moi la dépouille des renégats bontariens. J''ignore où ils se trouvent exactement mais notre espion Bishom Pot en saura peut-être plus à leur sujet.'),
    (2922, 'Que me vaut la visite d''un de mes apprentis ?'),
    (2923, 'Salutations jeune adepte. Voir ta mine resplendissante me réchauffe le cœur. 
Comment puis-je t''aider ?'),
    (4756, 'C''est Merlan qui vous envoie ? Alors je vais vous expliquer comment procéder. J''ai déjà préparé le terrain, il ne manque que des paysans, des alchimistes, la potion et le sortilège. 
Les paysans se placent sur les marques blanches. Il faut que ces paysans soient capables de cultiver l''avoine sinon ils risquent de tout faire rater. Les alchimistes se placent sur les marques noires et pour être certain qu''ils font l''affaire, ils doivent être capables d''utiliser des orchidées freyesques dans leurs potions. Si vous êtes vous-même paysan ou alchimiste, vous pouvez vous mettre sur l''une des marques blanches ou noires. Dans le cas contraire, vous attendez que les paysans et les alchimistes soient placés et vous me prévenez pour que nous puissions commencer.'),
    (5552, 'Salutations. As-tu trouvé un moyen d''accélérer la croissance des céréales ?'),
    (5553, 'Alors tu n''as rien à faire ici ! Cesse de bailler aux corneilles et trouve rapidement une solution.'),
    (5554, 'C''est une bonne nouvelle que tu m''apportes là. Grâce à la croissance accélérée des céréales, nous n''aurons plus de problème de nourriture pour les dragodindes. Nous pourrons sûrement faire la même chose avec les autres céréales pour nourrir les troupes. 
Te voilà donc Ecuyer.'),
    (5555, 'Je suis très occupé. Si on me dérange sans arrêt comment voulez-vous que je réussisse ma potion d''invincibilité ?'),
    (5556, 'Bon, d''accord, je veux bien t''aider. 
Il existe effectivement un sort de Transgénèse mais pour le préparer j''ai besoin de temps, d''ingrédients et surtout de ne pas être dérangé toutes les trente secondes. 
Alors il me faut 40 Graines de Pandouille, 20 Graines de Pavot, 20 Poudres de perlinpainpain, 10 Bourgeons de Fourbasse et 2 Liquides vampiresques..'),
    (5557, 'Maintenant il faut que je trouve où j''ai rangé la formule...
Alors c''est très simple : vous mettez une goutte de cette potion sur chaque graine, vous les planter et lorsque vous avez terminé, vous lisez à voix haute le texte écrit sur ce parchemin. Vous savez lire, n''est-ce pas ?
Ce sort ne fonctionne que sur l''avoine donc il faut trouver un champ où l''utiliser. Il est important de bien faire les choses c''est pourquoi l''aide de plusieurs paysans et alchimistes est nécessaire. J''ai envoyé quelqu''un préparer un champ pour vous, je vais indiquer où sur votre carte pour que vous ne perdiez pas de temps à le chercher.'),
    (5558, 'Donc je résume : j''envoie deux tofus dans l''atelier d''alchimie pendant que Merlan a le dos tourné. Le premier tofu mange les graines de pavot et le deuxième dépose les graines de scorbute. Si je suis repérée j''invoque un craqueleur et je cours. Le résultat sera l''empoisonnement de l''alimentation de Bonta. J''ai tout bon ?'),
    (5559, 'As-tu découvert ce que les Brâkmariens ont derrière la tête ?'),
    (5560, 'N''as-tu rien de mieux à faire que venir me raconter des sottises ?'),
    (5561, 'Ce que tu m''annonces là est gravissime. Coure à l''atelier des alchimistes et explique la situation à Merlan. Prions Silvosse qu''il ne soit pas trop tard.'),
    (5562, 'Ah ben c''est trop tard. Un milicien vient de partir avec la potion et la formule. Pour une fois que j''avais réussi du premier coup... Mais si vous vous dépêchez vous pourrez le rattraper. Montrez-moi votre carte, je vais vous indiquer où je l''ai envoyé.'),
    (5563, 'Bonjour, grâce à moi Bonta ne va plus connaître la famine. Je me demande d''ailleurs si je ne devrai pas ajouter de la viande de trooll et des moumoules frites aux pains d''avoine pour en faire un menu riche en calories.'),
    (5564, 'Je viens juste d''arriver, je n''ai pas encore jeté le sortilège. Si la potion est contaminée, je préfère vous la confier. Prenez-la.'),
    (5566, 'Je suis actuellement un milicien aux ordres de Bonta mais je compte me reconvertir et ouvrir une chaîne de restaurants à base de menus riches en calories. Il me reste juste à trouver des chasseurs de trooll pour la viande et des pêcheurs pour m''approvisionner en moumoules-frites.'),
    (5567, 'Alors comme ça tu es arrivé à temps pour empêcher la contamination des champs, je suis fier de toi. 
Je t''élève au rang d''Espion. Quelque chose me dit que je ne vais pas tarder à avoir du travail pour toi. 
Voilà 1000 kamas pour te récompenser de tes efforts. 
Au fait, comment ça s''est passé avec Fidji Merline ?'),
    (5569, 'Salutations. As-tu trouvé La bénédiction d''Erazal ?'),
    (5570, 'Voyons ce que nous dit cet ouvrage...
...
... ... ...
J''ai trouvé. Apparemment il existe un rituel pour forcer une âme à réintégrer son corps. Pour cela il faut 1 sang de phénix, 15 poudres de perlinpainpain et 1 amulette de Lear, obtenue sur les cadavres des abraknes et des abraknes sombres. Tu sais ce qu''il te reste à faire.'),
    (5571, 'Salutations. La décomposition des dépouilles des renégats commencent à incommoder les geôliers. As-tu apporté les ingrédients nécessaires à leur résurrection ?'),
    (5572, 'Excellent ! 
Je vais immédiatement préparer la potion, patiente un instant. 
Voilà, utilise ceci en conjonction avec l''amulette de Lear selon le rituel décrit dans La bénédiction d''Erazal puis reviens ici.'),
    (5573, 'Salutations. As-tu utilisé la potion sur les dépouilles des renégats ?'),
    (5574, 'Très bien, je suis heureux de t''accueillir dans le rang de mes apprentis. 
Le processus de résurrection forcée étant assez long, je n''ai plus besoin de toi pour l''instant. Va et veille sur tes compagnons comme notre Protectrice Jiva veille sur toi.'),
    (5575, 'Mais chut je te dis ! Ton livre se trouve ici, non, plus à droite, voilà. En silence ! Maintenant que tu l''as, ouste !'),
    (5576, 'Même si les mots sortant de ta bouche sont aussi nauséabonds que ton haleine, je t''écoute.'),
    (5577, 'Ce n''est pas en adoptant un ton mielleux et une tête de chienchien battu que tu obtiendras quoi que ce soit de moi !'),
    (5578, 'Tu oses me menacer ? Tu ferais mieux de déguerpir avant que les mercenaires d''Astrub ne s''occupent de ton cas, sale racaille.'),
    (5579, 'Comment oses-tu m''insulter ? Je ne fais pas la manche, pas comme ces gueux à la banque d''Astrub.'),
    (5580, 'Je ne peux pas trahir Mawy comme ça. C''est elle qui m''a tout appris et je lui dois énormément.'),
    (5581, 'Hmm... Je vais réfléchir à ta proposition. Peu m''importe les manières douteuses t''ayant permises de te procurer cet argent, du moment que tu payes nous pourrons peut-être faire affaire. 
En fait, je vais te donner un moyen de me convaincre. Je n''arrive pas à imposer mes marchandises à Astrub car Mawy Ingalsse vend ses céréales moins chères que les miennes. De plus, ses produits ont bien meilleure réputation à cause de sa manière de les cultiver. Je ne peux pas m''approcher de son atelier sans éveiller les soupçons, mais toi tu dois pouvoir t''y rendre et convaincre Emia Elliesol de saboter le travail. Peu m''importent les moyens employés du moment que tu obtiens des résultats satisfaisants.'),
    (5582, 'Tu crois que je n''ai que ça à faire d''écouter tes jérémiades ? Parle et dis-moi ce qui t''amène.'),
    (5583, 'Tu as réussi à le convaincre ? C''est pas trop mal. Mais pendant que tu jouais les touristes à Astrub, Bonta a trouvé un moyen d''augmenter sa production céréalière. 
Tu vas me rapporter 20 Graines de scorbute et cette fois t''as intérêt à te dépêcher, sinon je te colle une semaine d''entraînement intensif.'),
    (5584, 'Ces 20 graines de scorbute, ça vient ?'),
    (5585, 'Mouais, une tortue cul de jatte serait allée plus vite mais les autres miliciens ne sont toujours pas rentrés, t''as de la chance. Pour la peine, je t''élève au rang de Surineur. Ne rêve pas trop, je le fais uniquement pour rendre les autres jaloux, tes compétences n''ont rien à voir là-dedans.'),
    (5586, 'L''âme en question se trouve dans la prison de Brâkmar. Quand à tes recherches, la bibliothèque me semble un bon endroit pour les débuter.'),
    (5587, 'C''est quoi cette odeur ? Ta potion empeste l''urine de koalak. C''est ta nouvelle lotion anti-puces ?'),
    (5588, 'Non mais oh, tu te prends pour qui ? Un peu de respect pour tes aînés, petite crotte de bouftou. Ta mère ne t''a pas donné assez de fessées quand tu étais plus jeune mais je pourrai remédier à ça dès que j''aurai récupéré mon corps.'),
    (5589, 'Tu as l''air fatigué. As-tu ressuscité Terra Tibya ?'),
    (5590, 'C''est bien, nous allons attendre qu''elle se réincarne et tu pourras alors l''interroger. Tu rejoins à présent le rang de mes Apprentis Sombres.'),
    (5591, 'Que m''as-tu fait ? Je sens des picotements dans tout mon corps et ça fait mal. Vile petite canaille, je suis sûre que c''est à cause de ton urine. D''ailleurs tu devrais arrêter d''en boire, ça déteint sur ton haleine.'),
    (5592, 'Va donc faire un tour à Bonta et demande à Finche Aticus s''il y a du nouveau.'),
    (5593, 'Bonjour camarade Brâkmarien. Ces Bontariens vont me rendre fous avec leur idéologie utopiste.'),
    (5594, 'Comme d''autres Brâkmariens ont brûlé les entrepôts de nourriture de la ville, les Bontariens ont demandé à Merlan l''Enchaîneur d''élaborer un sortilège visant à multiplier la croissance des céréales. Pour ma part je ne m''inquiète pas car ce Merlan est un incapable mais si tu veux en avoir le coeur net, tu peux toujours aller vérifier par toi-même. Il travaille à l''atelier des alchimistes de la ville.'),
    (5595, 'C''est génial ! Alors tout ce qu''il reste à apporter pour préparer le sort de Transgénèse ce sont 20 Graines de pavot ? Je vais m''en occuper.'),
    (5596, 'C''est pas toi que j''ai envoyé à Bonta pour savoir ce qui s''y tramait ?'),
    (5597, 'Des graines de pavot ? Intéressant... Et tu dis qu''il lui en faut 20 ? Je crois que j''ai une idée : nous allons remplacer les Graines de pavot par des Graines de scorbute. Si ce Merlan est aussi nul que le prétend Finche Aticus, il n''y verra que du feu. J''ai sur moi 20 Graines de scorbute fraîchement récoltées, je vais les plonger dans du Poison cinglant et modifier leur aspect à l''aide d''une Teinture Magique Verdâtre. Va me chercher ces objets et reviens vite, il ne faut pas trop traîner.'),
    (5598, 'Voici le plan : tu vas te rendre chez ce Merlan et remplacer ses Graines de pavot par ces Graines de scorbute. Attend plutôt la nuit pour faire ça, sinon tu risques de te faire repérer et tout le plan tombera à l''eau.'),
    (5599, '*roupille*'),
    (5601, 'J''espère que tu viens m''annoncer la réussite de ta mission.'),
    (5602, 'Cet imbécile de Merlan ne va y voir que du feu. Quant à toi, te voilà à présent Espion Sombre. 
Alors, heureux ?'),
    (5603, 'Cet imbécile de Merlan ne va y voir que du feu. Quant à toi, te voilà à présent Espionne Sombre. 
Alors, heureuse ?'),
    (5604, 'C''est une bonne nouvelle que tu m''apportes là. Grâce à la croissance accélérée des céréales, nous n''aurons plus de problème de nourriture pour les dragodindes. Nous pourrons sûrement faire la même chose avec les autres céréales pour nourrir les troupes. 
Te voilà donc Ecuyère.'),
    (5606, 'Ce n''est pas que je ne veux pas t''aider, mais j''approche de la retraite et une petite contrepartie en échange de l''information serait la bienvenue.'),
    (5607, 'Oh, mais c''est de l''or pur. Merci bien. 
Tu voulais donc rencontrer un membre de la famille Terra ? C''est pas de chance pour toi. Mon vieux copain Terra Cogita a été capturé par les bworks il y a plusieurs années et depuis le temps ils ont dû s''en servir comme apéritif. Désolé, je pense pas que tu trouves quoi que ce soit d''utile là-bas.'),
    (5610, 'Ceti po que je commence à avoir des hollucinotions. Co y est, le vieux Terra Cogita il perd lo boule.'),
    (5611, 'Ebe v''lo que les bworks ils ont copturé le vieux Terra Cogita et qu''ils voulaient le faire rôtir mais que l''vieux Terra Cogita il ovait plus que lo peau sur les os et qu''il o dit aux bworks qu''il follait l''ongraisser ovont deul monger. Ceti po queul bworks ils l''ont crû et engraissé pondont des onnées. Que le vieux Terra Cogita l''est po bête dit. Il mettait les olimonts dons so borbe et les oiseaux ils venaient picorer lo nuit et qu''il grossissait po le vieux Terra Cogita. Ceti trop con un bwork.'),
    (5612, 'Piouf. D''lo bonne bibine qu''il aimerait le vieux Terra Cogita.'),
    (5613, 'Le Vieux Terra Cogita il veut bien un ti coup d''main et en donner mais il veut posser chez les Enutrofs ovont. Si jomais on se perd de vue, je t''ottendrai au temple Enutrof.'),
    (5614, 'Salutations, la famille Terra a-t-elle accepté de nous aider ?'),
    (5615, 'A t''entendre, mettre la main sur cet Enutrof n''a pas été une mince affaire. Va te reposer un peu, Chevalier de l''Espoir, je vais faire plus ample connaissance avec notre invité. 
Concernant les Brâkmariens rencontrés sur la tombe de Terra Tibya, je vais en parler à Ebru Of El, peut-être ses espions ont-ils découvert quelque chose que j''ignore.'),
    (5616, 'Les âmes des renégats ont fini par réintégrer leur corps. Tu vas pouvoir aller les interroger. Je veux savoir quelles informations ils ont dévoilées aux Brâkmariens. Jiva ne peut tolérer une telle trahison.'),
    (5617, 'Qu''est-ce qu''elle nous veut la petite milicienne ? Va faire ceci, viens par là, attends moi, repasse plus tard. Elle va bien la petite bobonne à ses maîmaîtres ?'),
    (5618, 'Qu''est-ce qu''il nous veut le petit milicien ? Va faire ceci, viens par là, attends moi, repasse plus tard. Il va bien le petit chienchien à ses maîmaîtres ?'),
    (5619, 'Hahaha. Tu crois peut-être que nous allons parler ? Nous connaissons toutes les méthodes d''interrogatoire de Bonta, et nous ne dirons rien. Va pleurer dans les jupes de ta mère.'),
    (5620, 'Salutations. Comment se passe l''interrogatoire des renégats ?'),
    (5621, 'Hmm... Je vois, ils ne me laissent pas le choix. Puisqu''ils ne veulent rien avouer, il va falloir employer les grands moyens. 
Tu vas te rendre à Astrub et convaincre l''eni Hoube de venir à Bonta. Emploie tous les moyens qu''il faut pour le persuader de venir, mais ne le violente pas.'),
    (5622, 'Pitié, je vais tout avouer mais fais-le taire je t''en supplie.'),
    (5623, 'Ca aura été rapide, tu ne trouves pas ? 
Puisque tu t''en es bien sorti je pense que tu mérites ton titre d''Adepte des Ecrits. 
Que Jiva veille sur tes pas.'),
    (5644, 'T''es super sympa alors je veux bien te rejoindre à Bonta. Tu me feras visiter car je suis jamais sorti d''Astrub. T''es trop cool, je t''ajoute à mon cercle d''amis comme ça je pourrai savoir quand tu viens ici et te parler. Par contre j''ai des trucs à faire avant alors je te rejoins directement là-bas dès que j''ai terminé.'),
    (5646, 'J''ai suivi ton parcours, Surineur. Tu progresses mais pas assez vite à mon goût. Si tu veux obtenir un poste important au sein de notre Ordre, tu vas devoir te remuer plus que ça.'),
    (5647, 'C''est bien, je vois que tu as de l''ambition. 
Nous allons mettre la main sur les statuettes symboles des biens et des maux de l''humanité. Lorsque nous y serons parvenus, le monde sombrera dans le désespoir, ce qui rendra sa conquête plus aisée. 
Comme Divad Dleifrepok a réussi à obtenir l''emplacement des statuettes, tu vas te rendre sur place pour éliminer les gardiens, t''emparer des deux statuettes et me les ramener. Toutefois tu peux y aller accompagné car plus on est de fous, plus on répand d''hémoglobine sur les murs. 
Les statuettes seraient cachées dans une vieille mine abandonnée près du temple Enutrof. Setag en a bloqué l''accès mais le système d''ouverture devrait se trouver à proximité de l''entrée. Cherche bien.'),
    (5648, 'Salutations, le mal qui t''accompagne est de plus en plus oppressant, je suis fier de toi ! 
Quelle est la raison de ta visite ?'),
    (5649, 'Le rituel de la malédiction d''Erazal a finalement porté ses fruits et Terra Tibya est ressuscitée. Tu vas aller la voir et l''interroger jusqu''à ce qu''elle t''avoue où se trouve les statuettes. Libre à toi de mener l''interrogatoire comme bon te semble.'),
    (5651, 'Ecoute-moi quand je te parle ! J''en ai maté des plus costauds et ce n''est pas parce que tu m''as enfermée ici qu''il faut te croire plus malin. 
Je suis sûre que tu es du genre petite frappe qui cache son complexe d''infériorité en insultant et maltraitant les autres.'),
    (5652, 'Je ne vois pas de quoi tu parles. Et puis ce ne sont pas des manières de s''adresser à une personne âgée. Nous n''avons pas élevé les bouftons ensemble à ce que je sache.'),
    (5653, 'Ecoute-moi quand je te parle ! Tu fais ta maline parce que je suis enfermée derrière ces barreaux mais s''ils n''étaient pas là tu prendrais une bonne raclée. 
Je suis sûre que tu as obtenue ton poste grâce à une promotion canapé, c''est ce que font toutes les gamines dans ton genre.'),
    (5654, 'Garde tes menaces pour toi. Dès que j''aurai mis la main sur une tige de kalyptus je te collerai une rouste mémorable. 
Maintenant au lieu de dire des âneries tu ferais mieux d''aller me chercher le cuistot, j''ai deux mots à lui dire au sujet de ses plats.'),
    (5655, 'Salutations, on m''a rapporté que tu avais eu quelques déboires en interrogeant Terra Tibya.'),
    (5656, 'Haha, je vois. Tu as l''esprit retors, j''aime ça. Malheureusement je n''ai plus de langue hiyeu en stock. Par contre il me reste une canne à pichon ensorcelée. Prends-la, je te la confie. Avec ça tu vas pouvoir aller chercher une langue hiyeu par toi-même. 
Si tu ne le sais pas encore, sache que seules certaines espèces de pichons ont une chance de t''en donner une. Il s''agit des pichons oranges, bleus, blanc, verts et kloune. Si tu n''en récupère pas une du premier coup, retente ta chance. Cette langue se montre parfois très coriace. 
Oh et puis quand la langue sera en ta possession, va la tremper dans un puits enchanté. Il y en a un sous les lacs enchantés, dans la région des koalaks. Pense à te munir d''une corde d''escalade pour descendre et remonter.'),
    (5657, 'Mais, qu''est-ce qui m''arrive ? Je ne contrôle plus mon corps. 
Pourquoi est-ce que je gesticule stupidement dans tous les sens de manière aussi ridicule ? Qu''est-ce qui arrive à mon chignon, pourquoi mes cheveux se dressent sur ma tête en forme d''une crête ? Mes bras ne m''obéissent plus, ils passent près de ma tête sans mon consentement. Non, c''est horrible, je danse la pektonik ! 
C''est un cauchemar, j''ai l''air plus idiote qu''une Iop écervelée croisée avec un tofu. Je ne veux pas être la risée d''Amakna et être traitée de pek. 
... 
Cof cof... ce que tu cherches... cof cof... se trouve... cof cof... dans les mines... cof cof... des craqueleurs...'),
    (5658, 'Salutations, j''espère que Terra Tibya ne te martyrise pas trop. Hahaha.'),
    (5659, 'Je constate avec plaisir que le métier commence à entrer. Je dois t''avouer que je ne m''attendais pas à ce que tu réussisses à faire parler cette vieille peau aussi facilement. Je vais prévenir Kaffra Kyper pour qu''il envoie ses hommes récupérer la statuette. Quant à toi, puisque tu as réussi un interrogatoire des plus difficiles, je te fais Adepte des Douleurs.'),
    (5660, '... 
Tu n''as pas l''impression de me déranger là ?'),
    (5661, 'Puisque tu insistes, je vais te donner une mission. Mais attention, c''est confidentiel, tu ne dois en parler à personne. 
Des renégats bontariens nous ont révélé l''existence de deux statuettes offertes à Sumens par Maimane. Elles sont les symboles des maux et des biens de l''humanité et possèdent de grands pouvoirs donc tu auras compris que nous devons mettre la main dessus avant ces stupides Bontariens. 
Tu vas aller voir Setag, le maître de classe Enutrof, et lui soutirer les vers du nez. Pense à lui apporter de quoi gagner sa coopération.'),
    (5662, 'Je vois que tu as pensé à m''apporter quelques cadeaux. Pour la peine je veux bien t''aider, de quoi parlais-tu déjà ? 
Les statuettes de Sumens, ça me dit quelque chose. J''y suis ! C''est mon vieil ami Terra Cogita qui m''en avait parlé une fois. Sa sœur, Terra Tibya, connaissait leur emplacement mais elle est morte il y a plusieurs années déjà et son frère l''a enterrée près d''un pont sur la rivière Kawaii.'),
    (5663, 'Inutile de me déranger tant que tu n''auras pas mis la main sur le gardien des statuettes.'),
    (5664, 'Laisse-moi deviner. Tu est incapable d''attraper une âme à mains nues, c''est ça ? Alors va voir Divad et explique-lui la situation. Précise lui que c''est moi qui t''envoie et que c''est urgent.'),
    (5665, 'Je suis en train de mettre au point un nouveau tour et je ne veux pas être perturbé.'),
    (5666, 'C''est donc toi qui t''occupe de ça ?
Ce dont tu as besoin pour capturer une âme récalcitrante est une Pierre d''âme adouée. Je peux t''aider à en fabriquer une mais pour cela j''ai besoin de plusieurs choses. Dans un premier temps il me faut les ingrédients, à savoir une Grande Pierre d''âme heureuse, 4 Fantômes de Chacha, 4 Sangs de Bouftou, 4 Aubergines et un Cocktail Moritov, que l''on trouve sur l''île d''Otomaï. Lorsque tu me les auras apportés, rejoins-moi dans la salle du rituel située sous la Tour de Brâkmar. Tu peux y accéder par un petit passage entre deux étagères, dans la partie sud-ouest tout en bas de la tour. Pour enchanter la pierre, j''ai besoin d''être assisté par un Osamodas connaissant le sort de Résistance Naturelle et par un Alchimiste capable de fabriquer du Sang de Phénix.'),
    (5668, 'Je ne m''attendais pas à ce que tu réussisses aussi facilement mais ce n''est pas plus mal. Puisque tu as été capable d''en capturer une, tu intègres les rangs des Chasseurs d''Âmes.'),
    (5669, 'J''ai entendu parler de ces traîtres. Ils sont partis se planquer dans une des maisons du territoire des porcos. Pour information ils sont au nombre de trois et prêts à en découdre alors fais attention. Si j''étais toi j''irais d''abord chercher du renfort.'),
    (5670, 'Qu''est-ce que tu nous veux ?'),
    (5671, 'Je n''ai rien à te dire. Passe ton chemin ou je serai contraint de te violenter.'),
    (5672, 'Encore toi ? T''es du genre coriace à ce que je vois. Mais si tu crois que ça va suffire pour nous attraper, tu te trompes.'),
    (5674, 'T''es pareil à de la mauvaise herbe. On a beau l''arracher, elle finit toujours par revenir. Cette fois même ta mère ne pourra pas te reconnaître.'),
    (5675, 'Salutations. As-tu donné une leçon aux renégats ?'),
    (5676, 'C''est du bon travail. J''espère que ça dissuadera les éventuels miliciens qui envisagent de changer de camp. Tu as su montrer ton courage et ta détermination, c''est pourquoi tu intègres dès à présent les rangs des Chasseurs de Renégats. Félicitations !'),
    (5677, 'Je suis entouré d''incapables. J''espère pour toi que tu as les statuettes.'),
    (5678, 'Les informations de cet imbécile de Divad étaient donc fausses. Je vais lui en toucher deux mots car je n''aime pas perdre mon temps et envoyer des guerriers cueillir les pâquerettes. Quant à toi, tu vas aller répandre le malheur sur ton passage en devenant Chevalier du Désespoir.'),
    (5693, 'J''ai senti une aura maléfique et j''ai tout de suite pensé à toi. 
Que veux-tu ?'),
    (5710, 'Que je t''explique la situation : je suis ton maître d''ordre, par conséquent tu ne dois pas me déranger sans une bonne raison.'),
    (6708, 'Allez, tout le monde au travail. 
... 
Apparemment la transgénèse va avoir lieu, je crois que c''est bon. Grâce à ça nous allons donner un coup de fouet à notre agriculture, Raymond Santho va être content. D''ailleurs, en parlant de lui, vous devriez lui rendre une petite visite pour discuter des modalités d''approvisionnement. Il est en ce moment en voyage à Astrub, vous n''aurez aucun mal à le trouver. Si vous ne savez pas où chercher une fois sur place, guettez sa venue à l''hôtel de vente des paysans, il y fait de nombreuses affaires.'),
    (6709, 'D''un autre côté il faut que j''apprenne à compter sur moi-même et je ne suis pas à l''abri d''une mauvaise récolte. Dites à Raymond Santho que je le retrouverai dans trois jours à l''hôtel de vente des paysans.'),
    (6711, 'Grâce à toi je vais me faire beaucoup de Kamas, tu peux dire à ton employeur que je suis son homme. Je reste à Astrub plusieurs jours pour affaires, il peut me contacter quand il le souhaite.'),
    (6712, 'J''espère que tu ne viens pas me voir les mains vides, il me faut impérativement du Poison cinglant et une Teinture Magique Verdâtre et pas dans trois jours.'),
    (6714, 'Tu n''es pas au courant ? Il nous a envoyé une lettre depuis la Plaine des Scarafeuilles pour prévenir qu''il allait rendre visite au Scarabosse Doré. Selon lui c''est une légende et il veut prouver à tout le monde qu''une telle créature n''existe pas. 
Je crains que les choses aient mal tourné. Rends-toi au Donjon des Scarafeuilles et essaye de sortir l''eni Hoube de là, s''il est toujours vivant.'),
    (6715, 'Tu te demandes sans doute ce que je fais là ? Non, je n''ai pas peur des scarafeuilles, je suis venu volontairement ici pour méditer et je peux sortir quand je veux.'),
    (6716, 'D''accord, je veux bien quitter ce lieu pour te suivre jusqu''à Bonta mais avant je dois passer voir Elya Wood. C''est une Eniripsa très belle et très riche, je vais donc lui demander de me donner des Kamas et de l''équipement. Je vais aussi lui proposer de m''épouser.'),
    (6717, 'Comment osez-vous escorter le plus lourd et le plus assisté des Eniripsas à mon temple ? Il n''existe aucun remède pour le guérir, il est insupportable, sans gêne et irrespectueux et le restera toute sa vie. En plus il porte la poisse. Hors de ma vue !'),
    (6721, 'La salle est située sous la Tour de Brâkmar. Tu peux y accéder par un petit passage entre deux étagères, dans la partie sud-ouest tout en bas de la tour.'),
    (6724, 'Oh, toutes mes excuses. Avec ton accoutrement j''ai crû que tu étais un de ces Astrubiens fraîchement débarqué d''Incarnam. Tu devrais revoir ta garde-robe, elle ne te sied guère. 
Alors comme ça un sort de transgénèse a été lancé sur mes cultures d''avoine ? C''est une bonne chose, je vais pouvoir augmenter ma production et générer ainsi plus de profits. Préviens Jerhyn Gholein que je passerai le voir dès mon retour pour discuter directement avec lui et l''intendant Danathor des modalités d''approvisionnement de la milice.'),
    (6725, '... 
............ 
................... 
............................'),
    (6777, 'Une lettre pour moi ? Voyons un peu ce que ton maître me veut. 
Chère Fidji Merline... blablabla... plusieurs dizaines de milliers de Kamas... blablabla... une prime pour votre soeur... blablabla... 
Très bien, même si généralement je reste en dehors du conflit Bonta - Brâkmar, je vais te donner un coup de main. 
Va me chercher 4 Mangeoires en Merisier et 40 Aubergines, je te donnerai la suite des instructions après.'),
    (6778, 'Pose ça à côté de la table, ça va être rapide. 
J''espère que tu n''as pas attiré l''attention au moins ? Bah, au pire je trouverai bien un prétexte, ce ne sont pas les fausses excuses qui manquent à Brâkmar. 
Au fait, as-tu vu ma soeur récemment ? Je n''ai pas eu de nouvelles de sa part depuis longtemps mais j''ai entendu dire que les affaires marchaient plutôt bien pour elles. Je ne me plains pas, au contraire. Bien que je ne croule pas sous les commandes j''ai suffisamment de clients pour gagner ma vie. 
Voilà, c''est terminé ! J''ai trafiqué les mangeoires pour qu''elles nourrissent les dragodindes avec des aubergines sans attirer l''attention. Va les mettre dans l''enclos public, le résultat sera explosif.');
INSERT INTO npc_templates (id, name, gfx_id, scale_x, scale_y, gender, greeting_question_id) VALUES
    (1043, 'Âme de Terra Tibya', 31, 100, 100, 1, 5588),
    (1046, 'Terra Tibya', 31, 100, 100, 1, 5654),
    (1047, 'Espionne Brâkmarienne', 9012, 100, 100, 1, NULL),
    (1048, 'Mac Ronald', 9004, 100, 100, 0, 5566),
    (1049, 'Terra Cogita', 30, 100, 100, 0, 5610),
    (1050, 'Renégat bontarien', 1192, 100, 100, 0, NULL),
    (768, 'Marcelle Rouste', 9013, 100, 100, 1, 402);
INSERT INTO quests (id, name) VALUES
    (109, 'Apprentissage : Ecuyer'),
    (110, 'Apprentissage : Espion'),
    (111, 'Apprentissage : Apprenti'),
    (114, 'Apprentissage : Apprenti Sombre'),
    (124, 'Apprentissage : Adepte des Douleurs');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES
    (195, 109, 0, 'Ecuyer, Palefrenier, même combat.', 50000, 0),
    (196, 110, 0, 'Dans la peau d''un espion.', 50000, 1000),
    (197, 111, 0, 'Levez-vous et marchez.', 50000, 0),
    (199, 114, 0, 'Lève-toi et marche.', 0, 0),
    (787, 114, 1, 'J''ai dit : Lève-toi et marche !', 50000, 0),
    (209, 124, 0, 'Le secret de Terra Tibya.', 200000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES
    (413, 195, 0, 1, 1010, NULL, NULL, 1),
    (1639, 195, 1, 3, 1010, 7059, NULL, 40),
    (1640, 195, 2, 3, 1010, 300, NULL, 20),
    (1641, 195, 3, 3, 1010, 519, NULL, 20),
    (1642, 195, 4, 3, 1010, 6736, NULL, 10),
    (2948, 195, 5, 3, 1010, 1462, NULL, 2),
    (1643, 195, 6, 4, NULL, NULL, NULL, 1),
    (2947, 195, 7, 1, 1048, NULL, NULL, 1),
    (2965, 195, 8, 1, 1042, NULL, NULL, 1),
    (1644, 195, 9, 9, 305, NULL, NULL, 1),
    (411, 196, 0, 0, NULL, NULL, NULL, 1),
    (1645, 196, 1, 1, 679, NULL, NULL, 1),
    (1646, 196, 2, 1, 1010, NULL, NULL, 1),
    (1647, 196, 3, 1, 1048, NULL, NULL, 1),
    (1648, 196, 4, 9, 679, NULL, NULL, 1),
    (412, 197, 0, 3, 680, 9537, NULL, 1),
    (2946, 197, 1, 1, 768, NULL, NULL, 1),
    (1649, 197, 2, 3, 680, 1741, NULL, 1),
    (1650, 197, 3, 3, 680, 519, NULL, 15),
    (1651, 197, 4, 0, NULL, NULL, NULL, 1),
    (1652, 197, 5, 0, NULL, NULL, NULL, 1),
    (1653, 197, 6, 9, 680, NULL, NULL, 1),
    (415, 199, 0, 0, NULL, NULL, NULL, 1),
    (1634, 787, 0, 3, 684, 1741, NULL, 1),
    (1635, 787, 1, 3, 684, 519, NULL, 5),
    (1636, 787, 2, 0, NULL, NULL, NULL, 1),
    (1637, 787, 3, 1, 1043, NULL, NULL, 1),
    (1638, 787, 4, 9, 684, NULL, NULL, 1),
    (434, 209, 0, 1, 1046, NULL, NULL, 1),
    (1664, 209, 1, 1, 684, NULL, NULL, 1),
    (1665, 209, 2, 0, NULL, NULL, NULL, 1),
    (2968, 209, 3, 0, NULL, NULL, NULL, 1),
    (2969, 209, 4, 1, 1046, NULL, NULL, 1),
    (1666, 209, 5, 1, 684, NULL, NULL, 1);
UPDATE npc_templates SET greeting_question_id = 1191 WHERE id = 305;
UPDATE npc_templates SET greeting_question_id = 1214 WHERE id = 310;
UPDATE npc_templates SET greeting_question_id = 2835 WHERE id = 679;
UPDATE npc_templates SET greeting_question_id = 2840 WHERE id = 680;
UPDATE npc_templates SET greeting_question_id = 2862 WHERE id = 683;
UPDATE npc_templates SET greeting_question_id = 2863 WHERE id = 684;
INSERT INTO dialog_question_parameters (question_id, position, parameter) VALUES
    (1213, 0, 'PLAYER_NAME'),
    (2836, 0, 'PLAYER_NAME'),
    (2839, 0, 'PLAYER_NAME'),
    (2864, 0, 'PLAYER_NAME'),
    (2917, 0, 'PLAYER_NAME');
DELETE FROM dialog_question_answers WHERE question_id IN (91, 103, 402, 1080, 1187, 1188, 1189, 1190, 1191, 1192, 1198, 1199, 1200, 1201, 1202, 1203, 1204, 1205, 1207, 1209, 1210, 1213, 1214, 1215, 1216, 1217, 1218, 1219, 1220, 2342, 2833, 2834, 2835, 2836, 2838, 2839, 2840, 2841, 2861, 2862, 2863, 2864, 2865, 2866, 2912, 2913, 2916, 2917, 2918, 2921, 2922, 2923, 4756, 5552, 5554, 5555, 5556, 5558, 5559, 5563, 5569, 5571, 5573, 5576, 5582, 5584, 5587, 5592, 5593, 5595, 5596, 5599, 5601, 5606, 5610, 5611, 5612, 5613, 5614, 5616, 5617, 5618, 5620, 5622, 5642, 5646, 5647, 5648, 5649, 5651, 5652, 5653, 5655, 5658, 5660, 5661, 5663, 5665, 5670, 5671, 5672, 5674, 5693, 5710, 6712, 6715, 6725, 6777);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (91, 0, 6096),
    (91, 1, 373),
    (91, 2, 220),
    (103, 0, 4725),
    (103, 1, 4807),
    (402, 0, 4698),
    (1080, 0, 4813),
    (1080, 1, 786),
    (1080, 2, 774),
    (1080, 3, 775),
    (1080, 4, 776),
    (1191, 0, 884),
    (1191, 1, 2448),
    (1191, 2, 2447),
    (1191, 3, 890),
    (1199, 0, 887),
    (1199, 1, 890),
    (1200, 0, 889),
    (1200, 1, 890),
    (1201, 0, 888),
    (1201, 1, 890),
    (1202, 0, 891),
    (1202, 1, 890),
    (1203, 0, 893),
    (1203, 1, 890),
    (1204, 0, 895),
    (1204, 1, 890),
    (1205, 0, 896),
    (1207, 0, 897),
    (1209, 0, 898),
    (1213, 0, 2446),
    (1213, 1, 2444),
    (1214, 0, 906),
    (1215, 0, 911),
    (1216, 0, 916),
    (1217, 0, 914),
    (2342, 0, 6088),
    (2342, 1, 1948),
    (2833, 0, 4661),
    (2833, 1, 4662),
    (2834, 0, 2463),
    (2835, 0, 2451),
    (2835, 1, 2452),
    (2835, 2, 2454),
    (2835, 3, 2453),
    (2836, 0, 2457),
    (2836, 1, 4666),
    (2838, 0, 2464),
    (2839, 0, 2462),
    (2839, 1, 4665),
    (2840, 0, 2458),
    (2840, 1, 2459),
    (2840, 2, 2460),
    (2840, 3, 2461),
    (2841, 0, 2252),
    (2862, 0, 2490),
    (2863, 0, 2491),
    (2864, 0, 2493),
    (2864, 1, 4664),
    (2865, 0, 4699),
    (2866, 0, 4709),
    (2912, 0, 2557),
    (2912, 1, 2558),
    (2913, 0, 4934),
    (2916, 0, 4724),
    (2917, 0, 2559),
    (2917, 1, 4790),
    (2918, 0, 4923),
    (2921, 0, 4812),
    (2922, 0, 4731),
    (2922, 1, 4791),
    (2923, 0, 4821),
    (4756, 0, 6086),
    (5552, 0, 4679),
    (5555, 0, 6085),
    (5555, 1, 4689),
    (5555, 2, 4719),
    (5556, 0, 4682),
    (5558, 0, 4683),
    (5559, 0, 4684),
    (5559, 1, 4685),
    (5559, 2, 4686),
    (5559, 3, 4687),
    (5559, 4, 4688),
    (5563, 0, 4690),
    (5569, 0, 4695),
    (5571, 0, 4696),
    (5576, 0, 6109),
    (5576, 1, 4701),
    (5576, 2, 4702),
    (5576, 3, 4703),
    (5576, 4, 4704),
    (5576, 5, 4705),
    (5576, 6, 6090),
    (5582, 0, 4707),
    (5584, 0, 4708),
    (5587, 0, 4710),
    (5587, 1, 4711),
    (5592, 0, 4714),
    (5593, 0, 4715),
    (5595, 0, 4716),
    (5596, 0, 4717),
    (5599, 0, 4720),
    (5601, 0, 4721),
    (5606, 0, 4726),
    (5610, 0, 4727),
    (5611, 0, 4728),
    (5612, 0, 6106),
    (5613, 0, 6108),
    (5614, 0, 4730),
    (5616, 0, 4732),
    (5617, 0, 4733),
    (5618, 0, 4733),
    (5620, 0, 4737),
    (5620, 1, 6094),
    (5620, 2, 4735),
    (5622, 0, 4736),
    (5642, 0, 4782),
    (5646, 0, 4788),
    (5646, 1, 4787),
    (5647, 0, 4789),
    (5648, 0, 4793),
    (5648, 1, 4792),
    (5649, 0, 4794),
    (5651, 0, 4796),
    (5651, 1, 4801),
    (5652, 0, 4848),
    (5653, 0, 4796),
    (5653, 1, 4801),
    (5655, 0, 4800),
    (5658, 0, 4803),
    (5660, 0, 4805),
    (5660, 1, 4804),
    (5661, 0, 4806),
    (5663, 0, 4808),
    (5663, 1, 4811),
    (5665, 0, 4809),
    (5665, 1, 6100),
    (5670, 0, 4814),
    (5671, 0, 4816),
    (5672, 0, 4818),
    (5674, 0, 6112),
    (5693, 0, 4713),
    (5693, 1, 4663),
    (5710, 0, 2492),
    (5710, 1, 4660),
    (6712, 0, 6091),
    (6715, 0, 6095),
    (6725, 0, 4738),
    (6777, 0, 6124);
DELETE FROM dialog_answer_cost_items WHERE answer_id IN (884, 887, 888, 889, 890, 891, 893, 895, 896, 897, 898, 906, 911, 914, 916, 2252, 2444, 2446, 2447, 2448, 2451, 2452, 2453, 2454, 2457, 2458, 2459, 2460, 2461, 2462, 2463, 2464, 2490, 2491, 2492, 2493, 2557, 2558, 2559, 4660, 4661, 4662, 4663, 4664, 4665, 4666, 4679, 4682, 4683, 4684, 4685, 4686, 4687, 4688, 4689, 4690, 4695, 4696, 4698, 4699, 4701, 4702, 4703, 4704, 4705, 4707, 4708, 4709, 4710, 4711, 4713, 4714, 4715, 4716, 4717, 4719, 4720, 4721, 4724, 4725, 4726, 4727, 4728, 4730, 4731, 4732, 4733, 4735, 4736, 4737, 4738, 4782, 4787, 4788, 4789, 4790, 4791, 4792, 4793, 4794, 4796, 4800, 4801, 4803, 4804, 4805, 4806, 4807, 4808, 4809, 4811, 4812, 4813, 4814, 4816, 4818, 4821, 4848, 4923, 4934, 6085, 6086, 6088, 6090, 6091, 6094, 6095, 6096, 6100, 6106, 6108, 6109, 6112, 6124);
DELETE FROM dialog_answer_costs WHERE answer_id IN (884, 887, 888, 889, 890, 891, 893, 895, 896, 897, 898, 906, 911, 914, 916, 2252, 2444, 2446, 2447, 2448, 2451, 2452, 2453, 2454, 2457, 2458, 2459, 2460, 2461, 2462, 2463, 2464, 2490, 2491, 2492, 2493, 2557, 2558, 2559, 4660, 4661, 4662, 4663, 4664, 4665, 4666, 4679, 4682, 4683, 4684, 4685, 4686, 4687, 4688, 4689, 4690, 4695, 4696, 4698, 4699, 4701, 4702, 4703, 4704, 4705, 4707, 4708, 4709, 4710, 4711, 4713, 4714, 4715, 4716, 4717, 4719, 4720, 4721, 4724, 4725, 4726, 4727, 4728, 4730, 4731, 4732, 4733, 4735, 4736, 4737, 4738, 4782, 4787, 4788, 4789, 4790, 4791, 4792, 4793, 4794, 4796, 4800, 4801, 4803, 4804, 4805, 4806, 4807, 4808, 4809, 4811, 4812, 4813, 4814, 4816, 4818, 4821, 4848, 4923, 4934, 6085, 6086, 6088, 6090, 6091, 6094, 6095, 6096, 6100, 6106, 6108, 6109, 6112, 6124);
DELETE FROM dialog_answer_effects WHERE answer_id IN (884, 887, 888, 889, 890, 891, 893, 895, 896, 897, 898, 906, 911, 914, 916, 2252, 2444, 2446, 2447, 2448, 2451, 2452, 2453, 2454, 2457, 2458, 2459, 2460, 2461, 2462, 2463, 2464, 2490, 2491, 2492, 2493, 2557, 2558, 2559, 4660, 4661, 4662, 4663, 4664, 4665, 4666, 4679, 4682, 4683, 4684, 4685, 4686, 4687, 4688, 4689, 4690, 4695, 4696, 4698, 4699, 4701, 4702, 4703, 4704, 4705, 4707, 4708, 4709, 4710, 4711, 4713, 4714, 4715, 4716, 4717, 4719, 4720, 4721, 4724, 4725, 4726, 4727, 4728, 4730, 4731, 4732, 4733, 4735, 4736, 4737, 4738, 4782, 4787, 4788, 4789, 4790, 4791, 4792, 4793, 4794, 4796, 4800, 4801, 4803, 4804, 4805, 4806, 4807, 4808, 4809, 4811, 4812, 4813, 4814, 4816, 4818, 4821, 4848, 4923, 4934, 6085, 6086, 6088, 6090, 6091, 6094, 6095, 6096, 6100, 6106, 6108, 6109, 6112, 6124);
DELETE FROM dialog_answer_rewards WHERE answer_id IN (884, 887, 888, 889, 890, 891, 893, 895, 896, 897, 898, 906, 911, 914, 916, 2252, 2444, 2446, 2447, 2448, 2451, 2452, 2453, 2454, 2457, 2458, 2459, 2460, 2461, 2462, 2463, 2464, 2490, 2491, 2492, 2493, 2557, 2558, 2559, 4660, 4661, 4662, 4663, 4664, 4665, 4666, 4679, 4682, 4683, 4684, 4685, 4686, 4687, 4688, 4689, 4690, 4695, 4696, 4698, 4699, 4701, 4702, 4703, 4704, 4705, 4707, 4708, 4709, 4710, 4711, 4713, 4714, 4715, 4716, 4717, 4719, 4720, 4721, 4724, 4725, 4726, 4727, 4728, 4730, 4731, 4732, 4733, 4735, 4736, 4737, 4738, 4782, 4787, 4788, 4789, 4790, 4791, 4792, 4793, 4794, 4796, 4800, 4801, 4803, 4804, 4805, 4806, 4807, 4808, 4809, 4811, 4812, 4813, 4814, 4816, 4818, 4821, 4848, 4923, 4934, 6085, 6086, 6088, 6090, 6091, 6094, 6095, 6096, 6100, 6106, 6108, 6109, 6112, 6124);
DELETE FROM dialog_answer_quests WHERE answer_id IN (884, 887, 888, 889, 890, 891, 893, 895, 896, 897, 898, 906, 911, 914, 916, 2252, 2444, 2446, 2447, 2448, 2451, 2452, 2453, 2454, 2457, 2458, 2459, 2460, 2461, 2462, 2463, 2464, 2490, 2491, 2492, 2493, 2557, 2558, 2559, 4660, 4661, 4662, 4663, 4664, 4665, 4666, 4679, 4682, 4683, 4684, 4685, 4686, 4687, 4688, 4689, 4690, 4695, 4696, 4698, 4699, 4701, 4702, 4703, 4704, 4705, 4707, 4708, 4709, 4710, 4711, 4713, 4714, 4715, 4716, 4717, 4719, 4720, 4721, 4724, 4725, 4726, 4727, 4728, 4730, 4731, 4732, 4733, 4735, 4736, 4737, 4738, 4782, 4787, 4788, 4789, 4790, 4791, 4792, 4793, 4794, 4796, 4800, 4801, 4803, 4804, 4805, 4806, 4807, 4808, 4809, 4811, 4812, 4813, 4814, 4816, 4818, 4821, 4848, 4923, 4934, 6085, 6086, 6088, 6090, 6091, 6094, 6095, 6096, 6100, 6106, 6108, 6109, 6112, 6124);
DELETE FROM dialog_answer_fights WHERE answer_id IN (884, 887, 888, 889, 890, 891, 893, 895, 896, 897, 898, 906, 911, 914, 916, 2252, 2444, 2446, 2447, 2448, 2451, 2452, 2453, 2454, 2457, 2458, 2459, 2460, 2461, 2462, 2463, 2464, 2490, 2491, 2492, 2493, 2557, 2558, 2559, 4660, 4661, 4662, 4663, 4664, 4665, 4666, 4679, 4682, 4683, 4684, 4685, 4686, 4687, 4688, 4689, 4690, 4695, 4696, 4698, 4699, 4701, 4702, 4703, 4704, 4705, 4707, 4708, 4709, 4710, 4711, 4713, 4714, 4715, 4716, 4717, 4719, 4720, 4721, 4724, 4725, 4726, 4727, 4728, 4730, 4731, 4732, 4733, 4735, 4736, 4737, 4738, 4782, 4787, 4788, 4789, 4790, 4791, 4792, 4793, 4794, 4796, 4800, 4801, 4803, 4804, 4805, 4806, 4807, 4808, 4809, 4811, 4812, 4813, 4814, 4816, 4818, 4821, 4848, 4923, 4934, 6085, 6086, 6088, 6090, 6091, 6094, 6095, 6096, 6100, 6106, 6108, 6109, 6112, 6124);
DELETE FROM dialog_answer_experience WHERE answer_id IN (884, 887, 888, 889, 890, 891, 893, 895, 896, 897, 898, 906, 911, 914, 916, 2252, 2444, 2446, 2447, 2448, 2451, 2452, 2453, 2454, 2457, 2458, 2459, 2460, 2461, 2462, 2463, 2464, 2490, 2491, 2492, 2493, 2557, 2558, 2559, 4660, 4661, 4662, 4663, 4664, 4665, 4666, 4679, 4682, 4683, 4684, 4685, 4686, 4687, 4688, 4689, 4690, 4695, 4696, 4698, 4699, 4701, 4702, 4703, 4704, 4705, 4707, 4708, 4709, 4710, 4711, 4713, 4714, 4715, 4716, 4717, 4719, 4720, 4721, 4724, 4725, 4726, 4727, 4728, 4730, 4731, 4732, 4733, 4735, 4736, 4737, 4738, 4782, 4787, 4788, 4789, 4790, 4791, 4792, 4793, 4794, 4796, 4800, 4801, 4803, 4804, 4805, 4806, 4807, 4808, 4809, 4811, 4812, 4813, 4814, 4816, 4818, 4821, 4848, 4923, 4934, 6085, 6086, 6088, 6090, 6091, 6094, 6095, 6096, 6100, 6106, 6108, 6109, 6112, 6124);
DELETE FROM dialog_answer_jobs WHERE answer_id IN (884, 887, 888, 889, 890, 891, 893, 895, 896, 897, 898, 906, 911, 914, 916, 2252, 2444, 2446, 2447, 2448, 2451, 2452, 2453, 2454, 2457, 2458, 2459, 2460, 2461, 2462, 2463, 2464, 2490, 2491, 2492, 2493, 2557, 2558, 2559, 4660, 4661, 4662, 4663, 4664, 4665, 4666, 4679, 4682, 4683, 4684, 4685, 4686, 4687, 4688, 4689, 4690, 4695, 4696, 4698, 4699, 4701, 4702, 4703, 4704, 4705, 4707, 4708, 4709, 4710, 4711, 4713, 4714, 4715, 4716, 4717, 4719, 4720, 4721, 4724, 4725, 4726, 4727, 4728, 4730, 4731, 4732, 4733, 4735, 4736, 4737, 4738, 4782, 4787, 4788, 4789, 4790, 4791, 4792, 4793, 4794, 4796, 4800, 4801, 4803, 4804, 4805, 4806, 4807, 4808, 4809, 4811, 4812, 4813, 4814, 4816, 4818, 4821, 4848, 4923, 4934, 6085, 6086, 6088, 6090, 6091, 6094, 6095, 6096, 6100, 6106, 6108, 6109, 6112, 6124);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (884, 0, 'ASK_QUESTION', 1199, NULL, NULL),
    (887, 0, 'CLOSE', NULL, NULL, NULL),
    (888, 0, 'CLOSE', NULL, NULL, NULL),
    (889, 0, 'CLOSE', NULL, NULL, NULL),
    (890, 0, 'ASK_QUESTION', 1198, NULL, NULL),
    (891, 0, 'CLOSE', NULL, NULL, NULL),
    (893, 0, 'CLOSE', NULL, NULL, NULL),
    (895, 0, 'CLOSE', NULL, NULL, NULL),
    (896, 0, 'CLOSE', NULL, NULL, NULL),
    (897, 0, 'CLOSE', NULL, NULL, NULL),
    (898, 0, 'CLOSE', NULL, NULL, NULL),
    (906, 0, 'ASK_QUESTION', 1216, NULL, NULL),
    (911, 0, 'ASK_QUESTION', 1220, NULL, NULL),
    (914, 0, 'ASK_QUESTION', 1219, NULL, NULL),
    (916, 0, 'ASK_QUESTION', 1218, NULL, NULL),
    (2252, 0, 'CLOSE', NULL, NULL, NULL),
    (2444, 0, 'ASK_QUESTION', 2833, NULL, NULL),
    (2446, 0, 'ASK_QUESTION', 2834, NULL, NULL),
    (2447, 0, 'ASK_QUESTION', 1190, NULL, NULL),
    (2448, 0, 'ASK_QUESTION', 1187, NULL, NULL),
    (2451, 0, 'ASK_QUESTION', 1200, NULL, NULL),
    (2452, 0, 'ASK_QUESTION', 1188, NULL, NULL),
    (2453, 0, 'ASK_QUESTION', 1198, NULL, NULL),
    (2454, 0, 'ASK_QUESTION', 1190, NULL, NULL),
    (2457, 0, 'ASK_QUESTION', 2838, NULL, NULL),
    (2458, 0, 'ASK_QUESTION', 1201, NULL, NULL),
    (2459, 0, 'ASK_QUESTION', 1189, NULL, NULL),
    (2460, 0, 'ASK_QUESTION', 1190, NULL, NULL),
    (2461, 0, 'ASK_QUESTION', 1198, NULL, NULL),
    (2462, 0, 'ASK_QUESTION', 2841, NULL, NULL),
    (2463, 0, 'CLOSE', NULL, NULL, NULL),
    (2464, 0, 'CLOSE', NULL, NULL, NULL),
    (2490, 0, 'ASK_QUESTION', 1215, NULL, NULL),
    (2491, 0, 'ASK_QUESTION', 1217, NULL, NULL),
    (2492, 0, 'ASK_QUESTION', 2865, NULL, NULL),
    (2493, 0, 'ASK_QUESTION', 2866, NULL, NULL),
    (2557, 0, 'ASK_QUESTION', 2916, NULL, NULL),
    (2558, 0, 'ASK_QUESTION', 2833, NULL, NULL),
    (2559, 0, 'ASK_QUESTION', 2921, NULL, NULL),
    (4660, 0, 'ASK_QUESTION', 2833, NULL, NULL),
    (4661, 0, 'CLOSE', NULL, NULL, NULL),
    (4662, 0, 'CLOSE', NULL, NULL, NULL),
    (4663, 0, 'ASK_QUESTION', 2833, NULL, NULL),
    (4664, 0, 'ASK_QUESTION', 2833, NULL, NULL),
    (4665, 0, 'ASK_QUESTION', 2833, NULL, NULL),
    (4666, 0, 'ASK_QUESTION', 2833, NULL, NULL),
    (4679, 0, 'ASK_QUESTION', 5553, NULL, NULL),
    (4682, 0, 'ASK_QUESTION', 5557, NULL, NULL),
    (4683, 0, 'CLOSE', NULL, NULL, NULL),
    (4684, 0, 'ASK_QUESTION', 5560, NULL, NULL),
    (4685, 0, 'ASK_QUESTION', 5560, NULL, NULL),
    (4686, 0, 'ASK_QUESTION', 5560, NULL, NULL),
    (4687, 0, 'ASK_QUESTION', 5560, NULL, NULL),
    (4688, 0, 'ASK_QUESTION', 5561, NULL, NULL),
    (4689, 0, 'ASK_QUESTION', 5562, NULL, NULL),
    (4690, 0, 'ASK_QUESTION', 5564, NULL, NULL),
    (4695, 0, 'ASK_QUESTION', 5570, NULL, NULL),
    (4696, 0, 'ASK_QUESTION', 5572, NULL, NULL),
    (4698, 0, 'ASK_QUESTION', 5575, NULL, NULL),
    (4699, 0, 'CLOSE', NULL, NULL, NULL),
    (4701, 0, 'ASK_QUESTION', 5577, NULL, NULL),
    (4702, 0, 'ASK_QUESTION', 5578, NULL, NULL),
    (4703, 0, 'ASK_QUESTION', 5579, NULL, NULL),
    (4704, 0, 'ASK_QUESTION', 5580, NULL, NULL),
    (4705, 0, 'ASK_QUESTION', 5581, NULL, NULL),
    (4707, 0, 'ASK_QUESTION', 5583, NULL, NULL),
    (4708, 0, 'ASK_QUESTION', 5585, NULL, NULL),
    (4709, 0, 'ASK_QUESTION', 5586, NULL, NULL),
    (4710, 0, 'ASK_QUESTION', 5591, NULL, NULL),
    (4711, 0, 'ASK_QUESTION', 5588, NULL, NULL),
    (4713, 0, 'ASK_QUESTION', 5592, NULL, NULL),
    (4714, 0, 'CLOSE', NULL, NULL, NULL),
    (4715, 0, 'ASK_QUESTION', 5594, NULL, NULL),
    (4716, 0, 'CLOSE', NULL, NULL, NULL),
    (4717, 0, 'ASK_QUESTION', 5597, NULL, NULL),
    (4719, 0, 'ASK_QUESTION', 5599, NULL, NULL),
    (4720, 0, 'CLOSE', NULL, NULL, NULL),
    (4721, 0, 'ASK_QUESTION', 5602, NULL, NULL),
    (4724, 0, 'CLOSE', NULL, NULL, NULL),
    (4725, 0, 'ASK_QUESTION', 5606, NULL, NULL),
    (4726, 0, 'ASK_QUESTION', 5607, NULL, NULL),
    (4727, 0, 'ASK_QUESTION', 5611, NULL, NULL),
    (4728, 0, 'ASK_QUESTION', 5612, NULL, NULL),
    (4730, 0, 'ASK_QUESTION', 5615, NULL, NULL),
    (4731, 0, 'ASK_QUESTION', 5616, NULL, NULL),
    (4732, 0, 'CLOSE', NULL, NULL, NULL),
    (4733, 0, 'ASK_QUESTION', 5619, NULL, NULL),
    (4735, 0, 'ASK_QUESTION', 5621, NULL, NULL),
    (4736, 0, 'CLOSE', NULL, NULL, NULL),
    (4737, 0, 'ASK_QUESTION', 5623, NULL, NULL),
    (4738, 0, 'CLOSE', NULL, NULL, NULL),
    (4782, 0, 'ASK_QUESTION', 5644, NULL, NULL),
    (4787, 0, 'ASK_QUESTION', 2833, NULL, NULL),
    (4788, 0, 'ASK_QUESTION', 5647, NULL, NULL),
    (4789, 0, 'CLOSE', NULL, NULL, NULL),
    (4790, 0, 'ASK_QUESTION', 2833, NULL, NULL),
    (4791, 0, 'ASK_QUESTION', 2833, NULL, NULL),
    (4792, 0, 'ASK_QUESTION', 2833, NULL, NULL),
    (4793, 0, 'ASK_QUESTION', 5649, NULL, NULL),
    (4794, 0, 'CLOSE', NULL, NULL, NULL),
    (4796, 0, 'ASK_QUESTION', 5652, NULL, NULL),
    (4800, 0, 'ASK_QUESTION', 5656, NULL, NULL),
    (4801, 0, 'ASK_QUESTION', 5657, NULL, NULL),
    (4803, 0, 'ASK_QUESTION', 5659, NULL, NULL),
    (4804, 0, 'ASK_QUESTION', 2833, NULL, NULL),
    (4805, 0, 'ASK_QUESTION', 5661, NULL, NULL),
    (4806, 0, 'CLOSE', NULL, NULL, NULL),
    (4807, 0, 'ASK_QUESTION', 5662, NULL, NULL),
    (4808, 0, 'ASK_QUESTION', 5664, NULL, NULL),
    (4809, 0, 'ASK_QUESTION', 5666, NULL, NULL),
    (4811, 0, 'ASK_QUESTION', 5668, NULL, NULL),
    (4812, 0, 'CLOSE', NULL, NULL, NULL),
    (4813, 0, 'ASK_QUESTION', 5669, NULL, NULL),
    (4814, 0, 'ASK_QUESTION', 5671, NULL, NULL),
    (4816, 0, 'CLOSE', NULL, NULL, NULL),
    (4818, 0, 'CLOSE', NULL, NULL, NULL),
    (4821, 0, 'ASK_QUESTION', 2833, NULL, NULL),
    (4848, 0, 'ASK_QUESTION', 5654, NULL, NULL),
    (4923, 0, 'ASK_QUESTION', 2833, NULL, NULL),
    (4934, 0, 'ASK_QUESTION', 2833, NULL, NULL),
    (6085, 0, 'ASK_QUESTION', 5556, NULL, NULL),
    (6086, 0, 'ASK_QUESTION', 6708, NULL, NULL),
    (6088, 0, 'ASK_QUESTION', 6709, NULL, NULL),
    (6090, 0, 'ASK_QUESTION', 6711, NULL, NULL),
    (6091, 0, 'ASK_QUESTION', 5598, NULL, NULL),
    (6094, 0, 'ASK_QUESTION', 6714, NULL, NULL),
    (6095, 0, 'ASK_QUESTION', 6716, NULL, NULL),
    (6096, 0, 'ASK_QUESTION', 6717, NULL, NULL),
    (6100, 0, 'ASK_QUESTION', 6721, NULL, NULL),
    (6106, 0, 'ASK_QUESTION', 5613, NULL, NULL),
    (6108, 0, 'CLOSE', NULL, NULL, NULL),
    (6109, 0, 'ASK_QUESTION', 6724, NULL, NULL),
    (6112, 0, 'CLOSE', NULL, NULL, NULL),
    (6124, 0, 'ASK_QUESTION', 6778, NULL, NULL);
INSERT INTO dialog_answer_costs (answer_id, kamas, unless_owned_item_id, refused_question_id) VALUES
    (891, 0, NULL, NULL),
    (893, 0, NULL, NULL),
    (895, 0, NULL, NULL),
    (896, 0, 2108, NULL),
    (897, 0, 2110, NULL),
    (898, 0, 2109, NULL),
    (911, 0, NULL, NULL),
    (914, 0, NULL, NULL),
    (916, 0, NULL, NULL),
    (2464, 0, 10103, NULL),
    (4661, 0, NULL, NULL),
    (4682, 0, NULL, NULL),
    (4695, 0, NULL, NULL),
    (4696, 0, NULL, NULL),
    (4703, 100, NULL, NULL),
    (4704, 1000, NULL, NULL),
    (4705, 2000, NULL, NULL),
    (4708, 0, NULL, NULL),
    (4710, 0, NULL, NULL),
    (4720, 0, NULL, NULL),
    (4726, 0, NULL, NULL),
    (4730, 0, NULL, NULL),
    (4738, 0, NULL, NULL),
    (4801, 0, NULL, NULL),
    (4803, 0, NULL, NULL),
    (4807, 0, NULL, NULL),
    (6086, 0, NULL, NULL),
    (6088, 3000, NULL, NULL),
    (6091, 0, NULL, NULL),
    (6100, 0, NULL, NULL),
    (6108, 0, 10077, NULL),
    (6124, 0, NULL, NULL);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed) VALUES
    (891, 2109, 1, 1),
    (893, 2110, 1, 1),
    (895, 2108, 1, 1),
    (911, 2056, 1, 1),
    (914, 409, 1, 1),
    (916, 310, 1, 1),
    (4661, 1575, 1, 1),
    (4682, 7059, 40, 1),
    (4682, 300, 20, 1),
    (4682, 519, 20, 1),
    (4682, 6736, 10, 1),
    (4682, 1462, 2, 1),
    (4695, 9537, 1, 1),
    (4696, 1741, 1, 1),
    (4696, 519, 15, 1),
    (4696, 9528, 1, 1),
    (4708, 2150, 20, 1),
    (4710, 10091, 1, 1),
    (4720, 9551, 20, 1),
    (4726, 745, 5, 1),
    (4730, 10077, 1, 1),
    (4738, 9529, 1, 1),
    (4801, 9531, 1, 1),
    (4803, 9530, 1, 1),
    (4807, 745, 5, 1),
    (4807, 2252, 10, 1),
    (4807, 397, 1, 1),
    (6086, 9535, 1, 1),
    (6086, 9536, 1, 1),
    (6091, 1461, 2, 1),
    (6091, 1687, 1, 1),
    (6100, 7334, 1, 1),
    (6100, 2455, 4, 1),
    (6100, 7537, 4, 1),
    (6100, 2331, 4, 1),
    (6100, 10082, 1, 1),
    (6124, 10103, 1, 1),
    (6124, 7616, 4, 1),
    (6124, 2331, 40, 1);
INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity, kamas) VALUES
    (896, 0, 2108, 1, NULL),
    (897, 0, 2110, 1, NULL),
    (898, 0, 2109, 1, NULL),
    (2464, 0, 10103, 1, NULL),
    (4682, 0, 9535, 1, NULL),
    (4682, 1, 9536, 1, NULL),
    (4696, 0, 9529, 1, NULL),
    (4698, 0, 9537, 1, NULL),
    (4800, 0, 9530, 1, NULL),
    (6091, 0, 9551, 20, NULL),
    (6100, 0, 9533, 1, NULL),
    (6108, 0, 10077, 1, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES
    (887, 0, 'START_QUEST', 433, NULL),
    (888, 0, 'START_QUEST', 434, NULL),
    (889, 0, 'START_QUEST', 435, NULL),
    (906, 0, 'START_QUEST', 436, NULL),
    (2252, 0, 'START_QUEST', 111, NULL),
    (2463, 0, 'START_QUEST', 109, NULL),
    (2464, 0, 'START_QUEST', 110, NULL),
    (2490, 0, 'START_QUEST', 438, NULL),
    (2491, 0, 'START_QUEST', 437, NULL),
    (4699, 0, 'START_QUEST', 112, NULL),
    (4709, 0, 'START_QUEST', 114, NULL),
    (4714, 0, 'START_QUEST', 113, NULL),
    (4724, 0, 'START_QUEST', 120, NULL),
    (4732, 0, 'START_QUEST', 121, NULL),
    (4789, 0, 'START_QUEST', 123, NULL),
    (4794, 0, 'START_QUEST', 124, NULL),
    (4806, 0, 'START_QUEST', 125, NULL),
    (4812, 0, 'START_QUEST', 122, NULL),
    (891, 1, 'COMPLETE_OBJECTIVE', NULL, 1704),
    (893, 1, 'COMPLETE_OBJECTIVE', NULL, 1705),
    (895, 1, 'COMPLETE_OBJECTIVE', NULL, 1703),
    (911, 1, 'COMPLETE_OBJECTIVE', NULL, 1708),
    (914, 1, 'COMPLETE_OBJECTIVE', NULL, 1707),
    (916, 1, 'COMPLETE_OBJECTIVE', NULL, 1706),
    (4682, 1, 'COMPLETE_OBJECTIVE', NULL, 1639),
    (4682, 2, 'COMPLETE_OBJECTIVE', NULL, 1640),
    (4682, 3, 'COMPLETE_OBJECTIVE', NULL, 1641),
    (4682, 4, 'COMPLETE_OBJECTIVE', NULL, 1642),
    (4682, 5, 'COMPLETE_OBJECTIVE', NULL, 2948),
    (4683, 1, 'COMPLETE_OBJECTIVE', NULL, 411),
    (4688, 1, 'COMPLETE_OBJECTIVE', NULL, 1645),
    (4689, 1, 'COMPLETE_OBJECTIVE', NULL, 1646),
    (4690, 1, 'COMPLETE_OBJECTIVE', NULL, 1647),
    (4695, 1, 'COMPLETE_OBJECTIVE', NULL, 412),
    (4696, 1, 'COMPLETE_OBJECTIVE', NULL, 1649),
    (4696, 2, 'COMPLETE_OBJECTIVE', NULL, 1650),
    (4696, 3, 'COMPLETE_OBJECTIVE', NULL, 1651),
    (4698, 1, 'COMPLETE_OBJECTIVE', NULL, 2946),
    (4705, 1, 'COMPLETE_OBJECTIVE', NULL, 416),
    (4707, 1, 'COMPLETE_OBJECTIVE', NULL, 1628),
    (4708, 1, 'COMPLETE_OBJECTIVE', NULL, 1629),
    (4710, 1, 'COMPLETE_OBJECTIVE', NULL, 1637),
    (4715, 1, 'COMPLETE_OBJECTIVE', NULL, 414),
    (4716, 1, 'COMPLETE_OBJECTIVE', NULL, 1630),
    (4717, 1, 'COMPLETE_OBJECTIVE', NULL, 1631),
    (4720, 1, 'COMPLETE_OBJECTIVE', NULL, 1632),
    (4721, 1, 'COMPLETE_OBJECTIVE', NULL, 1633),
    (4725, 1, 'COMPLETE_OBJECTIVE', NULL, 1654),
    (4726, 1, 'COMPLETE_OBJECTIVE', NULL, 1655),
    (4730, 1, 'COMPLETE_OBJECTIVE', NULL, 1658),
    (4733, 1, 'COMPLETE_OBJECTIVE', NULL, 1659),
    (4735, 1, 'COMPLETE_OBJECTIVE', NULL, 1660),
    (4736, 1, 'COMPLETE_OBJECTIVE', NULL, 1662),
    (4737, 1, 'COMPLETE_OBJECTIVE', NULL, 1663),
    (4738, 1, 'COMPLETE_OBJECTIVE', NULL, 1652),
    (4782, 1, 'COMPLETE_OBJECTIVE', NULL, 1661),
    (4800, 1, 'COMPLETE_OBJECTIVE', NULL, 1664),
    (4801, 1, 'COMPLETE_OBJECTIVE', NULL, 2969),
    (4803, 1, 'COMPLETE_OBJECTIVE', NULL, 1666),
    (4807, 1, 'COMPLETE_OBJECTIVE', NULL, 433),
    (4807, 2, 'COMPLETE_OBJECTIVE', NULL, 1674),
    (4807, 3, 'COMPLETE_OBJECTIVE', NULL, 1675),
    (4808, 1, 'COMPLETE_OBJECTIVE', NULL, 1676),
    (4809, 1, 'COMPLETE_OBJECTIVE', NULL, 1677),
    (4811, 1, 'COMPLETE_OBJECTIVE', NULL, 1679),
    (4813, 1, 'COMPLETE_OBJECTIVE', NULL, 1667),
    (4814, 1, 'COMPLETE_OBJECTIVE', NULL, 1668),
    (4818, 1, 'COMPLETE_OBJECTIVE', NULL, 1670),
    (4848, 1, 'COMPLETE_OBJECTIVE', NULL, 434),
    (6085, 1, 'COMPLETE_OBJECTIVE', NULL, 413),
    (6086, 1, 'COMPLETE_OBJECTIVE', NULL, 2947),
    (6088, 1, 'COMPLETE_OBJECTIVE', NULL, 2950),
    (6090, 1, 'COMPLETE_OBJECTIVE', NULL, 2949),
    (6091, 1, 'COMPLETE_OBJECTIVE', NULL, 1680),
    (6091, 2, 'COMPLETE_OBJECTIVE', NULL, 2953),
    (6094, 1, 'COMPLETE_OBJECTIVE', NULL, 2954),
    (6095, 1, 'COMPLETE_OBJECTIVE', NULL, 2955),
    (6096, 1, 'COMPLETE_OBJECTIVE', NULL, 2956),
    (6100, 1, 'COMPLETE_OBJECTIVE', NULL, 2957),
    (6100, 2, 'COMPLETE_OBJECTIVE', NULL, 2958),
    (6100, 3, 'COMPLETE_OBJECTIVE', NULL, 2959),
    (6100, 4, 'COMPLETE_OBJECTIVE', NULL, 2960),
    (6100, 5, 'COMPLETE_OBJECTIVE', NULL, 2972),
    (6106, 1, 'COMPLETE_OBJECTIVE', NULL, 1657),
    (6108, 1, 'COMPLETE_OBJECTIVE', NULL, 2962),
    (6109, 1, 'COMPLETE_OBJECTIVE', NULL, 2965),
    (6112, 1, 'COMPLETE_OBJECTIVE', NULL, 1672);
INSERT INTO dialog_answer_fights (answer_id, position, monster_id, grade) VALUES
    (4816, 0, 1233, 1),
    (4816, 1, 1233, 2),
    (4816, 2, 1233, 3),
    (4818, 0, 1233, 3),
    (4818, 1, 1233, 4),
    (4818, 2, 1233, 5),
    (6112, 0, 2670, 3);
DELETE FROM dialog_answer_conditions WHERE answer_id IN (884, 887, 888, 889, 891, 893, 895, 906, 911, 914, 916, 2252, 2444, 2446, 2451, 2457, 2458, 2462, 2463, 2464, 2490, 2491, 2492, 2493, 2557, 2558, 2559, 4660, 4661, 4663, 4664, 4665, 4666, 4682, 4688, 4689, 4695, 4698, 4699, 4701, 4702, 4703, 4704, 4705, 4707, 4709, 4710, 4713, 4714, 4717, 4719, 4721, 4724, 4725, 4727, 4730, 4731, 4732, 4735, 4737, 4738, 4787, 4788, 4789, 4790, 4791, 4792, 4793, 4794, 4796, 4801, 4803, 4804, 4805, 4806, 4807, 4808, 4809, 4811, 4812, 4813, 4814, 4821, 4923, 4934, 6085, 6086, 6088, 6090, 6094, 6096, 6100, 6108, 6109, 6124);
INSERT INTO dialog_answer_conditions (answer_id, expression) VALUES
    (884, 'Qa!433'),
    (887, 'Qa!433'),
    (888, 'Qa!434'),
    (889, 'Qa!435'),
    (891, 'PO=2109&AO=0'),
    (893, 'PO=2110&AO=0'),
    (895, 'PO=2108&AO=0'),
    (906, 'Qa!436'),
    (911, 'PO=2056&AO=0'),
    (914, 'PO=409&AO=0'),
    (916, 'PO=310&AO=0'),
    (2252, 'Qa!111'),
    (2444, 'AO>0'),
    (2446, 'AR=1&Pa>39&Qa!109'),
    (2451, 'Qa!435'),
    (2457, 'AR=1&Pa>39&Qa!110'),
    (2458, 'Qa!434'),
    (2462, 'AR=1&Pa>39&Qa!111'),
    (2463, 'Qa!109'),
    (2464, 'Qa!110'),
    (2490, 'Qa!438'),
    (2491, 'Qa!437'),
    (2492, 'AR=1&Pa>39&Qa!112'),
    (2493, 'AR=1&Pa>39&Qa!114'),
    (2557, 'AR=2&Pa>59&Qa!120'),
    (2558, 'AO>0'),
    (2559, 'AR=2&Pa>59&Qa!122'),
    (4660, 'AO>0'),
    (4661, 'AO>0'),
    (4663, 'AO>0'),
    (4664, 'AO>0'),
    (4665, 'AO>0'),
    (4666, 'AO>0'),
    (4682, 'Qa=109&Qo!1639'),
    (4688, 'Qo=411'),
    (4689, 'Qa=110'),
    (4695, 'PO=9537'),
    (4698, 'Qa=111&(PO!9537|Qo!2946)'),
    (4699, 'Qa!112'),
    (4701, 'Qa=112&Qo!416'),
    (4702, 'Qa=112&Qo!416'),
    (4703, 'Qa=112&Qo!416'),
    (4704, 'Qa=112&Qo!416'),
    (4705, 'Qa=112&Qo!416'),
    (4707, 'Qo=2949'),
    (4709, 'Qa!114'),
    (4710, 'Qa=114'),
    (4713, 'AR=1&Pa>39&Qa!113'),
    (4714, 'Qa!113'),
    (4717, 'Qo=1630'),
    (4719, 'Qa=113'),
    (4721, 'Qo=1632'),
    (4724, 'Qa!120'),
    (4725, 'Qa=120'),
    (4727, 'Qa=120&Qo=1655'),
    (4730, 'PO=10077&Qo=2963'),
    (4731, 'AR=2&Pa>59&Qa!121'),
    (4732, 'Qa!121'),
    (4735, 'Qo=1659&Qo!1660'),
    (4737, 'Qo=1662'),
    (4738, 'PO=9529'),
    (4787, 'AO>0'),
    (4788, 'AR=2&Pa>59&Qa!123'),
    (4789, 'Qa!123'),
    (4790, 'AO>0'),
    (4791, 'AO>0'),
    (4792, 'AO>0'),
    (4793, 'AR=2&Pa>59&Qa!124'),
    (4794, 'Qa!124'),
    (4796, 'Qo!434'),
    (4801, 'Qo=2968&PO=9531'),
    (4803, 'Qo=2969'),
    (4804, 'AO>0'),
    (4805, 'AR=2&Pa>59&Qa!125'),
    (4806, 'Qa!125'),
    (4807, 'Qa=125&Qo!433'),
    (4808, 'Qo=433&Qo!1676'),
    (4809, 'Qo!1677'),
    (4811, 'Qo=1678'),
    (4812, 'Qa!122'),
    (4813, 'Qa=122'),
    (4814, 'Qa=122'),
    (4821, 'AO>0'),
    (4923, 'AO>0'),
    (4934, 'AO>0'),
    (6085, 'Qa=109&PO!9536'),
    (6086, 'Qa=109&PO=9536'),
    (6088, 'Qa=112&Qo=416&Qo!2950'),
    (6090, 'Qa=112&Qo=2950&Qo=2951&Qo=2952'),
    (6094, 'Qo=1661&Qo!2954'),
    (6096, 'Qa=121&Qo=2955'),
    (6100, 'Qo=1677&Qo!2957'),
    (6108, 'Qo=1657'),
    (6109, 'Qa=109'),
    (6124, 'PO=10103');
DELETE FROM dialog_question_redirects WHERE question_id IN (1191, 1214, 2835, 2840, 2862, 2863, 5554, 5602, 5618, 5651);
INSERT INTO dialog_question_redirects (question_id, position, expression, target_question_id) VALUES
    (1191, 0, 'AO=2&AR=1', 1213),
    (1191, 1, 'AO=2&AR=2', 2912),
    (1191, 2, 'AO=2&AR>2', 2913),
    (1191, 3, 'Ps=1&AO=0&Pa<20', 1192),
    (1191, 4, 'Ps!1', 2831),
    (1191, 5, 'Ps!1|AO!0', 2831),
    (1214, 0, 'AO=6&AR=1', 5710),
    (1214, 1, 'AO=6&AR=2', 5646),
    (1214, 2, 'AO=6&AR>2', 5710),
    (1214, 3, 'Ps=2&AO=0&Pa<20', 1212),
    (1214, 4, 'Ps=1', 1210),
    (1214, 5, 'Ps!2', 1211),
    (1214, 6, 'AO>0', 2861),
    (1214, 7, 'Ps!2|AO!0', 2861),
    (2835, 0, 'AO=4&AR=1', 2836),
    (2835, 1, 'AO=4&AR=2', 2917),
    (2835, 2, 'AO=4&AR>2', 2918),
    (2835, 3, 'Ps=1&AO=0&Pa<20', 1192),
    (2835, 4, 'Ps!1', 2831),
    (2835, 5, 'Ps!1|AO!0', 2831),
    (2840, 0, 'AO=3&AR=1', 2839),
    (2840, 1, 'AO=3&AR=2', 2922),
    (2840, 2, 'AO=3&AR>2', 2923),
    (2840, 3, 'Ps=1&AO=0&Pa<20', 1192),
    (2840, 4, 'Ps!1', 2831),
    (2840, 5, 'Ps!1|AO!0', 2831),
    (2862, 0, 'AO=8&AR=1', 5693),
    (2862, 1, 'AO=8&AR=2', 5660),
    (2862, 2, 'AO=8&AR>2', 5693),
    (2862, 3, 'Ps=2&AO=0&Pa<20', 1212),
    (2862, 4, 'Ps=1', 1210),
    (2862, 5, 'Ps!2', 1211),
    (2862, 6, 'AO>0', 2861),
    (2862, 7, 'Ps!2|AO!0', 2861),
    (2863, 0, 'AO=7&AR=1', 2864),
    (2863, 1, 'AO=7&AR=2', 5648),
    (2863, 2, 'AO=7&AR>2', 2864),
    (2863, 3, 'Ps=2&AO=0&Pa<20', 1212),
    (2863, 4, 'Ps=1', 1210),
    (2863, 5, 'Ps!2', 1211),
    (2863, 6, 'AO>0', 2861),
    (2863, 7, 'Ps!2|AO!0', 2861),
    (5554, 0, 'PS=1', 5604),
    (5602, 0, 'PS=1', 5603),
    (5618, 0, 'PS=1', 5617),
    (5651, 0, 'PS=1', 5653);
INSERT INTO dialog_answer_order_exits (answer_id) VALUES
    (4661);
INSERT INTO quest_specializations (quest_id, specialization_id) VALUES
    (109, 3),
    (110, 14),
    (111, 8),
    (112, 20),
    (113, 30),
    (114, 25),
    (120, 4),
    (121, 9),
    (122, 15),
    (123, 21),
    (124, 26),
    (125, 31),
    (433, 2),
    (434, 7),
    (435, 13),
    (436, 19),
    (437, 24),
    (438, 29);
DELETE FROM npc_quest_greetings WHERE npc_template_id IN (188, 305, 307, 308, 309, 310, 679, 680, 683, 684, 766, 1010, 1042, 1043, 1045, 1046, 1047, 1048, 1049, 1050);
DELETE FROM npc_quest_greetings WHERE quest_id IN (109, 110, 111, 112, 113, 114, 120, 121, 122, 123, 124, 125, 433, 434, 435, 436, 437, 438);
INSERT INTO npc_placements (map_id, cell_id, template_id, orientation) VALUES
    (8320, 239, 1043, 1),
    (8320, 225, 1046, 1),
    (6690, 239, 1047, 1),
    (2875, 239, 1048, 1),
    (8316, 239, 1050, 1),
    (8729, 239, 768, 1),
    (1656, 239, 1049, 1),
    (725, 181, 1049, 1),
    (9785, 224, 1045, 1),
    (12061, 241, 1050, 1),
    (1315, 239, 1050, 1),
    (1129, 239, 1050, 1);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id, step_id, breed_id, min_level, item_template_id, map_id, finished_quest_id, expression) VALUES
    (188, 0, 113, 'ONGOING', 5593, 198, NULL, NULL, NULL, NULL, NULL, NULL),
    (188, 1, 387, 'ONGOING', 1470, 738, NULL, NULL, NULL, NULL, NULL, NULL),
    (305, 0, 109, 'VISITED', 5554, NULL, NULL, NULL, NULL, NULL, 109, NULL),
    (305, 1, 433, 'ONGOING', 1204, 792, NULL, NULL, 2108, NULL, NULL, NULL),
    (305, 2, 433, 'ONGOING', 1199, 792, NULL, NULL, NULL, NULL, NULL, NULL),
    (305, 3, 109, 'ONGOING', 5552, 195, NULL, NULL, NULL, NULL, NULL, NULL),
    (305, 4, 120, 'ONGOING', 5614, 784, NULL, NULL, NULL, NULL, NULL, NULL),
    (307, 0, 433, 'ONGOING', 1205, 792, NULL, NULL, NULL, NULL, NULL, NULL),
    (308, 0, 435, 'ONGOING', 1207, 794, NULL, NULL, NULL, NULL, NULL, NULL),
    (309, 0, 434, 'ONGOING', 1209, 793, NULL, NULL, NULL, NULL, NULL, NULL),
    (310, 0, 123, 'VISITED', 5678, NULL, NULL, NULL, NULL, NULL, 123, NULL),
    (310, 1, 436, 'ONGOING', 1216, 795, NULL, NULL, NULL, NULL, NULL, NULL),
    (310, 2, 112, 'ONGOING', 5582, 200, NULL, NULL, NULL, NULL, NULL, NULL),
    (310, 3, 112, 'ONGOING', 5584, 782, NULL, NULL, NULL, NULL, NULL, NULL),
    (310, 4, 123, 'ONGOING', 5677, 210, NULL, NULL, NULL, NULL, NULL, NULL),
    (679, 0, 110, 'VISITED', 5567, NULL, NULL, NULL, NULL, NULL, 110, NULL),
    (679, 1, 122, 'VISITED', 5676, NULL, NULL, NULL, NULL, NULL, 122, NULL),
    (679, 2, 435, 'ONGOING', 1203, 794, NULL, NULL, 2110, NULL, NULL, NULL),
    (679, 3, 435, 'ONGOING', 1200, 794, NULL, NULL, NULL, NULL, NULL, NULL),
    (679, 4, 110, 'ONGOING', 5559, 196, NULL, NULL, NULL, NULL, NULL, NULL),
    (679, 5, 122, 'ONGOING', 5675, 786, NULL, NULL, NULL, NULL, NULL, NULL),
    (680, 0, 111, 'VISITED', 5574, NULL, NULL, NULL, NULL, NULL, 111, NULL),
    (680, 1, 111, 'ONGOING', 5573, 197, NULL, NULL, NULL, NULL, NULL, 'Qo=1649'),
    (680, 2, 111, 'ONGOING', 5571, 197, NULL, NULL, NULL, NULL, NULL, 'Qo=412'),
    (680, 3, 121, 'ONGOING', 5620, 785, NULL, NULL, NULL, NULL, NULL, 'Qo=1662'),
    (680, 4, 121, 'ONGOING', 6714, 785, NULL, NULL, NULL, NULL, NULL, 'Qo=2954'),
    (680, 5, 121, 'ONGOING', 5620, 785, NULL, NULL, NULL, NULL, NULL, 'Qo=1661'),
    (680, 6, 434, 'ONGOING', 1202, 793, NULL, NULL, 2109, NULL, NULL, NULL),
    (680, 7, 434, 'ONGOING', 1201, 793, NULL, NULL, NULL, NULL, NULL, NULL),
    (680, 8, 111, 'ONGOING', 5569, 197, NULL, NULL, NULL, NULL, NULL, NULL),
    (680, 9, 121, 'ONGOING', 5620, 785, NULL, NULL, NULL, NULL, NULL, NULL),
    (683, 0, 113, 'ONGOING', 6712, 198, NULL, NULL, NULL, NULL, NULL, 'Qo=1631'),
    (683, 1, 438, 'ONGOING', 1215, 797, NULL, NULL, NULL, NULL, NULL, NULL),
    (683, 2, 113, 'ONGOING', 5596, 198, NULL, NULL, NULL, NULL, NULL, NULL),
    (683, 3, 113, 'ONGOING', 5601, 783, NULL, NULL, NULL, NULL, NULL, NULL),
    (683, 4, 125, 'ONGOING', 5663, 208, NULL, NULL, NULL, NULL, NULL, NULL),
    (684, 0, 114, 'VISITED', 5590, NULL, NULL, NULL, NULL, NULL, 114, NULL),
    (684, 1, 124, 'ONGOING', 5658, 209, NULL, NULL, NULL, NULL, NULL, 'Qo=2969'),
    (684, 2, 124, 'ONGOING', 5658, 209, NULL, NULL, NULL, NULL, NULL, 'Qo=1664'),
    (684, 3, 124, 'ONGOING', 5655, 209, NULL, NULL, NULL, NULL, NULL, 'Qo=434'),
    (684, 4, 125, 'ONGOING', 5665, 208, NULL, NULL, NULL, NULL, NULL, 'Qo=1676'),
    (684, 5, 437, 'ONGOING', 1217, 796, NULL, NULL, NULL, NULL, NULL, NULL),
    (684, 6, 114, 'ONGOING', 5586, 199, NULL, NULL, NULL, NULL, NULL, NULL),
    (684, 7, 114, 'ONGOING', 5589, 787, NULL, NULL, NULL, NULL, NULL, NULL),
    (684, 8, 124, 'ONGOING', 5658, 209, NULL, NULL, NULL, NULL, NULL, NULL),
    (766, 0, 110, 'ONGOING', 6777, 196, NULL, NULL, NULL, NULL, NULL, NULL),
    (1010, 0, 110, 'ONGOING', 5555, 196, NULL, NULL, NULL, NULL, NULL, 'Qo=1645'),
    (1010, 1, 109, 'ONGOING', 5555, 195, NULL, NULL, NULL, NULL, NULL, NULL),
    (1010, 2, 113, 'ONGOING', 5595, 198, NULL, NULL, NULL, NULL, NULL, NULL),
    (1010, 3, 113, 'ONGOING', 5555, 783, NULL, NULL, NULL, NULL, NULL, NULL),
    (1042, 0, 109, 'ONGOING', 5576, 195, NULL, NULL, NULL, NULL, NULL, 'Qo=2947'),
    (1042, 1, 112, 'ONGOING', 5576, 200, NULL, NULL, NULL, NULL, NULL, NULL),
    (1043, 0, 114, 'ONGOING', 5587, 787, NULL, NULL, NULL, NULL, NULL, 'Qo=1634&Qo=1635&Qo=1636'),
    (1045, 0, 121, 'ONGOING', 5642, 785, NULL, NULL, NULL, NULL, NULL, 'Qo=1660&Qo!1661'),
    (1045, 1, 121, 'ONGOING', 6715, 785, NULL, NULL, NULL, 9785, NULL, 'Qo=2954'),
    (1046, 0, 124, 'ONGOING', 5651, 209, NULL, NULL, NULL, NULL, NULL, NULL),
    (1047, 0, 110, 'ONGOING', 5558, 196, NULL, NULL, NULL, NULL, NULL, NULL),
    (1048, 0, 110, 'ONGOING', 5563, 196, NULL, NULL, NULL, NULL, NULL, 'Qo=1646'),
    (1048, 1, 109, 'ONGOING', 4756, 195, NULL, NULL, NULL, NULL, NULL, NULL),
    (1049, 0, 120, 'ONGOING', 5610, 784, NULL, NULL, NULL, 1656, NULL, NULL),
    (1049, 1, 120, 'ONGOING', 5613, 784, NULL, NULL, NULL, 725, NULL, NULL),
    (1050, 0, 121, 'ONGOING', 5622, 785, NULL, NULL, NULL, NULL, NULL, 'Qo=2956'),
    (1050, 1, 111, 'ONGOING', 6725, 197, NULL, NULL, NULL, NULL, NULL, NULL),
    (1050, 2, 121, 'ONGOING', 5618, 785, NULL, NULL, NULL, NULL, NULL, NULL),
    (1050, 3, 122, 'ONGOING', 5670, 786, NULL, NULL, NULL, 12061, NULL, 'Qo=1667&Qo!1669'),
    (1050, 4, 122, 'ONGOING', 5672, 786, NULL, NULL, NULL, 1315, NULL, 'Qo=1669&Qo!1671'),
    (1050, 5, 122, 'ONGOING', 5674, 786, NULL, NULL, NULL, 1129, NULL, 'Qo=1671');
UPDATE quest_objectives SET type = 0 WHERE id = 412;
UPDATE quest_objectives SET type = 4 WHERE id = 415;
UPDATE quest_objectives SET type = 0 WHERE id = 433;
UPDATE quest_objectives SET type = 4 WHERE id = 435;
UPDATE quest_objectives SET type = 9, npc_template_id = 310 WHERE id = 436;
UPDATE quest_objectives SET type = 0 WHERE id = 1629;
UPDATE quest_objectives SET type = 3, npc_template_id = 684, item_template_id = 9528, quantity = 1 WHERE id = 1636;
UPDATE quest_objectives SET type = 0 WHERE id = 1639;
UPDATE quest_objectives SET type = 0 WHERE id = 1640;
UPDATE quest_objectives SET type = 0 WHERE id = 1641;
UPDATE quest_objectives SET type = 0 WHERE id = 1642;
UPDATE quest_objectives SET type = 4 WHERE id = 1643;
UPDATE quest_objectives SET type = 0 WHERE id = 1649;
UPDATE quest_objectives SET type = 0 WHERE id = 1650;
UPDATE quest_objectives SET type = 0 WHERE id = 1655;
UPDATE quest_objectives SET type = 4 WHERE id = 1656;
UPDATE quest_objectives SET type = 10, item_template_id = 9531, quantity = 1 WHERE id = 1665;
UPDATE quest_objectives SET type = 6, monster_id = 1233, quantity = 3 WHERE id = 1669;
UPDATE quest_objectives SET type = 6, monster_id = 1233, quantity = 3 WHERE id = 1671;
UPDATE quest_objectives SET type = 0 WHERE id = 1674;
UPDATE quest_objectives SET type = 0 WHERE id = 1675;
UPDATE quest_objectives SET type = 4, item_template_id = 9533, quantity = 1 WHERE id = 1678;
UPDATE quest_objectives SET type = 0 WHERE id = 1680;
UPDATE quest_objectives SET type = 0 WHERE id = 1706;
UPDATE quest_objectives SET type = 0 WHERE id = 1707;
UPDATE quest_objectives SET type = 0 WHERE id = 1708;
UPDATE quest_objectives SET type = 0 WHERE id = 2948;
UPDATE quest_objectives SET type = 4, item_template_id = 1461, quantity = 5 WHERE id = 2951;
UPDATE quest_objectives SET type = 6, monster_id = 799, quantity = 1 WHERE id = 2952;
UPDATE quest_objectives SET type = 0 WHERE id = 2953;
UPDATE quest_objectives SET type = 0 WHERE id = 2957;
UPDATE quest_objectives SET type = 0 WHERE id = 2958;
UPDATE quest_objectives SET type = 0 WHERE id = 2959;
UPDATE quest_objectives SET type = 0 WHERE id = 2960;
UPDATE quest_objectives SET type = 4 WHERE id = 2961;
UPDATE quest_objectives SET type = 10, item_template_id = 10077, quantity = 1 WHERE id = 2963;
UPDATE quest_objectives SET type = 10, item_template_id = 9531, quantity = 1 WHERE id = 2968;
DELETE FROM quest_objective_maps WHERE objective_id IN (415, 435, 1643, 1656, 1665, 1669, 1671, 1678, 2951, 2961, 2963, 2968);
INSERT INTO quest_objective_maps (objective_id, map_id) VALUES
    (415, 8730),
    (435, 11989),
    (1643, 2875),
    (1656, 1656),
    (1665, 12168),
    (1669, 12061),
    (1671, 1315),
    (1678, 45),
    (2951, 7453),
    (2961, 8472),
    (2963, 45),
    (2968, 12168);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES
    (199, 0, 10091, 1);
INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight, availability, drop_condition, condition_value) VALUES
    (650, 9528, 10, 0, 1, 'PERMANENT', 'NONE', NULL),
    (651, 9528, 10, 0, 1, 'PERMANENT', 'NONE', NULL),
    (1067, 10082, 20, 0, 1, 'PERMANENT', 'ONGOING_QUEST', 125);
INSERT INTO npc_sales (npc_template_id, position, item_template_id) VALUES
    (115, 13, 2331);
INSERT INTO npc_sales (npc_template_id, position, item_template_id) VALUES
    (236, 15, 2331);
INSERT INTO npc_sales (npc_template_id, position, item_template_id) VALUES
    (237, 14, 2331);
INSERT INTO npc_sales (npc_template_id, position, item_template_id) VALUES
    (502, 16, 2331);
