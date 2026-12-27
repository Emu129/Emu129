-- Quêtes d'Amakna, d'Astrub et d'Otomaï absentes de la base (EMU129-201), générés par tools/generate_quest_dialogs_migration.py lost_quests.
-- Ne pas modifier à la main : relancer le générateur.

INSERT INTO item_templates (id, type_id, name, level, weight, price) VALUES
    (10786, 24, 'Peau parfaite de Koalak Immature', 1, 1, 10),
    (10787, 24, 'Aile parfaite de Dragodinde Rousse Sauvage', 29, 1, 1),
    (10788, 24, 'Aile parfaite de Dragodinde', 29, 1, 1),
    (10789, 24, 'Poils irritants de Koalak Forestier', 1, 1, 100),
    (10790, 24, 'Os magique de Mama Koalak', 1, 1, 10),
    (10791, 24, 'Poils de Barbe urticants du Warko Marron', 1, 1, 10),
    (10813, 24, 'Liste de noms', 1, 0, 1),
    (10814, 24, 'Caisse pour Pandetté', 1, 0, 1),
    (10815, 24, 'Liquide étrange', 1, 0, 1),
    (10816, 24, 'Pétale Fané de Rose Démoniaque', 1, 0, 1),
    (10817, 24, 'Anti-dépendant', 1, 0, 1),
    (10818, 19, 'Hache de l''initié', 1, 10, 1);
INSERT INTO dialog_questions (id, text) VALUES
    (3064, 'T''es quelqu''un de sérieux et pleins de ressources. Moi, je suis débordé par les travaux au château d''Allister. Je sais que je peux compter sur toi. J''aimerais faire un dîner aux chandelles avec ma belle. Elle adore le poisson.'),
    (3065, 'Nous allons nous régaler ! J''ai pensé à un petit détail pour clôturer la soirée, pourrais-tu me trouver une bague de fiançailles ?'),
    (3066, 'J''ai hâte d''y être, pourrais-tu aller l''inviter de ma part ? 
Elle s''appelle Monabella, elle réside au château d''Allister et flâne souvent sur les quais. Préviens-moi dès qu''elle est disponible.'),
    (3067, 'Elle ne veut toujours pas ? Elle veut que je bouge ? Allister ne supportera jamais que je délaisse les chantiers de rénovation de son château pour de la bagatelle. Bon, bah, essaie avec Verumacha, elle se trouve au port du château d''Allister. Préviens-moi dès qu''elle est disponible.'),
    (3068, 'Je n''ai décidément pas de chance avec les dames. Je préfère que tu invites mon ami Guedin Loursgro du coup. Pense à me ramener un peu de bière à l''occasion.'),
    (3069, 'Vivement la soirée que je déguste du poisson aux chandelles en bonne compagnie.'),
    (3070, 'Manger avec ce gros ballot de Kartier Tremai ? T''es pas le premier messager qu''il m''envoie. Le jour où il viendra lui-même, nous en reparlerons !'),
    (3071, 'Kartier Tremai ? A tous les coups, il a encore été remballé par Monabella. J''en ai assez de manger de la poiscaille ! 
C''est non. Avec un peu de chance, je trouverai un prétendant plus galant, plus carnivore et plus fortuné héhéhé.'),
    (3072, 'Hors de ma vue galopin ! Goujat ! Malotru !'),
    (3073, 'Kartier Tremai me propose encore une bonne biture ? Excellent, nous allons noyer son chagrin et son poisson dans la bière !'),
    (3084, 'Comme tu le sais, je fais dans la contrebande. Le roi Allister a interdit la vente d''aphrodisiaque et de potions de lèche-bottes. Il a peur de faire un arrêt cardiaque au milieu de ses courtisanes ou d''exempter un commerçant de taxes à mon avis.'),
    (3085, 'Génial, il n''y a plus qu''à livrer tout ça. Va voir si Monabella est toujours intéressée.'),
    (3086, 'Elle n''en veut plus la peste ! Essaie avec Haraquiri, le boucher du roi. Je crois qu''il aimerait rentrer dans le coeur du roi afin qu''il augmente ses commandes. S''il la veut vends lui la potion et ramène-moi les Kamas, tu auras ta part dans l''affaire. Ne sois pas en retard, sinon tu subiras mon courroux.'),
    (3087, 'Une affaire rondement menée. Je vais aller boire un peu de lait de cochon avec ma vieille amie Verumacha. Grâce à elle, j''ai pu voir que tu étais quelqu''un de confiance.'),
    (3089, 'Je n''ai point besoin de cela pour plaire à mon roi. Pour le ravir, il me suffit de pointer mon beau minois. Trouve quelqu''un d''autre qui n''a pas mon charisme félin.'),
    (3090, 'Cette potion m''intéresse. Elle me paraît fort utile pour mon commerce. Voici les Kamas. Je sens que les affaires vont décoller et que mes bottes vont être cirées à la bave royale.'),
    (3101, 'Tu t''en es sûrement rendu compte, tout le monde veut me vendre quelque chose ou voir mes fesses. En fait, ce que je veux moi, c''est juste une petite maison où je pourrais vivre loin de tous ces tracas avec un être qui me serait cher.'),
    (3102, 'Merci de vouloir aider une pauvre courtisane. J''aimerais tant habiter dans une jolie petite maison isolée loin de la cour. Gemfé Labelle m''a parlé d''une ancienne planque à lui. Tu devrais aller le voir pour lui demander si je peux y vivre.'),
    (3103, 'Quoi ? Habiter avec lui dans cet endroit glauque qui sent la patate pourrie, il se prend pour qui ce vieux taulard ? 
Trouve plutôt son ancienne planque et reviens me la décrire.'),
    (3104, 'Cela a l''air très beau, je vais pouvoir fortifier mon teint, cependant c''est loin de la région. Ramène-moi une Dragodinde docile. Pense aussi à trouver de l''huile de tournesol que je puisse oindre mon corps délicat. Merci, tu seras un chou.'),
    (3105, 'Il ne me manque plus que mon être cher. Un familier doux et ronronnant fera l''affaire. Je veux un Chacha tout blanc comme moi. Trouve-m''en six que je choisisse le plus blanc.'),
    (3106, 'Merci pour tous tes services, je parais un peu capricieuse comme ça mais si je disais oui à tout le monde, je serais obliger de courir partout comme toi et mon métabolisme ne le supporterait pas.'),
    (3107, 'Olalala, ce que tu peux être lent, mes prétendants auraient déjà finit cette petite chose que je te demande.'),
    (3108, 'Lors de sa dernière visite au port de Madrestam, le roi Allister a dit de moi que même les sirènes enviaient ma beauté.'),
    (3109, 'Ma vieille planque ? Elle est située dans le nord ouest de la montagne des Eleveurs au bord des lacs enchantés. C''est un bel endroit bucolique et romantique, il est parfait pour roucouler avec sa douce. Je laisse ma planque à qui l''habitera. Personnellement, je préfère les murs de ma prison. Monabella pourrait venir y habiter avec moi d''ailleurs plutôt que d''aller vivre dans cette région à moustiques. Héhéhé...'),
    (3164, 'Ramène-moi quelques ingrédients que je puisse terminer ma potion.'),
    (3331, 'Bon, je vais vous la faire courte: j''ai besoin de morceaux de Kaliptus et de Koalaks.'),
    (3333, 'J''aime faire des affaires avec toi. N''hésite pas à revenir me voir.'),
    (3334, 'Tu ne devrais pas traîner dans Astrub. Va à Koalak et ramène-moi les ressources que je recherche.'),
    (3337, 'Comme je suis content de te voir ! Nous allons encore pouvoir oeuvrer ensemble. Toi à gambader dans la nature, moi à confectionner toutes sortes de chose... Se balader en pleine nature... Tu as vraiment le beau rôle. Enfin, voilà la liste de ce qu''il me faut. J''attends ton retour avec impatience.'),
    (3338, 'Tu es quelqu''un de confiance, n''hésite pas à revenir me voir !'),
    (3339, 'J''ai besoin de quelques morceaux de Koalaks. Tu te sens prêt ?'),
    (3340, 'C''est exactement ce que j''attendais. Tiens ! pour te dédommager de tes efforts'),
    (3425, 'Vous n''avez pas vu mes enfants ? Ils sont tellement joueurs.'),
    (3426, 'J''ai beaucoup de travail, c''est ma femme qui s''occupe des enfants.'),
    (3431, 'Merci, Merci beaucoup, allez parler à ma femme, Madame El.'),
    (3433, 'Vraiment ? Comme c''est gentil à vous ! Les enfants jouaient autour de la fontaine du village. Je discutais avec une amie et quelques instants après ils avaient disparus. Je les ai cherchés partout. J''ai tellement peur pour eux.'),
    (3434, 'Les enfants El ? non je ne les ai pas vus.'),
    (3435, 'Hans et Gret, oui, je crois que je les ai aperçus, ils jouaient avec le petit Jorg Dy.'),
    (3437, 'Il faut que j''aille faire un tour au marché. Les aventuriers vendent tellement de belles choses.'),
    (3438, 'Hans y m''a dit qu''il voulait attraper une dragodinde, oui m''sieur ! Même qu''il m''a dit qu''il a trouvé une cabane dans la forêt que personne d''autre ne connaît.'),
    (3440, 'Des enfants ? non, je n''ai pas vu d''enfants depuis bien longtemps. Et pourtant j''aime les enfants, beaucoup...'),
    (3441, 'Et bien si deux enfants ce sont aventurés par ici, je ne les ai pas vus !'),
    (3442, 'Par le caramel trop cuit, je suis bien bête parfois. Mais ça ne change rien. J''ai enfermé les enfants dans un endroit connu de moi seule. Si tu fais ce que je dis, peut-être libérerai-je ces marmots. J''ai vraiment besoin de déguster un met savoureux, trouve de quoi contenter ma faim ou je me rabats sur les enfants.'),
    (3443, 'Plat unique ? Y a Bougnette, mais personne sait faire. Sinon, Filtounga, très rare. Même gloutovore pas finir. Moi pas avoir recette. Vous demander Mouss Bouff. Lui avoir recette.'),
    (3444, 'Toi vouloir manger quelque chose ?'),
    (3445, 'La recette de la Filtounga ? Et pourquoi devrai-je vous donner ce livre ?'),
    (3446, 'Je veux bien vous croire, utilisez ma recette, mais ramenez-la moi une fois que vous aurez fini s''il vous plaît.'),
    (3447, 'La Filtounga est une recette un peu riche mais tellement délicieuse.'),
    (3448, 'Vous avoir recette ? Ca bien ! Vous allez chercher ingrédients, moi cuisiner.'),
    (3449, 'Moi avoir ingrédients, moi préparer recette, toi attendre.'),
    (3450, 'Vous me rapportez mon livre, c''est très aimable à vous.'),
    (3452, 'Filtounga finie, vous mangez !'),
    (3453, 'Qu''est-ce donc que ce plat étrange... Mais c''est très fameux... *crunch*, *miam*, *burp*, *rooooooooooot*, délichieux, je n''ai pas aussi bien mangé depuis... en fait, je ne me souviens pas avoir jamais dégusté quelque chose d''aussi bon. Je tiendrai parole mais que je ne les revois jamais dans les parages.'),
    (3482, 'Seul au monde, pov''Krazybwork abandonné.'),
    (3483, 'Allez, réessayons, tapez plus fort cette fois !'),
    (3484, 'Que faites vous dans mon trou ? Vous aussi votre mère est fêlée ? La mienne, Bworkcelhaine m''a jeté ici.'),
    (3485, 'Merci, c''est parce que j''ai mangé trop de Goblins Rouges pendant la bataille de Bworkdrift. J''étais dans le camp des Goblins Blancs. 
'),
    (3487, 'La bataille de Bworkdrift fut une chaude affaire, huit jours à patauger dans l''sang des camarades, plus de 300 morts rien que dans mon régiment, mon meilleur ami, le Kaptain Bluebitt a eu les yeux arrachés par une bille de fronde. Mon adjoint, le Sergent Malbaret, a agonisé trois jours à mes cotés, les deux jambes coupées nettes par une hache trooll...'),
    (3488, 'Notre Bworklonel Planbworksek a eu le ventre ouvert par un sortilège. Il a commandé la charge les tripes à l''air. Son ordonnance les lui portait dans une bassine. De temps en temps... Ah, ah, ah... Le brave gobelin en laissait tomber un bout sur le sol, et le vieux... Ah, ah, ah... Lui passait un de ces savons.'),
    (3489, 'Ca c''est la routine pour un Bwork, le plus dur ce fut de devoir manger du Goblin pour survivre car nos morts avaient déjà été dévorés par nos Troolls. Si vous pouviez me rendre débile à nouveau, ce serait chouette. Je vous offrirais les bottes Gobtroteurs de feu Planbworksek. 
 
'),
    (3490, 'Bonne idée ! Cependant, je dois me défendre, mon honneur de vétéran Bwork ne pourrait souffrir que je ne réplique pas. 
'),
    (3491, 'Moâ mal teté, *baille en se frottant le crâne* moâ chercher môman.'),
    (3502, 'Gâtrooll et gratrooll contre pleins (remue ses doigts et ses orteils crasseux) de pisse Bwork !'),
    (3520, 'Moâ devenir magobelin, moâ trop fort !'),
    (3521, 'Moâ premier magobelin !'),
    (3522, 'Le sort Demâhût !'),
    (3523, 'Si gobelin devenir magicien, gobelin plus être esclave des Bworks !'),
    (3524, 'Titi doit devenir premier magobelin.'),
    (3525, 'Mon fils très fort ! Premier magegobelin.'),
    (3526, 'Amène Gâtrooll, Gratrooll, la cape rouge et Titi te suivra. Guide le à Bworknroll.'),
    (3527, 'Toâ traverser village des Bworks et être vivant ! Toâ fort ! Toâ aider gobelin.'),
    (3528, 'Fils aîné, Gobincarnat devenir premier mage gobelin. Donne Gâtrooll, Gratrooll, une cape rouge et mon Titi à Bworknroll. Il vit dans garde miam miam des rats.'),
    (3529, 'Tu voyages avec un gobelin beau à kroker !'),
    (3530, 'Voici des Kamas, je vais le fourrer avec le gâtrooll et le cuire dans la gratrooll avant de le dévorer à pleine dents, puis je me nettoierais les babines dans cette cape à cause de tout ce bon gras qui tache.'),
    (3532, 'Un disciple gobelin ? Pourquoi pas ! Je vais le former rapidement. De toute manière son cerveau ne devrait pas accepter beaucoup de sorts. '),
    (4154, 'Mon fils, Jean Nauh, mon petit wabbit adoré, il est coincé dans ce laboratoire abandonné, et je ne sais pas comment l''aider, il ne veut plus revenir et je n''ose pas aller le chercher moi-même, j''ai trop peur des créatures que je pourrais y trouver. 
Pouvez-vous y aller à ma place ?'),
    (4155, 'Alors avez-vous trouvé mon petit wabbit ? Comment va-t-il ?'),
    (4156, 'Grâce à vous je sais pourquoi mon fils voulait s''écarter de moi, j''ai bien compris la leçon, et plus jamais je ne l''appellerai, mon petit wabbit, je l''appellerai, mon petit boufton à partir de maintenant, je suis certain qu''il appréciera ! '),
    (4157, 'Je me suis enfermé dans cette cachette car je ne supporte plus mon père. Rendez-vous compte, il m''appelle "Mon wabbit". Ce n''est pas facile à accepter lorsqu''on s''appelle déjà Jean Nauh ! Je n''ai jamais supporté mon nom, mais si en plus il me ridiculise devant toutes mes copines avec cet horrible sobriquet, je ne pourrai jamais concrétiser la moindre relation amoureuse ! 
Si mon père pouvait comprendre ça, je pense que j''accepterais de le revoir. 
Pouvez-vous lui expliquer ce qui me tracasse ?'),
    (7552, 'Moi ? J''ai été envoyé ici par le Grandapan en personne. 
C''est triste mais un mal étrange frappe le village de Pandala. La diversité des boissons de l''île est menacée, car de plus en plus de Pandawas ne boivent plus qu''une seule et unique boisson. Après une longue enquête, nous avons découvert que ce mal est apparu quelques semaines après l''érection de la statue, ce qui a fait exploser de rage la déesse. C''est ce qui explique ma présence ici. 
D''ailleurs, puisque tu viens d''arriver, je te conseille de faire attention et si tu découvres quoi que ce soit qui puisse être en rapport avec le mal étrange dont je viens de te parler, préviens-moi.'),
    (7553, 'Bonjour, je suis ravie de te voir. 
J''ai besoin de femmes débrouillardes dans ton genre pour m''aider dans mes affaires. Je peux te proposer un travail simple et bien payé, mais tu devras te montrer discrète et ne pas poser de questions. 
Qu''en dis-tu ?'),
    (7554, 'C''est dommage, je suis sûre que nous pourrions faire de grandes choses ensemble. Enfin... 
Je ne vais pas te forcer la main, mais si tu changes d''avis, tu sais où me trouver.'),
    (7555, 'Parfait, je vois que nous sommes sur la même longueur d''onde. 
Je n''ai pas envie que notre conversation s''ébruite, alors rejoins-moi dans ma maison. Elle se trouve au sud de la statue du dieu Iop, à proximité de l''hôtel de vente des bricoleurs. 
Je préfère que tu évites de passer par la porte principale. Utilise plutôt la porte de derrière, elle est plus discrète et cachée par un tas de caisses. 
Je t''en dirai davantage lorsque tu m''auras rejointe.'),
    (7556, 'Je n''aime pas trop discuter en public.'),
    (7557, 'Tu as été rapide. Ca tombe bien, car ton travail va consister à apporter un colis au village d''Akwadala dans les plus brefs délais. Je veux que tu te rendes là-bas pour livrer une caisse à Pandetté, il te payera après réception du colis.'),
    (7558, 'Le contenu de cette caisse ne te regarde pas. Contente-toi de la livrer à bon port et tu seras récompensé pour tes efforts.'),
    (7559, 'Que fais-tu encore ici ? Tu devrais déjà être parti !'),
    (7560, 'File, tu vas me faire repérer.'),
    (7561, 'Si tu veux mon avis, tu t''es mis dans de sales draps... mais nous devons pouvoir tirer avantage de la situation. 
As-tu la liste avec toi ?'),
    (7562, 'Je connais plusieurs de ces personnes, ce sont des marchands de boissons des différents villages de l''île de Pandala. 
Montre-moi cette caisse. Ca te dérange si je l''ouvre ? Non ? Tant mieux. 
Qu''est-ce que... Regarde-moi toutes ces fioles, as-tu une idée de ce qu''elle peuvent contenir ? 
Je vais garder cette caisse pendant que toi, tu vas apporter une fiole au Mage Ax. Il travaille à l''atelier des alchimistes, tu n''auras aucun mal à le trouver. Donne-lui la fiole et demande-lui d''en analyser le contenu, puis rapporte-moi les résultats de son analyse.'),
    (7563, 'Tu veux que j''analyse le contenu de cette fiole parce que tu es incapable de le faire toi-même ? 
Bon, j''accepte pour cette fois, mais que ça ne devienne pas une habitude, compris ?'),
    (7564, 'C''est du jus de ouassingue distillé. Cette boisson est interdite dans toutes les cités du monde civilisé car elle crée chez le buveur un important phénomène de dépendance. 
Maintenant que tu as eu ce que tu voulais, va enquiquiner quelqu''un d''autre.'),
    (7565, 'Mmh, je commence à y voir clair. Des contrebandiers vendent du jus de ouassingue aux marchands les moins scrupuleux, qui le mélange à leurs boissons. Grâce à la dépendance qui s''ensuit, ces marchands se créent une clientèle fidèle. C''est inadmissible, le Grandapan sera hors de lui lorsqu''il apprendra ce qui se passe ! 
J''ai entendu dire que Nibé Lulle, l''Eniripsa de l''hôtel de vente des alchimistes, était un alchimiste hors pair. 
Va le voir et demande lui s''il existe un antidote à la dépendance au jus de ouassingue.'),
    (7566, 'Je peux vous préparer ça mais je suis à court de pétales fanés de Rose Démoniaque. Pendant que vous allez m''en chercher un, je vais préparer le reste de l''antidote.'),
    (7567, 'Je mets ma préparation dans la fiole, j''ajoute le pétale et je mélange. 
Voilà, ça devrait faire l''affaire. Si l''antidote fonctionne, je pourrai sans problème en créer en plus grande quantité.'),
    (7568, 'Je vais livrer cet antidote au Grandapan sur le champ. S''il fonctionne, les Pandawas te devront une fière chandelle. 
Quant aux marchands peu scrupuleux ayant fait usage du jus de ouassingue, ils seront punis comme il se doit. 
Puisque tu as si bien oeuvré pour notre cause, pourquoi ne pas te rendre sur l''île de Pandala ? L''assistant Shaman est un bon ami, il t''aidera à prendre tes repères.'),
    (7602, 'Passe ton chemin, cloporte.');
INSERT INTO npc_templates (id, name, gfx_id, scale_x, scale_y, gender, greeting_question_id) VALUES
    (742, 'Monabella', 71, 100, 100, 1, 3108),
    (821, 'Paindep', 1101, 100, 100, 1, 3440),
    (826, 'Mouss Bouff', 30, 100, 100, 0, 3447),
    (831, 'Krazybwork', 1004, 100, 100, 0, 3482),
    (837, 'Plastik Gobelait', 9090, 100, 100, 0, 3524),
    (838, 'Titi Gobelait', 9090, 100, 100, 0, 3523),
    (841, 'Mulou Grankrok', 1069, 100, 100, 0, NULL),
    (932, 'Jean Nauh', 40, 100, 100, 0, 4157),
    (1225, 'Sel Dawa', 120, 100, 100, 0, 7552),
    (1227, 'Phil Arthur', 40, 100, 100, 0, 7602);
INSERT INTO quests (id, name) VALUES
    (133, 'Kartier Tremai se met à table'),
    (135, 'La potion de lèche-bottes'),
    (137, 'La belle ermite'),
    (129, 'A la recherche de l''éleveur'),
    (148, 'Epicerie fine'),
    (149, 'Course polaire'),
    (150, 'Charger la mule'),
    (158, 'Ca est frugal, une fois'),
    (164, 'Bienvenue au Krazybwork saloon'),
    (167, 'Titi Gobelait le magobelin '),
    (237, 'Le fils caché'),
    (493, 'Des racines et des ouailles.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES
    (228, 133, 0, 'Un belle table', 4000, 4000),
    (229, 133, 1, 'Un anneau au dessert', 8500, 3000),
    (230, 133, 2, 'Une bague pour Monabella', 2500, 0),
    (231, 133, 3, 'Kartier Tremai se rabbat sur Verumacha', 2500, 0),
    (232, 133, 4, 'Kartier Tremai préfère trinquer avec un ami', 7500, 3000),
    (240, 135, 0, 'Les ingrédients de la potion de lèche-bottes', 6000, 6000),
    (241, 135, 1, 'Une potion de lèche-bottes pour une laitchieuse', 7500, 689),
    (242, 135, 2, 'Une potion de lèche-bottes pour une affaire juteuse', 16500, 1000),
    (246, 137, 0, 'Prison  et agence immobilière', 20000, 0),
    (247, 137, 1, 'Paillote', 50000, 0),
    (248, 137, 2, 'Monture et huile pour les vacances', 140000, 5000),
    (249, 137, 3, 'Un chacha pour une chieuchieuse', 150000, 5000),
    (220, 129, 0, 'La caverne du Koulosse', 0, 0),
    (264, 148, 0, 'Une liste chargée', 30000, 0),
    (265, 149, 0, 'Une livraison alambiquée', 120000, 6000),
    (266, 150, 0, 'Une dernière course pour Koka', 350000, 11000),
    (308, 158, 0, 'Une mère affolée', 0, 0),
    (309, 158, 1, 'Le tour du village', 35000, 0),
    (310, 158, 2, 'La petite cabane dans la forêt', 25000, 0),
    (311, 158, 3, 'Un plat unique', 75000, 0),
    (312, 158, 4, 'Au fourneau !', 115000, 5000),
    (313, 158, 5, 'Les ingrédients', 115000, 0),
    (314, 158, 6, 'Restauration rapide', 15000, 0),
    (315, 158, 7, 'Service express', 0, 0),
    (316, 158, 8, 'La libération', 120000, 0),
    (322, 164, 0, 'Krazybwork veut redevenir débile.', 0, 500),
    (328, 167, 0, 'Chaperonner Titi', 0, 0),
    (375, 167, 1, 'Comme vous avez de grandes dents.', 0, 0),
    (376, 167, 2, 'Inscription.', 0, 0),
    (374, 167, 3, 'Titi a sa bourse d''étude.', 0, 0),
    (428, 237, 0, 'A la recherche du fils caché', 30000, 1000),
    (1056, 493, 0, 'La vie facile.', 0, 0),
    (1057, 493, 1, 'Une vie compliquée.', 0, 0),
    (1058, 493, 2, 'On en viendra tous à bout.', 3000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES
    (474, 228, 0, 0, NULL, NULL, NULL, 1),
    (475, 228, 1, 0, NULL, NULL, NULL, 1),
    (473, 228, 2, 0, NULL, NULL, NULL, 1),
    (477, 228, 3, 0, NULL, NULL, NULL, 1),
    (478, 228, 4, 0, NULL, NULL, NULL, 1),
    (630, 228, 5, 0, NULL, NULL, NULL, 1),
    (479, 229, 0, 0, NULL, NULL, NULL, 1),
    (480, 230, 0, 0, NULL, NULL, NULL, 1),
    (486, 230, 1, 0, NULL, NULL, NULL, 1),
    (481, 231, 0, 0, NULL, NULL, NULL, 1),
    (487, 231, 1, 0, NULL, NULL, NULL, 1),
    (482, 232, 0, 0, NULL, NULL, NULL, 1),
    (483, 232, 1, 0, NULL, NULL, NULL, 1),
    (497, 240, 0, 0, NULL, NULL, NULL, 1),
    (498, 240, 1, 0, NULL, NULL, NULL, 1),
    (500, 240, 2, 0, NULL, NULL, NULL, 1),
    (503, 240, 3, 0, NULL, NULL, NULL, 1),
    (504, 241, 0, 0, NULL, NULL, NULL, 1),
    (505, 241, 1, 0, NULL, NULL, NULL, 1),
    (506, 242, 0, 0, NULL, NULL, NULL, 1),
    (507, 242, 1, 0, NULL, NULL, NULL, 1),
    (516, 246, 0, 0, NULL, NULL, NULL, 1),
    (517, 246, 1, 0, NULL, NULL, NULL, 1),
    (518, 247, 0, 0, NULL, NULL, NULL, 1),
    (519, 247, 1, 0, NULL, NULL, NULL, 1),
    (520, 248, 0, 0, NULL, NULL, NULL, 1),
    (521, 248, 1, 0, NULL, NULL, NULL, 1),
    (522, 249, 0, 0, NULL, NULL, NULL, 1),
    (456, 220, 0, 0, NULL, NULL, NULL, 1),
    (553, 264, 0, 0, NULL, NULL, NULL, 1),
    (554, 264, 1, 0, NULL, NULL, NULL, 1),
    (555, 264, 2, 0, NULL, NULL, NULL, 1),
    (558, 265, 0, 0, NULL, NULL, NULL, 1),
    (559, 265, 1, 0, NULL, NULL, NULL, 1),
    (560, 265, 2, 0, NULL, NULL, NULL, 1),
    (3515, 265, 3, 0, NULL, NULL, NULL, 1),
    (3516, 265, 4, 0, NULL, NULL, NULL, 1),
    (562, 266, 0, 0, NULL, NULL, NULL, 1),
    (563, 266, 1, 0, NULL, NULL, NULL, 1),
    (564, 266, 2, 0, NULL, NULL, NULL, 1),
    (635, 308, 0, 0, NULL, NULL, NULL, 1),
    (636, 309, 0, 0, NULL, NULL, NULL, 1),
    (637, 309, 1, 0, NULL, NULL, NULL, 1),
    (638, 309, 2, 0, NULL, NULL, NULL, 1),
    (639, 310, 0, 0, NULL, NULL, NULL, 1),
    (643, 310, 1, 0, NULL, NULL, NULL, 1),
    (640, 311, 0, 0, NULL, NULL, NULL, 1),
    (641, 311, 1, 0, NULL, NULL, NULL, 1),
    (642, 312, 0, 0, NULL, NULL, NULL, 1),
    (644, 313, 0, 0, NULL, NULL, NULL, 1),
    (645, 313, 1, 0, NULL, NULL, NULL, 1),
    (646, 313, 2, 0, NULL, NULL, NULL, 1),
    (647, 313, 3, 0, NULL, NULL, NULL, 1),
    (648, 313, 4, 0, NULL, NULL, NULL, 1),
    (649, 313, 5, 0, NULL, NULL, NULL, 1),
    (650, 313, 6, 0, NULL, NULL, NULL, 1),
    (651, 313, 7, 0, NULL, NULL, NULL, 1),
    (652, 313, 8, 0, NULL, NULL, NULL, 1),
    (653, 313, 9, 0, NULL, NULL, NULL, 1),
    (654, 313, 10, 0, NULL, NULL, NULL, 1),
    (655, 313, 11, 0, NULL, NULL, NULL, 1),
    (656, 313, 12, 0, NULL, NULL, NULL, 1),
    (657, 313, 13, 0, NULL, NULL, NULL, 1),
    (658, 313, 14, 0, NULL, NULL, NULL, 1),
    (659, 313, 15, 0, NULL, NULL, NULL, 1),
    (660, 314, 0, 0, NULL, NULL, NULL, 1),
    (661, 315, 0, 0, NULL, NULL, NULL, 1),
    (662, 316, 0, 0, NULL, NULL, NULL, 1),
    (674, 322, 0, 0, NULL, NULL, NULL, 1),
    (697, 322, 1, 0, NULL, NULL, NULL, 1),
    (689, 328, 0, 0, NULL, NULL, NULL, 1),
    (690, 328, 1, 0, NULL, NULL, NULL, 1),
    (694, 328, 2, 0, NULL, NULL, NULL, 1),
    (817, 375, 0, 0, NULL, NULL, NULL, 1),
    (815, 375, 1, 0, NULL, NULL, NULL, 1),
    (816, 376, 0, 0, NULL, NULL, NULL, 1),
    (814, 374, 0, 0, NULL, NULL, NULL, 1),
    (969, 428, 0, 0, NULL, NULL, NULL, 1),
    (970, 428, 1, 0, NULL, NULL, NULL, 1),
    (3517, 1056, 0, 0, NULL, NULL, NULL, 1),
    (3518, 1056, 1, 0, NULL, NULL, NULL, 1),
    (3519, 1056, 2, 0, NULL, NULL, NULL, 1),
    (3520, 1056, 3, 0, NULL, NULL, NULL, 1),
    (3521, 1057, 0, 0, NULL, NULL, NULL, 1),
    (3522, 1057, 1, 0, NULL, NULL, NULL, 1),
    (3523, 1057, 2, 0, NULL, NULL, NULL, 1),
    (3524, 1058, 0, 0, NULL, NULL, NULL, 1),
    (3525, 1058, 1, 0, NULL, NULL, NULL, 1),
    (3526, 1058, 2, 0, NULL, NULL, NULL, 1),
    (3527, 1058, 3, 0, NULL, NULL, NULL, 1),
    (3528, 1058, 4, 0, NULL, NULL, NULL, 1);
UPDATE npc_templates SET greeting_question_id = 4565 WHERE id = 432;
UPDATE npc_templates SET greeting_question_id = 3437 WHERE id = 822;
UPDATE npc_templates SET greeting_question_id = 3444 WHERE id = 825;
UPDATE npc_templates SET greeting_question_id = 3502 WHERE id = 836;
UPDATE npc_templates SET greeting_question_id = 4154 WHERE id = 930;
UPDATE npc_templates SET greeting_question_id = 7556 WHERE id = 1226;
DELETE FROM dialog_question_answers WHERE question_id IN (2030, 3064, 3070, 3071, 3073, 3084, 3101, 3160, 3331, 3337, 3339, 3432, 3440, 3441, 3442, 3445, 3483, 3484, 3485, 3487, 3488, 3489, 3490, 3521, 3522, 3525, 3526, 3527, 3529, 3532, 4154, 4155, 4157, 7552, 7553, 7557, 7561, 7563, 7566, 7602);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (2030, 0, 7539),
    (2030, 1, 1952),
    (3064, 0, 2726),
    (3070, 0, 2727),
    (3071, 0, 2728),
    (3073, 0, 2734),
    (3084, 0, 2732),
    (3084, 1, 2733),
    (3101, 0, 2737),
    (3101, 1, 2738),
    (3160, 0, 2782),
    (3160, 1, 5488),
    (3160, 2, 5492),
    (3331, 0, 2976),
    (3331, 1, 2977),
    (3337, 0, 2978),
    (3337, 1, 2979),
    (3339, 0, 3004),
    (3339, 1, 3005),
    (3432, 0, 3041),
    (3440, 0, 3043),
    (3441, 0, 3044),
    (3442, 0, 3045),
    (3442, 1, 3046),
    (3445, 0, 3047),
    (3483, 0, 3071),
    (3484, 0, 3066),
    (3485, 0, 3075),
    (3487, 0, 3076),
    (3488, 0, 3087),
    (3489, 0, 3078),
    (3490, 0, 3071),
    (3521, 0, 3102),
    (3522, 0, 3103),
    (3525, 0, 3109),
    (3526, 0, 3108),
    (3527, 0, 3105),
    (3527, 1, 3106),
    (3527, 2, 3107),
    (3529, 0, 3104),
    (3529, 1, 3110),
    (3532, 0, 3101),
    (4154, 0, 3643),
    (4155, 0, 3643),
    (4157, 0, 3644),
    (7552, 0, 7534),
    (7552, 1, 7538),
    (7552, 2, 7541),
    (7553, 0, 7531),
    (7553, 1, 7529),
    (7557, 0, 7533),
    (7561, 0, 7535),
    (7563, 0, 7537),
    (7566, 0, 7540),
    (7602, 0, 7631),
    (7602, 1, 7633);
DELETE FROM dialog_answer_cost_items WHERE answer_id IN (2726, 2727, 2728, 2732, 2733, 2734, 2737, 2738, 2782, 2976, 2977, 2978, 2979, 3004, 3005, 3039, 3041, 3043, 3044, 3045, 3046, 3047, 3066, 3071, 3075, 3076, 3078, 3087, 3101, 3102, 3103, 3104, 3105, 3106, 3107, 3108, 3109, 3110, 3643, 3644, 7529, 7531, 7533, 7534, 7535, 7537, 7538, 7539, 7540, 7541, 7631, 7633);
DELETE FROM dialog_answer_costs WHERE answer_id IN (2726, 2727, 2728, 2732, 2733, 2734, 2737, 2738, 2782, 2976, 2977, 2978, 2979, 3004, 3005, 3039, 3041, 3043, 3044, 3045, 3046, 3047, 3066, 3071, 3075, 3076, 3078, 3087, 3101, 3102, 3103, 3104, 3105, 3106, 3107, 3108, 3109, 3110, 3643, 3644, 7529, 7531, 7533, 7534, 7535, 7537, 7538, 7539, 7540, 7541, 7631, 7633);
DELETE FROM dialog_answer_effects WHERE answer_id IN (2726, 2727, 2728, 2732, 2733, 2734, 2737, 2738, 2782, 2976, 2977, 2978, 2979, 3004, 3005, 3039, 3041, 3043, 3044, 3045, 3046, 3047, 3066, 3071, 3075, 3076, 3078, 3087, 3101, 3102, 3103, 3104, 3105, 3106, 3107, 3108, 3109, 3110, 3643, 3644, 7529, 7531, 7533, 7534, 7535, 7537, 7538, 7539, 7540, 7541, 7631, 7633);
DELETE FROM dialog_answer_rewards WHERE answer_id IN (2726, 2727, 2728, 2732, 2733, 2734, 2737, 2738, 2782, 2976, 2977, 2978, 2979, 3004, 3005, 3039, 3041, 3043, 3044, 3045, 3046, 3047, 3066, 3071, 3075, 3076, 3078, 3087, 3101, 3102, 3103, 3104, 3105, 3106, 3107, 3108, 3109, 3110, 3643, 3644, 7529, 7531, 7533, 7534, 7535, 7537, 7538, 7539, 7540, 7541, 7631, 7633);
DELETE FROM dialog_answer_quests WHERE answer_id IN (2726, 2727, 2728, 2732, 2733, 2734, 2737, 2738, 2782, 2976, 2977, 2978, 2979, 3004, 3005, 3039, 3041, 3043, 3044, 3045, 3046, 3047, 3066, 3071, 3075, 3076, 3078, 3087, 3101, 3102, 3103, 3104, 3105, 3106, 3107, 3108, 3109, 3110, 3643, 3644, 7529, 7531, 7533, 7534, 7535, 7537, 7538, 7539, 7540, 7541, 7631, 7633);
DELETE FROM dialog_answer_fights WHERE answer_id IN (2726, 2727, 2728, 2732, 2733, 2734, 2737, 2738, 2782, 2976, 2977, 2978, 2979, 3004, 3005, 3039, 3041, 3043, 3044, 3045, 3046, 3047, 3066, 3071, 3075, 3076, 3078, 3087, 3101, 3102, 3103, 3104, 3105, 3106, 3107, 3108, 3109, 3110, 3643, 3644, 7529, 7531, 7533, 7534, 7535, 7537, 7538, 7539, 7540, 7541, 7631, 7633);
DELETE FROM dialog_answer_experience WHERE answer_id IN (2726, 2727, 2728, 2732, 2733, 2734, 2737, 2738, 2782, 2976, 2977, 2978, 2979, 3004, 3005, 3039, 3041, 3043, 3044, 3045, 3046, 3047, 3066, 3071, 3075, 3076, 3078, 3087, 3101, 3102, 3103, 3104, 3105, 3106, 3107, 3108, 3109, 3110, 3643, 3644, 7529, 7531, 7533, 7534, 7535, 7537, 7538, 7539, 7540, 7541, 7631, 7633);
DELETE FROM dialog_answer_jobs WHERE answer_id IN (2726, 2727, 2728, 2732, 2733, 2734, 2737, 2738, 2782, 2976, 2977, 2978, 2979, 3004, 3005, 3039, 3041, 3043, 3044, 3045, 3046, 3047, 3066, 3071, 3075, 3076, 3078, 3087, 3101, 3102, 3103, 3104, 3105, 3106, 3107, 3108, 3109, 3110, 3643, 3644, 7529, 7531, 7533, 7534, 7535, 7537, 7538, 7539, 7540, 7541, 7631, 7633);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (2726, 0, 'CLOSE', NULL, NULL, NULL),
    (2727, 0, 'CLOSE', NULL, NULL, NULL),
    (2728, 0, 'ASK_QUESTION', 3072, NULL, NULL),
    (2732, 0, 'ASK_QUESTION', 3164, NULL, NULL),
    (2733, 0, 'CLOSE', NULL, NULL, NULL),
    (2734, 0, 'CLOSE', NULL, NULL, NULL),
    (2737, 0, 'ASK_QUESTION', 3102, NULL, NULL),
    (2738, 0, 'CLOSE', NULL, NULL, NULL),
    (2782, 0, 'CLOSE', NULL, NULL, NULL),
    (2976, 0, 'CLOSE', NULL, NULL, NULL),
    (2977, 0, 'CLOSE', NULL, NULL, NULL),
    (2978, 0, 'CLOSE', NULL, NULL, NULL),
    (2979, 0, 'CLOSE', NULL, NULL, NULL),
    (3004, 0, 'CLOSE', NULL, NULL, NULL),
    (3005, 0, 'CLOSE', NULL, NULL, NULL),
    (3039, 0, 'ASK_QUESTION', 3431, NULL, NULL),
    (3041, 0, 'ASK_QUESTION', 3433, NULL, NULL),
    (3043, 0, 'ASK_QUESTION', 3441, NULL, NULL),
    (3044, 0, 'ASK_QUESTION', 3442, NULL, NULL),
    (3045, 0, 'CLOSE', NULL, NULL, NULL),
    (3046, 0, 'CLOSE', NULL, NULL, NULL),
    (3047, 0, 'ASK_QUESTION', 3446, NULL, NULL),
    (3066, 0, 'ASK_QUESTION', 3485, NULL, NULL),
    (3071, 0, 'CLOSE', NULL, NULL, NULL),
    (3075, 0, 'ASK_QUESTION', 3487, NULL, NULL),
    (3076, 0, 'ASK_QUESTION', 3488, NULL, NULL),
    (3078, 0, 'ASK_QUESTION', 3490, NULL, NULL),
    (3087, 0, 'ASK_QUESTION', 3489, NULL, NULL),
    (3101, 0, 'CLOSE', NULL, NULL, NULL),
    (3102, 0, 'ASK_QUESTION', 3522, NULL, NULL),
    (3103, 0, 'CLOSE', NULL, NULL, NULL),
    (3104, 0, 'CLOSE', NULL, NULL, NULL),
    (3105, 0, 'CLOSE', NULL, NULL, NULL),
    (3106, 0, 'ASK_QUESTION', 3528, NULL, NULL),
    (3107, 0, 'ASK_QUESTION', 3528, NULL, NULL),
    (3108, 0, 'CLOSE', NULL, NULL, NULL),
    (3109, 0, 'CLOSE', NULL, NULL, NULL),
    (3110, 0, 'ASK_QUESTION', 3530, NULL, NULL),
    (3643, 0, 'TELEPORT', NULL, 11254, 210),
    (3644, 0, 'TELEPORT', NULL, 10620, 225),
    (7529, 0, 'ASK_QUESTION', 7554, NULL, NULL),
    (7531, 0, 'ASK_QUESTION', 7555, NULL, NULL),
    (7533, 0, 'ASK_QUESTION', 7558, NULL, NULL),
    (7534, 0, 'ASK_QUESTION', 7561, NULL, NULL),
    (7535, 0, 'ASK_QUESTION', 7562, NULL, NULL),
    (7537, 0, 'ASK_QUESTION', 7564, NULL, NULL),
    (7538, 0, 'ASK_QUESTION', 7565, NULL, NULL),
    (7539, 0, 'ASK_QUESTION', 7566, NULL, NULL),
    (7540, 0, 'ASK_QUESTION', 7567, NULL, NULL),
    (7541, 0, 'ASK_QUESTION', 7568, NULL, NULL),
    (7631, 0, 'CLOSE', NULL, NULL, NULL),
    (7633, 0, 'CLOSE', NULL, NULL, NULL);
INSERT INTO dialog_answer_costs (answer_id, kamas, unless_owned_item_id, refused_question_id, own_currency) VALUES
    (3047, 0, 8497, NULL, 0),
    (3101, 0, NULL, NULL, 0),
    (3110, 0, NULL, NULL, 0),
    (7535, 0, NULL, NULL, 0),
    (7537, 0, NULL, NULL, 0),
    (7540, 0, NULL, NULL, 0),
    (7541, 0, NULL, NULL, 0);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed, from_level) VALUES
    (3101, 8519, 1, 1, 1),
    (3101, 8520, 1, 1, 1),
    (3101, 8521, 1, 1, 1),
    (3110, 8519, 1, 1, 1),
    (3110, 8520, 1, 1, 1),
    (3110, 8521, 1, 1, 1),
    (7535, 10813, 1, 1, 1),
    (7535, 10814, 1, 1, 1),
    (7537, 10815, 1, 1, 1),
    (7540, 10816, 1, 1, 1),
    (7541, 10817, 1, 1, 1);
INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity, kamas) VALUES
    (3047, 0, 8497, 1, NULL),
    (7535, 0, 10815, 1, NULL),
    (7540, 0, 10817, 1, NULL),
    (3106, 0, NULL, NULL, 1573),
    (3110, 0, NULL, NULL, 10000);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES
    (2726, 0, 'START_QUEST', 133, NULL),
    (2732, 0, 'START_QUEST', 135, NULL),
    (2737, 0, 'START_QUEST', 137, NULL),
    (2782, 0, 'START_QUEST', 129, NULL),
    (2976, 0, 'START_QUEST', 148, NULL),
    (2978, 0, 'START_QUEST', 149, NULL),
    (3004, 0, 'START_QUEST', 150, NULL),
    (3039, 0, 'START_QUEST', 158, NULL),
    (3078, 0, 'START_QUEST', 164, NULL),
    (3106, 0, 'START_QUEST', 167, NULL),
    (3107, 0, 'START_QUEST', 167, NULL),
    (3643, 0, 'START_QUEST', 237, NULL),
    (7531, 0, 'START_QUEST', 493, NULL),
    (3041, 1, 'COMPLETE_OBJECTIVE', NULL, 635),
    (3045, 1, 'COMPLETE_OBJECTIVE', NULL, 643),
    (3047, 1, 'COMPLETE_OBJECTIVE', NULL, 641),
    (3101, 1, 'COMPLETE_OBJECTIVE', NULL, 816),
    (3109, 1, 'COMPLETE_OBJECTIVE', NULL, 814),
    (3110, 1, 'COMPLETE_OBJECTIVE', NULL, 814),
    (3644, 1, 'COMPLETE_OBJECTIVE', NULL, 969),
    (7531, 1, 'COMPLETE_OBJECTIVE', NULL, 3517),
    (7531, 2, 'COMPLETE_OBJECTIVE', NULL, 3518),
    (7535, 1, 'COMPLETE_OBJECTIVE', NULL, 3523),
    (7537, 1, 'COMPLETE_OBJECTIVE', NULL, 3524),
    (7538, 1, 'COMPLETE_OBJECTIVE', NULL, 3525),
    (7539, 1, 'COMPLETE_OBJECTIVE', NULL, 3526),
    (7540, 1, 'COMPLETE_OBJECTIVE', NULL, 3527),
    (7541, 1, 'COMPLETE_OBJECTIVE', NULL, 3528);
INSERT INTO dialog_answer_fights (answer_id, position, monster_id, grade) VALUES
    (3046, 0, 948, 1),
    (3071, 0, 950, 1),
    (3104, 0, 1006, 1),
    (7631, 0, 2784, 1);
DELETE FROM dialog_answer_conditions WHERE answer_id IN (2726, 2782, 3041, 3043, 3644, 7534, 7538, 7539, 7540, 7541, 7631);
INSERT INTO dialog_answer_conditions (answer_id, expression) VALUES
    (2726, 'Qa!133&Qf!133'),
    (2782, 'Qa!129&Qf!129'),
    (3041, 'Qa=158'),
    (3043, 'Qa=158'),
    (3644, 'Qa=237'),
    (7534, 'PO=10813'),
    (7538, 'Qa=493&Qo=3524&Qo!3525'),
    (7539, 'Qa=493&Qo=3525&Qo!3526'),
    (7540, 'PO=10816'),
    (7541, 'PO=10817'),
    (7631, 'PO=10814');
INSERT INTO dialog_answer_quest_steps (answer_id, step_id) VALUES
    (3110, 374);
DELETE FROM npc_quest_greetings WHERE npc_template_id IN (486, 726, 739, 740, 742, 743, 744, 745, 746, 808, 819, 820, 821, 822, 823, 824, 825, 826, 831, 833, 837, 838, 841, 930, 1226);
DELETE FROM npc_quest_greetings WHERE quest_id IN (133, 135, 137, 148, 149, 150, 158, 164, 167, 237, 493);
DELETE FROM npc_placements WHERE template_id = 1226 AND map_id = 7554;
INSERT INTO npc_placements (map_id, cell_id, template_id, orientation) VALUES
    (918, 254, 742, 1),
    (10232, 109, 821, 1),
    (10243, 168, 826, 1),
    (6148, 218, 825, 1),
    (951, 224, 822, 1),
    (10244, 239, 831, 1),
    (10245, 144, 837, 1),
    (10245, 132, 838, 1),
    (9470, 239, 841, 1),
    (11541, 398, 932, 1),
    (10620, 239, 930, 1),
    (7461, 239, 1225, 1),
    (7408, 239, 1226, 1),
    (7552, 239, 1226, 1),
    (7428, 209, 1227, 1),
    (10248, 239, 836, 1),
    (752, 224, 422, 1),
    (731, 128, 423, 1),
    (753, 239, 424, 1),
    (724, 128, 426, 1),
    (744, 181, 418, 1),
    (50, 239, 432, 1),
    (9589, 239, 769, 1),
    (6196, 225, 325, 1),
    (6259, 239, 349, 1),
    (6259, 224, 350, 1),
    (6171, 224, 348, 1);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id, step_id, breed_id, min_level, item_template_id, map_id, finished_quest_id, expression) VALUES
    (486, 0, 493, 'ONGOING', 7566, 1058, NULL, NULL, NULL, NULL, NULL, 'Qo=3526&Qo!3527'),
    (486, 1, 493, 'ONGOING', 2030, 1058, NULL, NULL, NULL, NULL, NULL, 'Qo=3525&Qo!3526'),
    (486, 2, 8, 'VISITED', 2041, 25, NULL, NULL, NULL, NULL, NULL, NULL),
    (486, 3, 8, 'VISITED', 2050, 41, NULL, NULL, NULL, NULL, NULL, NULL),
    (486, 4, 16, 'VISITED', 1999, 47, NULL, NULL, NULL, NULL, NULL, NULL),
    (486, 5, 21, 'VISITED', 2055, 61, NULL, NULL, NULL, NULL, NULL, NULL),
    (486, 6, 21, 'VISITED', 2055, 62, NULL, NULL, NULL, NULL, NULL, NULL),
    (486, 7, 21, 'VISITED', 2056, 63, NULL, NULL, NULL, NULL, NULL, NULL),
    (486, 8, 25, 'VISITED', 2227, 78, NULL, NULL, NULL, NULL, NULL, NULL),
    (486, 9, 37, 'VISITED', 2015, 90, NULL, NULL, NULL, NULL, NULL, NULL),
    (486, 10, 8, 'ONGOING', 2041, 25, NULL, NULL, NULL, NULL, NULL, NULL),
    (486, 11, 8, 'ONGOING', 2159, 41, NULL, NULL, NULL, NULL, NULL, NULL),
    (486, 12, 16, 'ONGOING', 2005, 46, NULL, NULL, NULL, NULL, NULL, NULL),
    (486, 13, 25, 'ONGOING', 2226, 78, NULL, NULL, NULL, NULL, NULL, NULL),
    (726, 0, 493, 'ONGOING', 7563, 1058, NULL, NULL, NULL, NULL, NULL, 'PO=10815'),
    (726, 1, 304, 'ONGOING', 4618, 526, NULL, NULL, NULL, NULL, NULL, NULL),
    (726, 2, 304, 'ONGOING', 4602, 938, NULL, NULL, NULL, NULL, NULL, NULL),
    (726, 3, 304, 'ONGOING', 4603, 939, NULL, NULL, NULL, NULL, NULL, NULL),
    (726, 4, 126, 'VISITED', 2967, 214, NULL, NULL, NULL, NULL, NULL, NULL),
    (726, 5, 126, 'ONGOING', 2967, 214, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 0, 133, 'VISITED', 3069, NULL, NULL, NULL, NULL, NULL, 133, NULL),
    (739, 1, 133, 'VISITED', 3065, 229, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 2, 133, 'VISITED', 3066, 230, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 3, 133, 'VISITED', 3067, 231, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 4, 133, 'VISITED', 3068, 232, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 5, 133, 'ONGOING', 3064, 228, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 6, 133, 'ONGOING', 3065, 229, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 7, 133, 'ONGOING', 3066, 230, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 8, 133, 'ONGOING', 3067, 231, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 9, 133, 'ONGOING', 3068, 232, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 10, 133, 'AVAILABLE', 3064, NULL, NULL, NULL, NULL, NULL, 132, NULL),
    (739, 11, 133, 'FINISHED', 3069, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 12, 279, 'ONGOING', 3057, 495, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 13, 132, 'VISITED', 3061, NULL, NULL, NULL, NULL, NULL, 132, NULL),
    (739, 14, 132, 'VISITED', 3058, 225, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 15, 132, 'VISITED', 3059, 226, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 16, 132, 'VISITED', 3060, 227, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 17, 132, 'ONGOING', 3062, 224, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 18, 132, 'ONGOING', 3062, 225, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 19, 132, 'ONGOING', 3062, 226, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 20, 132, 'ONGOING', 3062, 227, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 21, 132, 'AVAILABLE', 3057, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 22, 132, 'FINISHED', 3063, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (740, 0, 135, 'VISITED', 3090, 242, NULL, NULL, NULL, NULL, NULL, NULL),
    (740, 1, 139, 'VISITED', 3054, NULL, NULL, NULL, NULL, NULL, 139, NULL),
    (740, 2, 139, 'ONGOING', 3055, 253, NULL, NULL, NULL, NULL, NULL, NULL),
    (740, 3, 139, 'AVAILABLE', 3053, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (740, 4, 139, 'FINISHED', 3056, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (742, 0, 137, 'VISITED', 3106, NULL, NULL, NULL, NULL, NULL, 137, NULL),
    (742, 1, 133, 'VISITED', 3070, 230, NULL, NULL, NULL, NULL, NULL, NULL),
    (742, 2, 135, 'VISITED', 3089, 241, NULL, NULL, NULL, NULL, NULL, NULL),
    (742, 3, 137, 'VISITED', 3103, 247, NULL, NULL, NULL, NULL, NULL, NULL),
    (742, 4, 137, 'VISITED', 3104, 248, NULL, NULL, NULL, NULL, NULL, NULL),
    (742, 5, 137, 'VISITED', 3105, 249, NULL, NULL, NULL, NULL, NULL, NULL),
    (742, 6, 137, 'ONGOING', 3102, 246, NULL, NULL, NULL, NULL, NULL, NULL),
    (742, 7, 137, 'ONGOING', 3103, 247, NULL, NULL, NULL, NULL, NULL, NULL),
    (742, 8, 137, 'ONGOING', 3107, 248, NULL, NULL, NULL, NULL, NULL, NULL),
    (742, 9, 137, 'ONGOING', 3107, 249, NULL, NULL, NULL, NULL, NULL, NULL),
    (742, 10, 137, 'AVAILABLE', 3101, NULL, NULL, NULL, NULL, NULL, NULL, 'Qf=133&Qf=135'),
    (743, 0, 133, 'VISITED', 3071, 231, NULL, NULL, NULL, NULL, NULL, NULL),
    (743, 1, 279, 'ONGOING', 3080, 495, NULL, NULL, NULL, NULL, NULL, NULL),
    (743, 2, 134, 'VISITED', 3076, 236, NULL, NULL, NULL, NULL, NULL, NULL),
    (743, 3, 134, 'VISITED', 3077, 237, NULL, NULL, NULL, NULL, NULL, NULL),
    (743, 4, 134, 'VISITED', 3078, 238, NULL, NULL, NULL, NULL, NULL, NULL),
    (743, 5, 134, 'VISITED', 3079, 239, NULL, NULL, NULL, NULL, NULL, NULL),
    (743, 6, 134, 'ONGOING', 3075, 235, NULL, NULL, NULL, NULL, NULL, NULL),
    (743, 7, 134, 'ONGOING', 3076, 236, NULL, NULL, NULL, NULL, NULL, NULL),
    (743, 8, 134, 'ONGOING', 3077, 237, NULL, NULL, NULL, NULL, NULL, NULL),
    (743, 9, 134, 'ONGOING', 3078, 238, NULL, NULL, NULL, NULL, NULL, NULL),
    (743, 10, 134, 'AVAILABLE', 3074, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (743, 11, 134, 'FINISHED', 3079, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (744, 0, 133, 'VISITED', 3073, NULL, NULL, NULL, NULL, NULL, 133, NULL),
    (744, 1, 133, 'VISITED', 3073, 232, NULL, NULL, NULL, NULL, NULL, NULL),
    (744, 2, 136, 'VISITED', 3098, NULL, NULL, NULL, NULL, NULL, 136, NULL),
    (744, 3, 136, 'VISITED', 3096, 243, NULL, NULL, NULL, NULL, NULL, NULL),
    (744, 4, 136, 'VISITED', 3097, 244, NULL, NULL, NULL, NULL, NULL, NULL),
    (744, 5, 136, 'ONGOING', 3093, 245, NULL, NULL, NULL, NULL, NULL, NULL),
    (744, 6, 136, 'ONGOING', 3099, 243, NULL, NULL, NULL, NULL, NULL, NULL),
    (744, 7, 136, 'ONGOING', 3097, 244, NULL, NULL, NULL, NULL, NULL, NULL),
    (744, 8, 136, 'AVAILABLE', 3092, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (744, 9, 136, 'FINISHED', 3100, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (745, 0, 135, 'VISITED', 3087, NULL, NULL, NULL, NULL, NULL, 135, NULL),
    (745, 1, 135, 'VISITED', 3085, 241, NULL, NULL, NULL, NULL, NULL, NULL),
    (745, 2, 135, 'VISITED', 3086, 242, NULL, NULL, NULL, NULL, NULL, NULL),
    (745, 3, 135, 'ONGOING', 3164, 240, NULL, NULL, NULL, NULL, NULL, NULL),
    (745, 4, 135, 'ONGOING', 3085, 241, NULL, NULL, NULL, NULL, NULL, NULL),
    (745, 5, 135, 'ONGOING', 3086, 242, NULL, NULL, NULL, NULL, NULL, NULL),
    (745, 6, 135, 'AVAILABLE', 3084, NULL, NULL, NULL, NULL, NULL, 134, NULL),
    (745, 7, 135, 'FINISHED', 3087, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (745, 8, 279, 'ONGOING', 3088, 495, NULL, NULL, NULL, NULL, NULL, NULL),
    (745, 9, 134, 'VISITED', 3083, NULL, NULL, NULL, NULL, NULL, 134, NULL),
    (745, 10, 134, 'VISITED', 3081, 237, NULL, NULL, NULL, NULL, NULL, NULL),
    (745, 11, 134, 'VISITED', 3082, 238, NULL, NULL, NULL, NULL, NULL, NULL),
    (745, 12, 134, 'ONGOING', 3081, 237, NULL, NULL, NULL, NULL, NULL, NULL),
    (745, 13, 134, 'FINISHED', 3088, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (746, 0, 137, 'VISITED', 3109, 246, NULL, NULL, NULL, NULL, NULL, NULL),
    (746, 1, 138, 'VISITED', 3110, 251, NULL, NULL, NULL, NULL, NULL, NULL),
    (746, 2, 138, 'VISITED', 3111, 252, NULL, NULL, NULL, NULL, NULL, NULL),
    (746, 3, 138, 'ONGOING', 3110, 251, NULL, NULL, NULL, NULL, NULL, NULL),
    (746, 4, 138, 'ONGOING', 3111, 252, NULL, NULL, NULL, NULL, NULL, NULL),
    (746, 5, 138, 'FINISHED', 3112, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (808, 0, 148, 'VISITED', 3333, NULL, NULL, NULL, NULL, NULL, 148, NULL),
    (808, 1, 149, 'VISITED', 3338, NULL, NULL, NULL, NULL, NULL, 149, NULL),
    (808, 2, 150, 'VISITED', 3340, NULL, NULL, NULL, NULL, NULL, 150, NULL),
    (808, 3, 148, 'ONGOING', 3334, 264, NULL, NULL, NULL, NULL, NULL, NULL),
    (808, 4, 149, 'ONGOING', 3334, 265, NULL, NULL, NULL, NULL, NULL, NULL),
    (808, 5, 150, 'ONGOING', 3334, 266, NULL, NULL, NULL, NULL, NULL, NULL),
    (808, 6, 148, 'AVAILABLE', 3331, NULL, NULL, 65, NULL, NULL, NULL, NULL),
    (808, 7, 149, 'AVAILABLE', 3337, NULL, NULL, 65, NULL, NULL, 148, NULL),
    (808, 8, 150, 'AVAILABLE', 3339, NULL, NULL, 85, NULL, NULL, 149, NULL),
    (819, 0, 158, 'ONGOING', 3431, 308, NULL, NULL, NULL, NULL, NULL, NULL),
    (819, 1, 158, 'ONGOING', 3431, 309, NULL, NULL, NULL, NULL, NULL, NULL),
    (819, 2, 158, 'ONGOING', 3431, 310, NULL, NULL, NULL, NULL, NULL, NULL),
    (819, 3, 158, 'ONGOING', 3431, 311, NULL, NULL, NULL, NULL, NULL, NULL),
    (819, 4, 158, 'ONGOING', 3431, 312, NULL, NULL, NULL, NULL, NULL, NULL),
    (819, 5, 158, 'ONGOING', 3431, 313, NULL, NULL, NULL, NULL, NULL, NULL),
    (819, 6, 158, 'ONGOING', 3431, 314, NULL, NULL, NULL, NULL, NULL, NULL),
    (819, 7, 158, 'ONGOING', 3431, 315, NULL, NULL, NULL, NULL, NULL, NULL),
    (819, 8, 158, 'ONGOING', 3431, 316, NULL, NULL, NULL, NULL, NULL, NULL),
    (819, 9, 158, 'FINISHED', 3426, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (820, 0, 158, 'ONGOING', 3433, 309, NULL, NULL, NULL, NULL, NULL, NULL),
    (820, 1, 158, 'FINISHED', 3425, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (821, 0, 158, 'VISITED', 3453, NULL, NULL, NULL, NULL, NULL, 158, NULL),
    (822, 0, 158, 'VISITED', 3435, 309, NULL, NULL, NULL, NULL, NULL, NULL),
    (822, 1, 158, 'VISITED', 3435, 310, NULL, NULL, NULL, NULL, NULL, NULL),
    (823, 0, 158, 'VISITED', 3434, 309, NULL, NULL, NULL, NULL, NULL, NULL),
    (823, 1, 158, 'VISITED', 3434, 310, NULL, NULL, NULL, NULL, NULL, NULL),
    (824, 0, 158, 'VISITED', 3438, 309, NULL, NULL, NULL, NULL, NULL, NULL),
    (824, 1, 158, 'VISITED', 3438, 310, NULL, NULL, NULL, NULL, NULL, NULL),
    (825, 0, 158, 'VISITED', 3443, 311, NULL, NULL, NULL, NULL, NULL, NULL),
    (825, 1, 158, 'VISITED', 3448, 313, NULL, NULL, NULL, NULL, NULL, NULL),
    (825, 2, 158, 'VISITED', 3449, 314, NULL, NULL, NULL, NULL, NULL, NULL),
    (825, 3, 158, 'VISITED', 3452, 316, NULL, NULL, NULL, NULL, NULL, NULL),
    (825, 4, 158, 'ONGOING', 3443, 311, NULL, NULL, NULL, NULL, NULL, NULL),
    (825, 5, 158, 'ONGOING', 3448, 313, NULL, NULL, NULL, NULL, NULL, NULL),
    (825, 6, 158, 'ONGOING', 3449, 314, NULL, NULL, NULL, NULL, NULL, NULL),
    (826, 0, 158, 'VISITED', 3450, 315, NULL, NULL, NULL, NULL, NULL, NULL),
    (826, 1, 158, 'ONGOING', 3445, 311, NULL, NULL, NULL, NULL, NULL, NULL),
    (831, 0, 164, 'VISITED', 3491, NULL, NULL, NULL, NULL, NULL, 164, NULL),
    (831, 1, 164, 'ONGOING', 3483, 322, NULL, NULL, NULL, NULL, NULL, NULL),
    (831, 2, 164, 'AVAILABLE', 3484, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (833, 0, 167, 'ONGOING', 3532, 376, NULL, NULL, NULL, NULL, NULL, NULL),
    (833, 1, 166, 'VISITED', 3517, NULL, NULL, NULL, NULL, NULL, 166, NULL),
    (833, 2, 161, 'VISITED', 4095, 327, NULL, NULL, NULL, NULL, NULL, NULL),
    (833, 3, 166, 'VISITED', 3513, 325, NULL, NULL, NULL, NULL, NULL, NULL),
    (833, 4, 166, 'VISITED', 3515, 326, NULL, NULL, NULL, NULL, NULL, NULL),
    (833, 5, 161, 'ONGOING', 4095, 327, NULL, NULL, NULL, NULL, NULL, NULL),
    (833, 6, 166, 'ONGOING', 3511, 324, NULL, NULL, NULL, NULL, NULL, NULL),
    (833, 7, 166, 'ONGOING', 3512, 325, NULL, NULL, NULL, NULL, NULL, NULL),
    (833, 8, 166, 'ONGOING', 3514, 326, NULL, NULL, NULL, NULL, NULL, NULL),
    (833, 9, 166, 'AVAILABLE', 3507, NULL, NULL, NULL, NULL, NULL, 161, NULL),
    (833, 10, 166, 'FINISHED', 3505, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (837, 0, 167, 'VISITED', 3526, 375, NULL, NULL, NULL, NULL, NULL, NULL),
    (837, 1, 167, 'ONGOING', 3528, 328, NULL, NULL, NULL, NULL, NULL, NULL),
    (837, 2, 167, 'ONGOING', 3526, 375, NULL, NULL, NULL, NULL, NULL, NULL),
    (837, 3, 167, 'ONGOING', 3526, 376, NULL, NULL, NULL, NULL, NULL, NULL),
    (837, 4, 167, 'ONGOING', 3525, 374, NULL, NULL, NULL, NULL, NULL, NULL),
    (837, 5, 167, 'AVAILABLE', 3527, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (837, 6, 167, 'FINISHED', 3525, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (838, 0, 167, 'ONGOING', 3520, 375, NULL, NULL, NULL, NULL, NULL, NULL),
    (838, 1, 167, 'ONGOING', 3520, 376, NULL, NULL, NULL, NULL, NULL, NULL),
    (838, 2, 167, 'FINISHED', 3521, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (841, 0, 167, 'ONGOING', 3529, 375, NULL, NULL, NULL, NULL, NULL, NULL),
    (930, 0, 237, 'VISITED', 4156, NULL, NULL, NULL, NULL, NULL, 237, NULL),
    (930, 1, 237, 'ONGOING', 4155, 428, NULL, NULL, NULL, NULL, NULL, NULL),
    (930, 2, 237, 'FINISHED', 4156, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (1226, 0, 493, 'VISITED', 7557, 1057, NULL, NULL, NULL, NULL, NULL, NULL),
    (1226, 1, 493, 'ONGOING', 7560, 1057, NULL, NULL, NULL, 7408, NULL, NULL),
    (1226, 2, 493, 'ONGOING', 7559, 1057, NULL, NULL, NULL, 7552, NULL, NULL),
    (1226, 3, 493, 'AVAILABLE', 7553, NULL, NULL, NULL, NULL, 7408, NULL, NULL);
UPDATE quest_objectives SET type = 4 WHERE id = 456;
UPDATE quest_objectives SET type = 3, npc_template_id = 739, item_template_id = 309, quantity = 6 WHERE id = 473;
UPDATE quest_objectives SET type = 3, npc_template_id = 739, item_template_id = 1811, quantity = 8 WHERE id = 474;
UPDATE quest_objectives SET type = 3, npc_template_id = 739, item_template_id = 1809, quantity = 2 WHERE id = 475;
UPDATE quest_objectives SET type = 3, npc_template_id = 739, item_template_id = 743, quantity = 2 WHERE id = 477;
UPDATE quest_objectives SET type = 3, npc_template_id = 739, item_template_id = 468, quantity = 2 WHERE id = 478;
UPDATE quest_objectives SET type = 2, npc_template_id = 739, item_template_id = 1501, quantity = 1 WHERE id = 479;
UPDATE quest_objectives SET type = 2, npc_template_id = 742, item_template_id = 1501, quantity = 1 WHERE id = 480;
UPDATE quest_objectives SET type = 1, npc_template_id = 743 WHERE id = 481;
UPDATE quest_objectives SET type = 3, npc_template_id = 739, item_template_id = 351, quantity = 12 WHERE id = 482;
UPDATE quest_objectives SET type = 1, npc_template_id = 744 WHERE id = 483;
UPDATE quest_objectives SET type = 9, npc_template_id = 739 WHERE id = 486;
UPDATE quest_objectives SET type = 9, npc_template_id = 739 WHERE id = 487;
UPDATE quest_objectives SET type = 3, npc_template_id = 745, item_template_id = 7906, quantity = 3 WHERE id = 497;
UPDATE quest_objectives SET type = 3, npc_template_id = 745, item_template_id = 309, quantity = 6 WHERE id = 498;
UPDATE quest_objectives SET type = 3, npc_template_id = 745, item_template_id = 1798, quantity = 6 WHERE id = 500;
UPDATE quest_objectives SET type = 3, npc_template_id = 745, item_template_id = 300, quantity = 10 WHERE id = 503;
UPDATE quest_objectives SET type = 2, npc_template_id = 742, item_template_id = 8480, quantity = 1 WHERE id = 504;
UPDATE quest_objectives SET type = 9, npc_template_id = 745 WHERE id = 505;
UPDATE quest_objectives SET type = 3, npc_template_id = 740, item_template_id = 8480, quantity = 1 WHERE id = 506;
UPDATE quest_objectives SET type = 9, npc_template_id = 745 WHERE id = 507;
UPDATE quest_objectives SET type = 1, npc_template_id = 746 WHERE id = 516;
UPDATE quest_objectives SET type = 9, npc_template_id = 742 WHERE id = 517;
UPDATE quest_objectives SET type = 4 WHERE id = 518;
UPDATE quest_objectives SET type = 9, npc_template_id = 742 WHERE id = 519;
UPDATE quest_objectives SET type = 3, npc_template_id = 742, item_template_id = 389, quantity = 6 WHERE id = 520;
UPDATE quest_objectives SET type = 3, npc_template_id = 742, item_template_id = 7809, quantity = 1 WHERE id = 521;
UPDATE quest_objectives SET type = 3, npc_template_id = 742, item_template_id = 7414, quantity = 6 WHERE id = 522;
UPDATE quest_objectives SET type = 3, npc_template_id = 808, item_template_id = 7904, quantity = 2 WHERE id = 553;
UPDATE quest_objectives SET type = 3, npc_template_id = 808, item_template_id = 7903, quantity = 2 WHERE id = 554;
UPDATE quest_objectives SET type = 3, npc_template_id = 808, item_template_id = 10786, quantity = 2 WHERE id = 555;
UPDATE quest_objectives SET type = 3, npc_template_id = 808, item_template_id = 2598, quantity = 5 WHERE id = 558;
UPDATE quest_objectives SET type = 3, npc_template_id = 808, item_template_id = 2599, quantity = 5 WHERE id = 559;
UPDATE quest_objectives SET type = 3, npc_template_id = 808, item_template_id = 2179, quantity = 10 WHERE id = 560;
UPDATE quest_objectives SET type = 3, npc_template_id = 808, item_template_id = 10789, quantity = 2 WHERE id = 562;
UPDATE quest_objectives SET type = 3, npc_template_id = 808, item_template_id = 10790, quantity = 1 WHERE id = 563;
UPDATE quest_objectives SET type = 3, npc_template_id = 808, item_template_id = 10791, quantity = 1 WHERE id = 564;
UPDATE quest_objectives SET type = 3, npc_template_id = 739, item_template_id = 2309, quantity = 5 WHERE id = 630;
UPDATE quest_objectives SET type = 0 WHERE id = 635;
UPDATE quest_objectives SET type = 1, npc_template_id = 823 WHERE id = 636;
UPDATE quest_objectives SET type = 1, npc_template_id = 822 WHERE id = 637;
UPDATE quest_objectives SET type = 1, npc_template_id = 824 WHERE id = 638;
UPDATE quest_objectives SET type = 4 WHERE id = 639;
UPDATE quest_objectives SET type = 1, npc_template_id = 825 WHERE id = 640;
UPDATE quest_objectives SET type = 0 WHERE id = 641;
UPDATE quest_objectives SET type = 9, npc_template_id = 825 WHERE id = 642;
UPDATE quest_objectives SET type = 0 WHERE id = 643;
UPDATE quest_objectives SET type = 3, npc_template_id = 825, item_template_id = 381, quantity = 20 WHERE id = 644;
UPDATE quest_objectives SET type = 3, npc_template_id = 825, item_template_id = 400, quantity = 10 WHERE id = 645;
UPDATE quest_objectives SET type = 3, npc_template_id = 825, item_template_id = 1930, quantity = 3 WHERE id = 646;
UPDATE quest_objectives SET type = 3, npc_template_id = 825, item_template_id = 1959, quantity = 2 WHERE id = 647;
UPDATE quest_objectives SET type = 3, npc_template_id = 825, item_template_id = 287, quantity = 20 WHERE id = 648;
UPDATE quest_objectives SET type = 3, npc_template_id = 825, item_template_id = 2253, quantity = 4 WHERE id = 649;
UPDATE quest_objectives SET type = 3, npc_template_id = 825, item_template_id = 390, quantity = 1 WHERE id = 650;
UPDATE quest_objectives SET type = 3, npc_template_id = 825, item_template_id = 1736, quantity = 2 WHERE id = 651;
UPDATE quest_objectives SET type = 3, npc_template_id = 825, item_template_id = 2331, quantity = 3 WHERE id = 652;
UPDATE quest_objectives SET type = 3, npc_template_id = 825, item_template_id = 537, quantity = 5 WHERE id = 653;
UPDATE quest_objectives SET type = 3, npc_template_id = 825, item_template_id = 1974, quantity = 3 WHERE id = 654;
UPDATE quest_objectives SET type = 3, npc_template_id = 825, item_template_id = 1975, quantity = 4 WHERE id = 655;
UPDATE quest_objectives SET type = 3, npc_template_id = 825, item_template_id = 598, quantity = 2 WHERE id = 656;
UPDATE quest_objectives SET type = 3, npc_template_id = 825, item_template_id = 600, quantity = 3 WHERE id = 657;
UPDATE quest_objectives SET type = 3, npc_template_id = 825, item_template_id = 7149, quantity = 10 WHERE id = 658;
UPDATE quest_objectives SET type = 3, npc_template_id = 825, item_template_id = 7046, quantity = 1 WHERE id = 659;
UPDATE quest_objectives SET type = 3, npc_template_id = 826, item_template_id = 8497, quantity = 1 WHERE id = 660;
UPDATE quest_objectives SET type = 9, npc_template_id = 825 WHERE id = 661;
UPDATE quest_objectives SET type = 3, npc_template_id = 821, item_template_id = 8508, quantity = 1 WHERE id = 662;
UPDATE quest_objectives SET type = 6, monster_id = 950, quantity = 1 WHERE id = 674;
UPDATE quest_objectives SET type = 2, npc_template_id = 837, item_template_id = 8519, quantity = 1 WHERE id = 689;
UPDATE quest_objectives SET type = 2, npc_template_id = 837, item_template_id = 8520, quantity = 1 WHERE id = 690;
UPDATE quest_objectives SET type = 2, npc_template_id = 837, item_template_id = 8521, quantity = 1 WHERE id = 694;
UPDATE quest_objectives SET type = 9, npc_template_id = 831 WHERE id = 697;
UPDATE quest_objectives SET type = 0 WHERE id = 814;
UPDATE quest_objectives SET type = 6, monster_id = 1006, quantity = 1 WHERE id = 815;
UPDATE quest_objectives SET type = 0 WHERE id = 816;
UPDATE quest_objectives SET type = 4 WHERE id = 817;
UPDATE quest_objectives SET type = 0 WHERE id = 969;
UPDATE quest_objectives SET type = 9, npc_template_id = 930 WHERE id = 970;
UPDATE quest_objectives SET type = 3, npc_template_id = 808, item_template_id = 10787, quantity = 3 WHERE id = 3515;
UPDATE quest_objectives SET type = 3, npc_template_id = 808, item_template_id = 10788, quantity = 3 WHERE id = 3516;
UPDATE quest_objectives SET type = 4 WHERE id = 3519;
UPDATE quest_objectives SET type = 9, npc_template_id = 1226 WHERE id = 3520;
UPDATE quest_objectives SET type = 4, found_item_id = 10813, quantity = 1 WHERE id = 3521;
UPDATE quest_objectives SET type = 6, monster_id = 2784, quantity = 1 WHERE id = 3522;
DELETE FROM quest_objective_maps WHERE objective_id IN (456, 518, 639, 817, 3519, 3521);
INSERT INTO quest_objective_maps (objective_id, map_id) VALUES
    (456, 8950),
    (518, 9022),
    (518, 9025),
    (518, 9029),
    (518, 9030),
    (518, 9031),
    (518, 9032),
    (639, 10233),
    (817, 9470),
    (3519, 7552),
    (3521, 7551);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES
    (240, 0, 8480, 1),
    (264, 0, 989, 10),
    (264, 1, 281, 2),
    (265, 0, 283, 10),
    (265, 1, 548, 5),
    (265, 2, 580, 10),
    (266, 0, 539, 30),
    (266, 1, 991, 10),
    (266, 2, 548, 5),
    (266, 3, 6964, 5),
    (266, 4, 6965, 5),
    (315, 0, 8508, 1),
    (322, 0, 8527, 1),
    (1056, 0, 10814, 1),
    (1058, 0, 10818, 1);
INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight, availability, drop_condition, condition_value) VALUES
    (748, 10786, 6, 0, 1, 'PERMANENT', 'ONGOING_QUEST', 148),
    (200, 10787, 15, 0, 1, 'PERMANENT', 'ONGOING_QUEST', 149),
    (171, 10788, 15, 0, 1, 'PERMANENT', 'ONGOING_QUEST', 149),
    (785, 10789, 6, 0, 1, 'PERMANENT', 'ONGOING_QUEST', 150),
    (755, 10790, 6, 0, 1, 'PERMANENT', 'ONGOING_QUEST', 150),
    (746, 10791, 6, 0, 1, 'PERMANENT', 'ONGOING_QUEST', 150),
    (78, 10816, 100, 0, 1, 'PERMANENT', 'ONGOING_QUEST', 493),
    (980, 10816, 100, 0, 1, 'PERMANENT', 'ONGOING_QUEST', 493);
INSERT INTO npc_barters (npc_template_id, position, item_template_id, quantity) VALUES
    (836, 0, 8519, 1),
    (836, 1, 8520, 1),
    (836, 2, 8525, 8);
INSERT INTO npc_barter_costs (npc_template_id, position, item_template_id, quantity) VALUES
    (836, 0, 8145, 20),
    (836, 1, 8145, 16),
    (836, 2, 8145, 16);
INSERT INTO npc_sales (npc_template_id, position, item_template_id) VALUES
    (92, 7, 2309);
INSERT INTO npc_sales (npc_template_id, position, item_template_id) VALUES
    (115, 14, 7149);
INSERT INTO npc_sales (npc_template_id, position, item_template_id) VALUES
    (2007, 62, 10818);
UPDATE monster_grades SET life = level * 15, action_points = 8, movement_points = 4, initiative = level * 5, strength = level * 2, wisdom = level, intelligence = level * 2 WHERE monster_id = 948;
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT 948, g.grade, s.position, s.spell_id, s.spell_level FROM monster_grades g JOIN monster_grade_spells s ON s.monster_id = 296 AND s.grade = g.grade WHERE g.monster_id = 948;
UPDATE monster_grades SET life = level * 15, action_points = 8, movement_points = 4, initiative = level * 5, strength = level * 2, wisdom = level, intelligence = level * 2 WHERE monster_id = 950;
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT 950, g.grade, s.position, s.spell_id, s.spell_level FROM monster_grades g JOIN monster_grade_spells s ON s.monster_id = 296 AND s.grade = g.grade WHERE g.monster_id = 950;
UPDATE monster_grades SET life = level * 12, action_points = 8, movement_points = 4, initiative = level * 5, strength = level * 2, wisdom = level, intelligence = level * 2 WHERE monster_id = 1006;
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT 1006, g.grade, s.position, s.spell_id, s.spell_level FROM monster_grades g JOIN monster_grade_spells s ON s.monster_id = 296 AND s.grade = g.grade WHERE g.monster_id = 1006;
UPDATE monster_grades SET life = level * 8, action_points = 8, movement_points = 4, initiative = level * 5, strength = level * 2, wisdom = level, intelligence = level * 2 WHERE monster_id = 2784;
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT 2784, g.grade, s.position, s.spell_id, s.spell_level FROM monster_grades g JOIN monster_grade_spells s ON s.monster_id = 296 AND s.grade = g.grade WHERE g.monster_id = 2784;
