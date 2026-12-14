-- PNJ complétés à partir de sources publiques. Le client 1.29.1 n'a ni l'apparence, ni la place, ni
-- l'étal, ni l'enchaînement des dialogues des PNJ : ils sont repris de la base publiée par le projet
-- StarLoco (github.com/StarLoco/StarLoco-Game), en ne gardant que les PNJ du client, les cartes et les
-- objets de la base et des cellules libres où l'on peut marcher. Les textes sont ceux du client.

-- Apparence des PNJ du client absents de la base.
INSERT INTO npc_templates (id, name, gfx_id, scale_x, scale_y, gender, color_1, color_2, color_3, weapon_gfx, hat_gfx, cape_gfx, pet_gfx, shield_gfx, extra_clip, custom_artwork) VALUES
    (42, 'Zeurg', 9021, 100, 100, 1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (46, 'Elya Wood', 9026, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (61, 'Casper Van Brushing', 9025, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (63, 'Abely Bobeule', 9037, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (79, 'Hugo Bélo', 9020, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (88, 'Lanseuft de Troille', 9003, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (92, 'Hourax Hipipe', 9047, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (101, 'Loopine', 9015, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (106, 'Lee Aibig', 9047, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (117, 'Bolzano Vieilletrasse', 9045, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (121, 'Koussein Trengon', 9048, 100, 100, 0, NULL, 6516566, 10996164, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (124, 'Eowïne Fiole', 9014, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (137, 'Wa Wabbit', 9055, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (149, 'Gawdien Dofus', 1056, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (156, 'Issé Heau', 9060, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (159, 'Kanniboul masque', 9063, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (160, 'Moon', 1129, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (167, 'Kande Boffler', 9039, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (175, 'Chaferfu', 1014, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (203, 'William Lenglad', 90, 100, 100, 0, 0, 5618448, 3828287, NULL, 708, NULL, NULL, NULL, NULL, NULL),
    (218, 'Ruth Banke', 9049, 100, 100, 0, 10640479, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (235, 'Bill Iédebar', 9004, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (295, 'Tavernier Pinchaut', 1207, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (300, 'Bhan Laka', 9008, 100, 100, 0, NULL, 2886070, 1132781, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (305, 'Jerhyn Gholein', 9006, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (333, 'Colonel Lyeno', 1001, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (356, 'Mèr', 9008, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (369, 'Heticili Ufot', 9045, 100, 100, 0, 0, 12956025, 6710886, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (370, 'Guf Ruheu', 9041, 100, 100, 0, 11749962, 10889728, 8429312, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (371, 'Reuth Rezed', 9004, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (372, 'Mente Heur', 9047, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (374, 'Gelée Royale Bleue', 1061, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (375, 'Gelée Royale Citron', 1222, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (376, 'Gelée Royale Fraise', 1065, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (377, 'Gelée Royale Menthe', 1063, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (429, 'Hirpine Fécalamité', 11, 100, 100, 1, 16777215, 1297118, 0, NULL, 2096, 2534, NULL, NULL, NULL, NULL),
    (433, 'Juhdo Peule', 10, 100, 100, 0, 6070932, NULL, NULL, NULL, 697, 759, 1711, NULL, 4, NULL),
    (435, 'Haïkido Peule', 70, 100, 100, 0, 851968, 12288354, NULL, NULL, NULL, 6449, NULL, NULL, 4, NULL),
    (436, 'Brigitebardo Peule', 20, 100, 100, 0, 14807015, 4743523, NULL, NULL, 2411, 2414, NULL, NULL, 4, NULL),
    (444, 'Kib Roche', 9061, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (579, 'Vendeur de Poisson de Bonta', 9073, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (615, 'Kernite', 30, 100, 100, 0, 2021672, NULL, 10527374, NULL, 6764, 744, NULL, NULL, NULL, NULL),
    (644, 'Pandiwan Kenobi', 1264, 100, 100, 0, 12699701, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (672, 'Bushido Peule', 1260, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 4, NULL),
    (679, 'Ebru Of El', 9006, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (701, 'Bulbig', 1273, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (705, 'Maître Pandore', 1295, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (708, 'Tanukouï San', 1283, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (710, 'Peki Peki', 1297, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (739, 'Kartier Tremai', 120, 100, 100, 0, 2590679, 8750565, 16777215, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (744, 'Guedin Loursgro', 120, 100, 100, 0, 6364386, 15820425, 16777215, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (753, 'Oshima', 9005, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (755, 'Koulosse', 1356, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (756, 'Oshar Marif', 10, 100, 100, 0, 2468793, NULL, 16777215, NULL, 8009, 8007, NULL, NULL, NULL, NULL),
    (777, 'Kourk Ingalsse', 9031, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (778, 'Kazy Ingalsse', 9032, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (795, 'Hector Nowel', 30, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (796, 'Obad', 30, 100, 100, 0, NULL, NULL, NULL, NULL, 8259, 8258, NULL, 7077, NULL, NULL),
    (833, 'Bworknroll', 1012, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (840, 'Bworkcelhaine', 1241, 110, 110, 1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (851, 'Bworkcine', 1241, 100, 100, 1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (852, 'Gobrose', 9090, 100, 100, 1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (911, 'Valet Lelisdanla', 9038, 100, 100, 0, 15570193, 16229645, 16290585, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (955, 'Hélène Meyer', 61, 100, 100, 1, 16644607, 16511998, -327686, NULL, 8704, NULL, NULL, NULL, NULL, NULL),
    (956, 'Kimiya', 90, 100, 100, 0, NULL, 634869, NULL, NULL, 8636, NULL, NULL, NULL, NULL, NULL),
    (1010, 'Merlan l''Enchaîneur', 9006, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (1035, 'Ronan le Blagueur', 1076, 100, 100, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (1112, 'Garde de la tour', 9049, 100, 100, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL);

-- Questions d'accueil et questions qui suivent, avec le texte du client.
INSERT INTO dialog_questions (id, text) VALUES
    (32, 'Encore une journée bien chargée... J''espère que Farle s''en sort avec sa moisson. N''hésitez pas à aller le voir si vous recherchez du travail.'),
    (35, 'Bonjour à toi étranger.  
Je suis une Bijoutière incontournable d''Amakna, tout le monde s''arrache mes nouvelles créations. 
En conséquence, je suis un peu débordée ces derniers temps;
            si vous cherchez du travail, je peux vous en donner.'),
    (37, 'Bonjour, je suis Abely Bobeule, Sculpteur sur Bois renommé, j''exerce avec talent, les professions de Sculpteur de Baguettes, Sculpteur d''Arcs, et Sculpteurs de Bâtons.'),
    (93, 'Bonjour, j''ai besoin d''atténuer mes souffrances, car je me suis arraché une moustache en me battant avec un Mulou, alors si tu as du pain en trop n''hésite pas à me le donner. 
Je parie que tu ne connais pas Wiss Catz.'),
    (101, 'Bonjour, je revends la Pioche de mon mari si vous êtes intéressé. Bon état général, très peu servi.'),
    (103, 'Hum, hé bien petit, je pars bientôt en retraite, et je revends mon manuel de Forgeur de Pelles. Si tu es intéressé, j''ai même le marteau pour forger les pelles qui va avec ! Je suis désormais incapable de le soulever avec mon arthrose...*soupir*'),
    (121, 'Bonjour, je suis Hugo Bélo, jeune Maître Féca, j''adore chatouiller mes Bouftous pour les faire couiner. '),
    (174, 'Ssssshhhh...Passhhhh ton cheminssshhhh jeune troudboulsshhh...Seuls les êtres les plus vilsssshhhh peuvent être reçus par maître Vil Smisse... 
Sssshhhhhhh....Asssshhhhhh....Uuuuuusssshhh'),
    (175, 'Ssssshhhhhhh...Notre clansshhhh nous impose...Ssshhhh...de parlessshhh de parler comme çassshhh...Paraît que ca renforce notre côté méssshhhhanssshhh...'),
    (243, 'Bonjour, je me nomme Lanseuft, je viens de Troille. Sache que derrière ce bosquet se trouve un inquiétant dédale de végétations dont je suis le gardien. Nombreux sont ceux qui se sont aventurés dans ce labyrinthe, partant à la recherche des fabuleux trésors qu''il est censé dissimuler, mais peu en sont ressortis.'),
    (268, 'Convaincre les novices par les mots est bien trop long, allez voir Juhdo Peule au sous-sol et demandez lui de vous entraîner.'),
    (285, 'Hello. Je dis ! moi êtwre Hipipee Houwrax. Je veniwr du pays des angles dwroits, and je vouloiwr lancer new wrestauwrant. Ma spécialité êtwre le gigot de sanglier à la menthe accompagné de cewrvoise tiède. 
hmm... Je dis! Ceci est delicious, n''est-il pas ? 
Je dis. But je avoiwr besoin de gelée menthe, and je êtwre bloqué ici pouwr suwrveiller la cewrvoise tiédiwr. Cwruel dilemne !'),
    (286, 'Je dis. je boiwre une tasse d''eau chaude jeudi, avec un nuage de lait.'),
    (287, 'Oh gwreat ! je dis ! Ca c''est un mowrceau de chance ! Vous êtwre wreally un gentil homme. Amenez à moi 25 menthes gelées, et je vous offwriwr en échange une bleue pwrécieuse piewrwre. Secouons-nous les mains pouwr concluwre notre cowrdial accowrd !'),
    (295, 'Bonjour, je m''appelle Allen Dechakal, je suis l''apprenti de Kwaker Vans et le fiancé d''Edrige Valling. Le problème c''est qu''elle ne supporte plus mon haleine depuis que je teste les Pains au curry sans curry. À chaque fois que je veux lui parler, je dois avaler de la Gelée Menthe, mais j''ai de plus en plus de mal à en trouver. Aidez-moi s''il vous plaît. '),
    (300, 'Victime...'),
    (302, 'Ne tombe plus dans la déprime...'),
    (303, 'Vengeur...'),
    (307, 'Non ! C''est pas ça !'),
    (326, 'Personne n''a pénétré le trou, ma mission se poursuit. Tiens, mais qui êtes-vous ?! Vous n''êtes pas Hanniboul... Laissez-moi tranquille, je suis en mission très spéciale. 
Sinon aucun rapport, mais j''ai un stock de parchemins à changer.'),
    (341, 'Les sculpteurs travaillent différentes essences de bois suivant leurs besoins, mais il leur faut parfois d''autres éléments rares comme des pierres précieuses ou des métaux rares. 
Plus vous progressez dans votre métier de Sculpteur, plus vous pouvez sculpter des objets puissants. 
Je peux vous apprendre des métiers de sculpture, mais attention, l''apprentissage d''un métier est très long, et il faudra pour progresser, vous exercer de nombreuses fois. '),
    (345, 'Hello, J''ai trouvé un parchemin dans le grenier de ma grand-mère...Je ne sais pas du tout à quoi il sert, mais je me doute qu''il servira bien à quelqu''un de plus malin. Je l''échange contre 120 sourcils de Moskito, dont je fais collection. Ca au moins, c''est utile.'),
    (353, 'Bouldiou de bouldiou, j''suis ben crevaille...Min bien el plu préchieux à dichparu, minche alors.'),
    (354, 'Bonjour mon ami. J''ai sur moi les meilleurs parchemins d''Amakna. 
 
Prouvez-moi que vous avez tué 100 larves bleues en me rapportant leurs peaux et je vous donnerai un petit parchemin de force. 
Mieux encore ! Pour 5 diamants, je vous donnerai un petit parchemin de sort. 
Vous savez ce qu''il vous reste à faire !'),
    (356, 'Ce sont des parchemins d''agilité, que ma grande mère m''a laissés en héritage. Paix à son âme. Je les échange contre 70 glands. J''adore les glands. Je me demande bien pourquoi...'),
    (357, 'Bonjour ! Je me nomme Lee Aibig. Je suis un vieux paysan, et j''ai quelques soucis liés à mon âge : je perds mes dents. Je ne peux plus rien mâcher et je ne me nourris plus que de soupe. J''adore tout particulièrement la soupe aux glands. Ramenez-moi les ingrédients dont j''ai besoin, je vous donnerai des parchemins d''agilité en échange. Je n''en ai plus l''utilité, ils sont devenus inefficaces à cause mon arthrose...'),
    (360, 'Salut, je m''appelle Lou, Lou Pachoups et j''adore les sucettes. J''ai appris à en faire, mais je n''ai plus assez d''ingrédients.'),
    (368, 'Il nous faudrait 80 unités de Gelée Bleutée et 30 unités de Gelée Menthe.'),
    (376, 'Bonjour. Je me nomme Téha Chicks. Je fais partie des adorateurs du Grand Gourou. Alors que j''étais égarée, cet homme a su me montrer la voie. Depuis je crois en lui, surtout lorsque je viens de manger un beignet aux Champignons... C''est Skippy qui m''a donné la recette.'),
    (378, 'Yeah maaan ! Balance man ! Cadence Man ! Glisse sur les blés ! C''est le Bob Man ! Depuis que Skippy, notre Gourou, m''a donné la recette de ces beignets aux Champignons et aux Graines de Tournesol, je me sens en accord avec les dieux. C''est fantastique ! D''ailleurs, je suis à cours de ressources pour m''en faire. Ramène-moi 80 Champignons et 60 Graines de Tournesol, et je t''offrirai un Parchemin de Sagesse en échange.'),
    (379, 'Bonjour. J''ai besoin d''aide pour réunir les ingrédients nécessaires à la confection du plus grand beignet aux champignons et aux graines jamais réalisé ! 
C''est pour la prochaine célébration en l''honneur de Skippy le grand Gourou. Si vous me ramenez 90 Champignons, 70 Graines de Tournesol et 40 Graines de Chanvre, je vous donnerai un Grand Parchemin de Sagesse en échange.'),
    (382, 'Salut, je suis le grand Bolzano Vieilletrasse, je suppose que tu as entendu parler de moi. Je fabrique toutes sortes de choses inutiles et bizarres avec des morceaux d''animaux et de plantes. Je travaille actuellement sur un grand projet, mais il me manque de la matière pour donner libre cours à ma créativité.'),
    (384, 'Bonjour. Je me nomme Heûl Leise, et voici mon fils adoptif Max. Je rêve d''aventure et j''ai voulu partir pour une longue odyssée, mais mon Max m''a retenu lorsque j''ai essayé de me mettre en route. "Père ! Heûl Leise ! Reviens !" Criait-il. 
Tel est Max. Ca m''a fendu le coeur, alors je suis resté. 
Je n''ai donc plus besoin de mes Grands Parchemins de Force. 
Je les échange à qui en veut.'),
    (385, 'J''offre un Grand Parchemin de Force à celui qui sera capable de me ramener 70 pics de Prespic, 75 pinces de Crabe et 40 côtes de Rib. Avec autant de trophées, je pourrai aisément faire croire à Pénéloppe - la femme dont je suis épris - que j''ai vécu de formidables aventures et espérer la séduire ainsi.'),
    (389, 'Bonjour. J''adore le Nutelli que prépare Karim Katékit. Mais mon père dit que c''est trop cher... Du coup, j''ai essayé de l''imiter. Si on mélange 70 glands avec 70 langues de Pissenlit Diabolique, on obtient une pâte qui se rapproche de celle de M. Katékit. Ramenez-moi de quoi en faire, et je vous offrirai un Parchemin d''Agilité.'),
    (390, 'Bonjour, je suis Koussein Trengon, mais je ne suis pas Duc du Koussein. Enfin, pas encore. Je me laisse constamment porter par ma bonne étoile. Elle m''apporte tout ce dont j''ai besoin. Par exemple, je parie que vous allez bientôt m''apporter les ingrédients qu''il me manque pour préparer une potion.'),
    (393, 'Vous avez de la chance, on dirait que je l''ai sous la main. Il me manque 90 Pattes d''Arakne et 65 Trèfles à Cinq Feuilles.'),
    (396, 'Bonjour à vous, je m''appelle Ozen et je suis sage. Je suis un grand spécialiste de la relaxation par les plantes. Je suis actuellement à la recherche de divers ingrédients pour la préparation du relaxant ultime.'),
    (400, 'Hello, restons simples, appelle-moi l''Étalon. Hier j''ai mangé du jambon de Dragon Cochon. On m''en avait vanté certaines vertus, mais cela s''est avéré être une bien mauvaise idée, les effets résultants n''étaient pas ceux que j''espérais... Bref, j''aurai besoin de quelques ingrédients pour me soigner.'),
    (426, 'Les Eniripsas affectionnent particulièrement les baguettes. Ces dernières demandent souvent beaucoup d''intelligence et un peu de sagesse pour pouvoir être utilisées. Les baguettes font rarement d''importants dommages, mais confèrent souvent d''importants pouvoirs magiques à leurs porteurs. 
Les sculpteurs de Baguettes utilisent comme outil, une Tailladeuse de Baguettes. 
'),
    (427, 'Les Arcs sont les armes préférées des Crâs, qui aiment attaquer leurs ennemis à distance. 
Les arcs font rarement d''importants dégâts, mais leurs coups critiques sont en général surprenants. 
Ils nécessitent une bonne agilité et de la force pour pouvoir être utilisés. 
Les Sculpteurs d''arcs utilisent comme outil, une Tailladeuse d''arcs.'),
    (428, 'Les bâtons sont des armes peu efficaces en combat rapproché, mais confèrent d''importants pouvoirs à leur porteur. 
Les Sadidas et les Fécas manient très bien les Bâtons. Ces derniers demandent en général un peu de force et beaucoup d''intelligence pour pouvoir être utilisés. 
Les sculpteurs de bâtons utilisent comme outil, une Tailladeuse de Bâtons.'),
    (447, 'Pour cela, il y a les parchemins, je suppose que vous ne parliez pas d''entraînement. Je peux vous échanger 100 Défenses de Sanglier contre un Petit Parchemin de Vitalité si vous le voulez.'),
    (457, 'Bonjour, voilà plusieurs semaines que j''essaye sans succès d''apprivoiser ces dragodindes pour les chevaucher. J''aurais tant aimé en faire un commerce...'),
    (458, 'J'' ai capturé ces trois-là lors de ma randonnée dans les montagnes au nord-est du village. J''ai eu de la chance, car ils sont très craintifs, et il est donc difficile de les approcher.'),
    (459, 'Tout perdu...J''ai tout perdu...L''idée était bonne, j''avais écrit tous les livres nécessaires pour former des apprentis à distance...Des capes, des chapeaux...Ils auraient pu tout faire. 
Et puis, il y a eu ces maudits forgerons sombres, ils ne m''ont laissé aucune chance, ils m''ont volé tous mes livres ! Je suis sûr qu''ils les ont cachés dans leur repère...'),
    (467, 'Whouah Tu es gwand toi, je te pwéviens je suis le Matin qui Pewle...L''un des plus puissants Wabbits du monde...Je suis le Wabbit béni de l''astwe chantant...Alows awète de me wegawdew comme ça...Tu ne vas pas m''attaquew quand même...J''ai pawticipé à la destwuction de la gwande Touw Echelle... 
 
Mais awète de me wegawdew...Tu vas pas m''attaquew quant même...Je suis tout seul, tout petit, wegawde mes yeux bwillent...C''est impossible de faiwe du mal à une cwéatuwe aussi mignone que moi, et les gwands comme toi n''attaquent pas les plus petits...Si ?  Euh...Si je te donne une gwosse clé et tu me laisses twanquille d''accowd?'),
    (469, 'Là, à votwe ceintuwe, je vois bien les deux clés de mes fwèwes d''awmes. Ils ont dû chéwement défendwe leur vie...Vous devez êtwe un twwible guewwiew...Je vous donne ma clé, ça ne sewt à wien que je finisse en civet...'),
    (471, 'Bonjoul à toi étlangel...Ca fait du bien de voil un visage chaleuleux...Depuis que ces maudits Wabbits sont allivés, ils sèment telleul et cawottes sul notle petite île. 
Il y a encole quelques années, nous vivions en paix ici, nous noullissant  d''amoul et d''eau flaiche. Et puis ces monstles sont allivés, soltant du sol comme des taupes en luth...Ce fut tellible...Le pile c''est que ces lâches n''attaquent qu''en bande, seuls, ils sont inoffensifs.  
 
Mais le dieu Lenald m''a pallé il y a peu et m''a celtifié qu''un gloupe de valeuleux hélos viendla à notle secouls...'),
    (472, 'Bonjouw homme à la petite cawotte. J''ai un gwos échange à te pwoposew, si tu me wappowtes 100 cawottes de chez cawotte je te donne un sowt de mon invention. Mes fwèwes ont peuw de moi et de mes idées étwanges, ils m''ont isolé ici en me pwivant de nouwwituwe...Si tu leuw voles à mangew, mon sowt est à toi.'),
    (477, 'Wobot matwicule 53, 2ème classe au 11ème wégiment de wobot de la gawde du Wa. 
Halte-là !'),
    (497, 'Bonjouw, je vois que vous possédez les affaiwes du wa, confowmément à nos lois, la pewsonne se pwésentant à la salle du Dofus avec les effets pewsonnels du wa peut empowter le dofus. 
Paw contwe vous devez pouw cela wemettwe ses habits en ma possession. '),
    (537, 'Bonjour, cher futur client. Vous semblez fatigué de tous ces combats, ce travail à faire toute la journée pour ne récolter qu''un maigre pécule. Harassé par le runo-boulot-dodo, vous en perdez l''appétit, et votre humeur s''en ressent? N''hésitez plus, l''agence Touriste est là pour changer tout ça. Nous vous proposons du bonheur et de la détente à des prix défiant toute concurrence. Aujourd''hui, à titre exceptionnel, notre super promo peut être à vous. Moins 50% sur nos tarifs normaux. Oui vous avez bien entendu! Vous DEVEZ en profiter !'),
    (548, 'Hola moussaillon *hic* l''heeure est graave *hic*! Bientôt plus de boâsson *hic* pour remplir ces cââles *hic*.  
Mais si ce n''était que çaa *hic* Ma muûse a disparu *hic* mon graand squelette de bois *hic* mon moodèle aux heures perdues *hic*.'),
    (560, 'Je vous propose de partir sur une île de rêve, le paradis sur terre. Imaginez-vous : allongé dans le sable fin, le soleil dorant votre peau délicate, la brise marine vous pourléchant le visage. Dans votre main un cocktail de lait de Koko. Une fois la journée passée à ne rien faire du tout vous vous retrouvez, vous et vos amis, à la table des habitants locaux, fins cuisiniers, qui seront aux petits oignons pour vous. Le soir, admirez le spectacle féerique de la lune éclairant la vaste flore et faune de l''endroit. Et si vous désirez vous divertir avec un peu de frissons, des agents spécialement formés depuis cent ans seront à votre service.'),
    (566, 'Hum toi approcher, moi pas beaucoup voir toi !'),
    (589, 'Si vous traînez trop, vous pourriez finir en civet. Une nourriture aussi habile que vous est certainement dure à mâcher et à digérer. Je ne veux pas imposer ça à mes adorateurs. Surtout que la viande plus tendre abonde en ce moment. Si vous le voulez, je peux vous aider à quitter ce village rapidement. Dans tous les cas, Adieu !'),
    (620, 'Bonjour, qu''est ce que Uba Tessé, alchimiste de génie, peut faire pour votre petite personne ?'),
    (626, 'Bonjour, 
Ce petit temple est vraiment magnifique. Je pense rester un peu ici avant de prendre la direction de ma prochaine destination.'),
    (630, 'Certains ossements du coin sont tout simplement prodigieux. Animés d''une vie propre après leur mort. Un sujet vraiment passionnant. Je pourrais moi-même y passer ma mort, hahaha!'),
    (659, 'Je peux vous fabriquer une alliance de mariage, mais pour cela il me faudrait 25 pépites d''or et 1000 kamas.'),
    (662, 'Oh ! Quelqu''un.... Vas-t''en ! Non, viens là !... Comment t''appelles-tu ? Moi, ça fait 5 ans et toi ? 
 
Pourquoi me regardes-tu comme ça ? J''ai perdu la mémoire, mais je ne me souviens plus comment... commandant Chaferfu, mon capitaine ! J''ai un secret, veux-tu le connaître ?'),
    (663, 'Je peux te procurer des Puissants Parchemins de Sagesse, pour cela, je te demande de me ramener 90 Champignons, 75 Graines de Tournesol, 60 Graines de Chanvre ainsi que 200 Ailes de Moskito.'),
    (674, 'Qui t''as dit que j''avais un secret ! Tu m''espionnes, hein ! Tu voudrais bien connaître le secret de l''invocation de Chaferfu. C''est ça que tu veux !'),
    (675, 'Voilà tu connais l''invocation du point de croix ! Ah, non ! C''est l''invocation du Chaferfu... Chaferfu a dit : Dites " Bonjour ! ".'),
    (918, 'Bonjour, je me nomme Ture Inge, spécialiste en espionnage et en psychologie. Je sais que vous voulez quelque chose de moi.'),
    (923, 'Salut minus qu''est-ce que tu me veux ?'),
    (944, 'Salut, je suis Bill Iédebar le plus fidèle client du Feubuk. Je te conseille vivement la Bière du Feubuk, c''est assurément la meilleure de Bonta !'),
    (1032, 'Bonjour, mon épicerie est ouverte 24 heures sur 24, si vous avez besoin d''un aliment n''hésitez pas à jeter un oeil à notre stock.'),
    (1126, 'C''est moi le plus grand, le plus magique, le plus doué des forgemages du monde. Mes armes sont surpuissantes et chacune est une pièce unique. Et toi que veux-tu ?'),
    (1130, 'Prête-moi 5 kamas. Je te promets de te les rendre.'),
    (1149, 'Bienvenue à la taverne du Alakarte. Si vous voulez une boisson, vous n''avez qu''à demander la carte...'),
    (1160, 'Oh qu''il est beau, qu''il est beau, qu''il est beau mon enclos ! Je veux que ça continue encore et encore !  
Mais malheureusement, les sangliers, c''est comme les cochons. Plus ça devient vieux et plus ça devient bête ! 
 
Me faut de la jeunesse ! Amène moi un marcassin, je te l''achèterai à bon prix. Tu ne seras pas perdant, parole de Nissacram.'),
    (1167, 'Bonjour, si tu viens me voir dans cette modeste demeure entourée de pierre et de cailloux, c''est que, toi aussi tu as la fièvre du pêcheur ! Ou alors c''est pour parler avec moi d''amour et d''autres choses.'),
    (1168, 'Très bien, mais avant, tu vas devoir me rendre un petit service. Aga dou a des appâts pour moi, j''en ai besoin très rapidement. Voilà le deal : ramène-les en moins de 5 minutes et je t''apprendrai les ficelles du métier.'),
    (1170, 'C''est parti, je t''attends.'),
    (1208, 'Laissez moi tranquille avec mon chagrin...'),
    (1221, 'Bonjour noble voyageur, que puis-je faire pour toi ?'),
    (1238, 'Quel beau soleil n''est ce pas.'),
    (1239, 'Humm...il me faut des chaussures...'),
    (1241, 'Bonjour, n''ayez pas peur surtout, je ne suis pas méchant. Je suis un gentil sorcier vous savez. La plupart des sorciers n''ont d''ailleurs pas le coté mauvais que la réputation leur donne je vous assure.'),
    (1242, 'Nous vendons de tout et tout le temps, pour le plaisir de tout le monde. Je vous en prie prenez votre temps.'),
    (1272, 'Je suis le chef cuistot de la milice, alors "bas les pâtes" de ma cuisine.'),
    (1276, 'Bienvenue à la taverne de la Tabasse, qu''est-ce que je peux faire pour toi #1 ? 
Désolé pour la dernière fois, parfois j''ai des trous de mémoire...'),
    (1313, 'Que je m''ennuie ! Toute la journée et toute la nuit à surveiller cette bijouterie. Et en plus, il ne se passe jamais rien. Ca devient de plus en plus dur de garder les yeux ouverts.'),
    (1317, 'Je suis le colonel Lyeno de la milice de Bonta, j''attends que cette andouille d''Amayiro daigne envoyer quelqu''un à mon secours...'),
    (1464, 'Halte-là ! Si vous traversez ce pont, vous rentrez en territoire hostile. Le village de nos aïeux se trouvait sur cette presqu''île, mais en l''an 493, une colonie de dragoeufs l''a envahi et a fait fuir la population vers le Nord. 
Armez-vous solidement si vous désirez sortir de ce village en un seul morceau...'),
    (1529, 'Hmm ton visage ne me rappelle rien, tu es nouveau ? 
Je peux savoir comment tu as connu ce lieu ?'),
    (1530, 'Bonjour l''ami, si tu cherches du pain à la bière ou de la bière au pain tu es à la bonne adresse !'),
    (1531, 'Oh, c''est un quartier calme, les boulangers font leur travail consciencieusement, et les habitants me rendent régulièrement une petite visite. 
Hmm, et le soir il y a un peu d''agitation au Nord avec la maison de Ufot...'),
    (1532, 'C''est une maison privée, seuls les habitués connaissent le code pour y rentrer.'),
    (1534, 'Oh, très bien, inutile de s''énerver, le code pour rentrer est "11115555".'),
    (1556, 'Je suis préoccupée, mon tabi a été piqué par un scorbute lors de mon passage dans les landes de Sidimote, et il ne semble pas aller très bien...'),
    (1558, 'Moo oom holp m''om plos''om moo oom.'),
    (1562, 'Ne dites surtout pas à mes parents que je suis ici !'),
    (1563, 'Ne dis surtout pas à Amayiro que je me trouve ici !'),
    (1564, 'Ne dis surtout pas à ma femme que je suis ici !'),
    (1583, 'Je dépense la totalité de mon salaire chez les tailleurs du quartier, enfin celui de mes parents...'),
    (1591, 'Que beux-tu bumain ? Bomment ose tu me béranger bendant bette bartie ?'),
    (1594, 'Que beux-tu bumain ? Bomment ose tu me béranger bendant bette bartie ?'),
    (1595, 'Que beux-tu bumain ? Bomment ose tu me béranger bendant bette bartie ?'),
    (1596, 'Que beux-tu bumain ? Bomment ose tu me béranger bendant bette bartie ?'),
    (1609, 'Bonjour, vous me semblez en bonne santé ! C''est le moment de nous céder un peu de votre sang afin que l''on ait quelques réserves en cas de coup dur.'),
    (1632, 'Comment allez-vous #1? Par un froid pareil, il ne fait pas bon se promener dans Amakna. 
Ah, j''ai croisé quelqu''un ce matin qui vous transmet ses amitiés... roooh je ne me souviens plus de son nom !? Aidez moi, c''est l''Enutrof le plus classe du pays ! Mais si ? Non vraiment ? Tant pis...'),
    (1764, 'J''ai entraîné des Dopeuls pour qu''ils apprennent les techniques de combat Enutrof. Ainsi ils font d''excellents adversaires pour s''entraîner, et ce quel que soit ton niveau.'),
    (1768, 'J''ai entraîné des Dopeuls pour qu''ils apprennent les techniques de combat Eniripsa. Ainsi ils font d''excellents adversaires pour s''entraîner, et ce quel que soit ton niveau.'),
    (1772, 'J''ai entraîné des Dopeuls pour qu''ils apprennent les techniques de combat Ecaflip. Ainsi ils font d''excellents adversaires pour s''entraîner, et ce quel que soit son niveau.'),
    (1799, 'J''ai entraîné des Dopeuls pour qu''ils apprennent les techniques de combat Sacrieur. Ainsi ils font d''excellents adversaires pour s''entraîner, et ce quel que soit ton niveau.'),
    (1835, 'Merci beaucoup ! grâce a vous j''ai réussi à confectionner un joli radeau avec les objets que vous m''avez apportés. Il me permettra de quitter l''île très prochainement !'),
    (2501, 'Hola ! Ton oeil est vif, c''est un signe d''intelligence ! Toi et moi, on va s''entendre... Tu viens régler la taxe sur la Pandrista ? Alors achète-moi ce superbe couvre-chef Pandawan cousu main, et tu seras quitte.'),
    (2502, 'Je vois, tu es dur en affaires... Comme ils ont déjà été portés, je vais te faire un bon prix...'),
    (2503, 'Mais je me tue à te dire que la taxe se paye en achetant un couvre-chef Pandawa...'),
    (2506, 'Vive le Grandapan ! (Lance un regard perçant).'),
    (2521, 'Psshh... Légende... psshhpsshh... ahahahah ! Psshh... inonder le marché... psshh... Grandapan....'),
    (2525, '"C''est à Boire à boire à boireuuuhhh, c''est à boire qu''il me faut WoOooooh". Que veux-tu ? Je prie. Et quand je prie, j''ai soif...'),
    (2527, 'Salut ! J''ai toute sortes de boissons fermentées ici : qu''est-ce que tu veux ?'),
    (2568, 'J''ai beaucoup à faire avec tous ces Enutrofs souffrants... tout cela ne me dit rien qui vaille...'),
    (2587, 'oOom Pandawa oOm - Chut ! Les paroles de la déesse ne vont pas tarder à affluer jusqu''à mes tympans sacrés !'),
    (2600, 'Disciple, tu sembles avoir encore beaucoup de choses à apprendre sur les Pandawas. Que veux-tu savoir ?'),
    (2601, 'Les Pandawas sont surtout habiles avec les haches et les bâtons. Trouve un forgeur de haches ou un sculpteur de bâton pour t''équiper, et tu seras un Pandawa comblé !'),
    (2603, 'D''après l''article 33, du code pandaïque du Grandapan, "Il est formellement interdit de vendre les boissons à base de Bambou aux personnes non habilitées". Je suis désolée !'),
    (2619, 'Grmph'),
    (2633, 'Bonjour noble aventurier, Sli Dento s''incline devant vous, puis-je vous renseigner d''une quelconque manière ?'),
    (2642, 'Je suis la personne la plus populaire de cette île, la plus jolie, la plus forte et je ne crains rien ni personne mouahahahaha. Hmm oui excusez-moi que voulez-vous ?'),
    (2650, 'Le Pandasiman, ou ''maitrise de l''esquive au bouclier'', est l''une des écoles Pandawushu les plus efficaces. Contrairement à l''art du bouclier Feca qui a développé une technique de protection pure, cette école apprend à utiliser le bouclier comme un moyen de parer. La particularité de cet art est donc d''utiliser le bouclier non pas passivement mais activement.'),
    (2651, 'L''art nécessitant beaucoup de mouvements avec le bouclier, les boucliers débutants seront légers et pas nécessairement solides. Cependant les maîtres Pandasiman arrivent à maîtriser leurs mouvements avec de très lourds et solides boucliers, presque équivalent aux anciens boucliers feca, qu''ils manient avec rapidité et fluidité. Cumulant ainsi la protection passive pure à la technique de parade.'),
    (2652, 'La sagesse provoque vos paroles, ou cela est de la stupidité. Cet art a effectivement une faiblesse, qui se trouve être une force en même temps. L''art Pandasiman s''est developpé pour limiter les pertes lors des guerres pandawaiennes. Tous nos boucliers, ainsi que toutes les parades sont developpés pour un adversaire particulier, un style de combat particulier. '),
    (2654, 'Le plus simple pour apprendre : s''équiper de l''un de nos boucliers, et combattre. Nos boucliers sont spécialement contruits pour favoriser un mouvement de parade instinctif. Ainsi nous gagnons du temps pour entraîner les nouveaux. Ce mouvement de base est nommé Pare-Pandasiman, c''est l''essence de notre art.  
Celui-ci se décline ensuite en mouvements du plus en plus complexes que seuls les maîtres sont aptes à réaliser.'),
    (2689, 'Je suis le meilleur fabriquant de bouclier pandawaïen au monde ! Mais met mes apprentis au défi de me surpasser, c''est comme ça que l''on progresse le plus vite, autant eux, que moi, retenez bien cela.'),
    (2736, 'Nous autres à Pandala, on s''y entend à faire fermenter des choses diverses et avariées. On trouve toujours un moyen d''en faire une gnôle de première qualité ! Mais attention, n''abuse pas des boissons fortes : elles pourraient te conduire à attaquer des percepteurs et... à les épargner.'),
    (2737, 'Crois-en un vieux Pandawa qui a navigué sur les mers de ce Monde : ici, tu dépenseras beaucoup de kamas dans la boisson et les armes. Et le reste, tu le gaspilleras... A propos d''armes, ça me rappelle la fois, quand j''étais disciple Pandawushuka... comment ? Je t''ai pas raconté ? Alors une fois, je me trouve en face de cinq Pandawas rebelles. Ils étaient en train de saboter... ou quelque chose dans le genre... Heureusement, j''avais une Pandarium Tremens sur moi ! Bref, je dégaine ma fiole, on fait la paix, et en un rien de temps, on était copains comme des vieux Porkass... Depuis j''en garde précieusement sur moi, c''est toujours utile pour faire une trêve. Et une autre fois, blablablabla...'),
    (2738, 'Tu savais que Simgood le marin voulait prendre sa retraite ? J''en reviens pas ! Mais c''est pas à un vieux Pandawa qu''on append à trinquer, comme on dit. C''est sans doute un de ses trucs pour me piquer mes points de pêche... Ce vieux mulou de mer doit être en train de préparer un coup, je te le dis. Pas honnêtes pour un kama, ces gens de Madrestam.'),
    (2739, 'Tu cherches à t''embarquer ? Tu fais bien de venir me voir ! Pour 100 kamas, je t''emmène au port de Madrestam. C''est là-bas que se trouve le bateau du captain Lily, lorsqu''il est en cale sèche. Un fier navire et un sacré bout de femme, je te le dis. Je me laisserai bien tenter, tu sais... Malheureusement, les coutumes de Pandala et D''Amakna divergent, et divergent c''est énorme.'),
    (2742, 'Que mille bambous te flattent l''échine, noble aventurier ! Tu m''es sympathique, laisse-moi te dire ceci... '),
    (2743, 'Prend soin d''éviter les sources maudites : Tu sais peut-être que notre déesse a pris une seule cuite dans sa vie, mais qu''elle dure depuis mille ans ? Hé bien, sa divine beuverie lui fit rendre tripes et boyaux, ce qui a créé des petites sources d''eau magique au carrefour d''ici, de Terrdala et d''Akwadala. Gare à toi ! cette eau avait le pouvoir d''emprisonner l''âme de la première personne y tombant...certainement à cause de l''odeur. Toute personne qui y tombe subit la malédiction de l''eau : elle se transforme et prend l''apparence de la dernière âme emprisonnée... qui essaye ainsi probablement de sortir de cette eau croupie.'),
    (2748, 'Tu trouveras ici le meilleur choix de boissons fermentées de toute l''île. Et si d''autres t''ont dit ça, ils mentent. Une chose à savoir avant de boire : si tu te livres à la boisson de façon exagérée, ôte de ton esprit l''envie d''aller te soulager derrière un bambou. Si un garde te voyait, le trop plein de ta vessie serait le dernier de tes soucis.'),
    (2773, 'Bonjoul ! Soil le bienvenul dans ma demeule. Tu as l''oeil scintillant comme l''astle de la nuit... '),
    (2782, 'Psh...blabla...Pshh...faux....pashh...dofus...blah..shh... 
Hmm mais je parle tout seul moi ?'),
    (2815, 'Comme tu le sais peut-être si tu as lu le livre de Myamowa Musashwan, les Pandawas sont aussi habiles dans un élément que dans un autre. A toi de trouver ta voie parmi les quatre possibles !'),
    (2821, 'Désolé, je ne peux vendre de trucs forts aux touristes comme toi.'),
    (2822, 'Désolé je ne peux pas te vendre d''alcool, tu n''y survivrais pas !'),
    (2844, 'Bienvenu à la taverne du Pandawa Ivre, que puis-je vous servir ?'),
    (2845, 'Mmh... J''irai bien faire une sieste...'),
    (2846, 'Y''a du soleil à PandaladirLAaAdaAada... Pardon ? Je suis occupée, désolée de ne pouvoir t''aider.'),
    (2888, 'Bulbavo ! Bilbulubu bu ba bi bobo bu bulbi bi bo.... 
Bi bu bi bebe ibu ob eb bort be bune.'),
    (2895, 'Ahh quel noble metier ! Un veritable forgeur de boucliers met son talent au service des plus faibles, car sans bouclier il est difficile d''encaisser les coups de vos assaillants. Toutefois, n''ouliez pas que vous ne pourrez stopper les coups de vos adversaires que si vous les connaissez bien. Un bouclier sera donc inutile si vous attaquez des monstres. 
Pour commencer votre apprentissage il vous faudra le marteau du forgeur de bouclier. Seul un forgeur de marteau sera à même de vous le fournir.'),
    (2926, 'Bien le bonjour, ami de la culture. On vient s''instruire, hein ? Hé bien, c''est pas trop tôt. Mais bon, comme on dit, il n''est jamais trop tard pour commencer...  Si vous avez besoin d''un livre, venez me demander.'),
    (2938, 'Félicitations, vous avez réussi à me vaincre, mes sbires et moi. Acceptez ce cadeau en guise de reconnaissance.'),
    (2940, 'Hum, je vois que vous avez une clé de ce repaire... Je vais donc vous laisser rentrer, mais attention, je pense que mes confrères  ne vous faciliteront pas la tâche, le Maître Pandore qui a élu domicile dans ce repaire a recruté les meilleurs Pandikazes pour assurer sa protection. Etes-vous certain de vouloir rentrer ?'),
    (2941, 'Attention aventurier, de terribles créatures habitent ce donjon. Seul un groupe d''au moins trois aventuriers peut espérer en sortir vivant. Es-tu certain de vouloir rentrer ?'),
    (2942, 'Je suis impressionné, rares sont les aventuriers qui arrivent à résister à mes coups de boules. Pour te récompenser, je vais te donner mon familier, cet adorable Chienchien noir.'),
    (2944, 'Wouaf wouf, wuf Wouhouaf...'),
    (3034, 'Il faudra que je pense à ferrer mes sabots lors de ma prochaine visite en ville.'),
    (3057, 'Le château d''Allister n''est pas vraiment achevé. Il y a énormément de petits détails à terminer. J''aurais besoin de plusieurs ressources pour finir la construction de la demeure royale. Pour commencer, j''aurais besoin de planches.'),
    (3092, 'Il y a un requin qui n''arrête pas de me reluquer dans le port. A chaque fois que je décharge des tonneaux d''un bateau, j''ai peur de tomber dans l''eau et de me faire dévorer. Il me faudrait un bon remontant pour l''oublier.'),
    (3118, 'Impressionnant, petit familier, tu as réussi à vaincre mes protégés. 
Tu as bien mérité que je t''aide en tentant de ramener à la vie un de tes protégés. 
Je peux échanger une poudre de résurrection et le corps fantôme contre une résurrection, mais elle ne prendra effet que lorsque tu seras sorti d''ici, ton compagnon sera de nouveau à tes côtés.'),
    (3121, 'Tu m''as vaincu... Mais j''ai vraiment apprécié... ce combat... 
C''était terrible... La façon dont tu te déhanches... avec un style... incroyable... 
Tu es vraiment trop... rapide... pour moi... 
Tu as vraiment... un style... de combat... particulier... 
Comme moi... tu es un original... 
J''espère... que tu sais prendre... la vie du bon côté...'),
    (3122, 'Je suis enfermé... dans ma propre caverne... depuis des lustres... 
Comment... cela est-ce possible ? 
Je n''en sais... rien... 
C''est Skeunk... et ses fichues Sadidettes... Ils m''on volé... mon précieux... mon dofus... le mien... celui que je chérissais tant... 
Hum... tu n''es pas le premier à venir ici... 
Oshar Marif... à côté de moi... a lui aussi tenté de m''affronter... mais... je l''ai vaincu... et il est trop faible... pour repartir seul...'),
    (3123, 'J''ai l''impression que... tous les aventuriers en herbe... comme toi, viennent... pour me voler... ce dofus... que l''on m''a déjà pris... 
Je t''apprécie... ton esprit semble... sain, tu es calme... comme une Dragodinde... assomée... gentil... comme un Piou écrasé... généreux... comme un Bouftou dépecé... J''ai bien envie... de te confier un de mes objets... fétiches... mais tu devras... quitter mon antre... et repartir... au village... avant que d''autres Koalaks ne reviennent...'),
    (3124, 'Quant à moi... ma place est ici... dans mon antre, avec mes feuilles de Kaliptus... et ces aventuriers... qui viennent me rencontrer... et passer de bon moments... Mais je m''égare... Tu étais sûrement venu... chercher... mon Dofus... Pauvre fou... Je t''ai déjà expliqué... C''est Skeunk....et ses Sadidettes... qui me l''ont volé... Ils se cachent... dans leur repère... près de la vallée... sombre... dangereuse... et malodorante... Mais...'),
    (3125, 'Mais... tu ne pourras... y accéder sans clef... 
Je sais... que Rigroulak possède... une clef... et qu''il a toujours... voulu... que je lui prête... ma panoplie... 
Je suis prêt... à t''aider en t''en donnant... une partie cette fois-ci... Je te donnerai... d''autres éléments... si tu me fais le plaisir... de revenir me voir... 
Vois-tu... je m''ennuie un peu...ici...'),
    (3126, 'Mais... tu devras trouver toi-même... ce vieux Rigroulak... Je sais... qu''il se cachait... il y a... bien longtemps... dans un cimetière... primitif... 
Il a... toujours voulu... me ressembler... être aussi... calme... tranquille... 
Il sera... sûrement... très heureux... de te rencontrer... si tu lui apportes... ma panoplie... 
Quel objet... veux-tu que... je t''offre ? 
'),
    (3127, 'Enfin te voilà #1 !
Je suis Oshar Marif, l''illustre éleveur de Dragodindes ! Les Dragodindes, c''est ma grande passion !
Je suis content que tu sois enfin arrivé ici pour me délivrer, j''ai perdu un terrible combat contre le Koulosse, et je suis tellement épuisé que je ne peux pas repartir seul au village. J''aurai besoin d''aide...'),
    (3128, 'La seule chose qui puisse m''aider à retrouver mes forces, c''est une tisane au Kaliptus.
Tu sembles surpris #1 ! Tout le monde sait pourtant qu''une tisane au Kaliptus permet de regagner ses forces !
Voilà ce que je te propose, dépêche-toi de me ramener 50 feuilles de Kaliptus et 50 fleurs de Kaliptus afin que je puisse me faire une bonne tisane, et je saurai te faire profiter de mon immense savoir sur les Dragodindes !'),
    (3129, 'Mais c''est parfait, tu as les 50 fleurs et feuilles de Kaliptus qu''il me faut pour faire ma tisane !'),
    (3130, 'Voilà je me sens déjà beaucoup mieux désormais. Tu viens de me sauver la vie, et je compte bien te remercier en te faisant profiter de mes connaissances sur les Dragodindes. Je suis de loin, le meilleur éleveur de Dragodindes, de tout le continent, il faut le savoir, je suis une personnalité incontournable, mes ouvrages sont disponibles dans toutes les bibliothèques sérieuses, et tout le monde fait appel à mon savoir !'),
    (3131, 'Avant d''essayer d''élever une Dragodinde, il faut que tu réussisses à la capturer, et pour cela, il faut tenter de détourner son attention, de l''hypnotiser et ensuite, il suffit d''utiliser un filet de capture. Tu dois t''en douter, la seule façon d''hypnotiser une Dragodinde, c''est de lui lancer un sortilège. Et je suis le seul à pouvoir t''apprendre ce sortilège. Je te dois bien cela, même si je parie que tu ne seras jamais un aussi bon éleveur de Dragodindes que moi.'),
    (3133, 'Qu''est-ce que tu me veux jeune insolent ! Je suis le terrible Rigroulak ! 
Je suis certain que tu m''as pris pour un autre de ces Maîtres Koalaks, mais il n''en n''est rien, je n''agresse plus les larves comme toi depuis longtemps. 
Ah, je vois, tu viens m''apporter la panoplie du Koulosse ! 
Non ! Comment ça ! Jeune effronté !'),
    (3134, 'Bon calme-toi, et je me calmerai... 
Je parie que tu serais intéressé par un clef du repère de Skeunk ! 
Cet odieux Maître Eniripsa utilise ses quatre petites protégées, de terribles Sadidettes pour contrôler les Koalaks ! 
Je ne sais pas quelle magie ces dernières utilisent, mais elle est très puissante, la quasi totalité des Koalaks de nos montagnes sont devenus agressifs et esclaves de ces quatre soeurs qui vénèrent ce terrible Skeunk !'),
    (3135, 'Les Koalaks qui résistent à cet ensorcèlement, vivent reclus au fond de grottes, ou sont enfermés pour l''éternité dans ce cimetière primitif, et seuls les êtres capables de se ressusciter peuvent s''en échapper... 
Mais passons, je suis enfermé à vie dans cet endroit lugubre, et ma dernière volonté, c''est d''avoir une apparence originale, je veux ressembler à mon idole, le Koulosse, et pour cela, il me faudrait sa panoplie et je pense que tu pourrais m''aider si tu me ramenais sa panoplie complète.'),
    (3136, 'Mais rassure-toi en échange, je te donnerai la clef pour rentrer dans le repère de Skeunk, j''étais gardien de l''entrée du repère pendant plusieurs années avant d''être exhilé ici pour tentative de rebellion. Haha, je vois que tu te demandes quel intérêt tu aurais à aller dans le repère de Skeunk ? Et bien c''est simple, c''est Skeunk en personne qui a dérobé le Dofus du Koulosse, si tu vois où je veux en venir... 
 
Bon et cette panoplie du Koulosse où est-elle ?'),
    (3148, 'Ah enfin des excuses, ça n''est pas trop tôt ! 
Mais ça ne suffit pas, il va me falloir reconstruire un autre boomerang, et je t''ordonne de me ramener de quoi en fabriquer un autre ! 
Si tu me ramènes 10 boomerangs de Warko Marrons, 10 boomerangs de Koalaks Sanguins, 10 boomerangs de DoK Alako, et 10 boomerangs de Maître Koalak, je devrais pouvoir me fabriquer un nouveau boomerang. 
Si tu me ramènes cela, je pourrai te récompenser et surtout, implorer Skeunk pour qu''il t''épargne, la prochaine fois qu''il te rencontre !'),
    (3174, 'Que viens-tu faire dans mon Tofulailler ? Sais-tu que nous élevons des Tofus depuis plusieurs générations ? Nous élevons même des espèces uniques sur le continent !'),
    (3175, 'Mais... J''ai l''impression de te connaître...
C''est toi qui t''occupe de nettoyer les étrons dans le Tofulailler d''habitude !
Ca tombe bien, il y a beaucoup de boulot pour toi en ce moment ! Haha !'),
    (3176, 'Hey beh mon fiu ! Commin qu''ça va à st''heure ? 
Ti t''es là pour ramacher chés étrons deul Tofu Royal comme t''es là nan ? 
Crévindiou tu m''as pas l''air fort robuste pourtant, eut''guiboles sont aussi épaisses que chés éteules din ces camps. 
Arguette bin là où tu mettras tes pieds gamin, tu risquerais eud tomber din un traou ! 
Alors,d''où qu'' c''est qu'' tu va aller traîner eut guêtres, makeud breu ?'),
    (3258, 'Bah oui des trésors par terre, le soleil t''a fait fondre la cervelle ou quoi ? 
Faut arrêter de faire répéter ce que disent les gens comme ça, ça devient très vite agaçant tu sais... 
 
Bon je retourne sur mon île tant qu''elle est là, décide-toi, je t''emmène ou pas ? 
'),
    (3300, 'Quel livre vais-je bien pouvoir lire à la bibliothèque ? Le Temps des Dragons ? le Manuel des Dragodindes ?'),
    (3330, 'Attention, le dieu Sadida est susceptible en ce moment. Il n''aime pas que l''on cueille ses fleurs. Des protecteurs veillent sur ses précieux végétaux.'),
    (3415, 'Ah tu tombes bien, je cherche de l''aide pour aller affronter les dieux, ces derniers se sont permis de réduire la puissance de mes Sacrifices, et cela sans raison ! 
C''est une honte, ils ne nous ont même pas demandé notre avis ! 
Bon finalement je pense que j''irai les affronter un autre jour, j''ai d''autres choses plus importantes à faire. 
Au fait que veux-tu ?'),
    (3430, 'Nos enfants ont disparu ! J''étais à mon travail et quand je suis rentré chez moi, j''ai trouvé ma femme Madame El effondrée de chagrin. Cela fait maintenant deux jours et je suis extrêmement inquiet. Aidez-nous, je vous en prie.'),
    (3436, 'Un jour je partirai à l''aventure.'),
    (3518, 'Moâ vouloir manger ton coeur, pas le mien !'),
    (3562, 'Cé moâ le chef des Bworks ! Toâ donner kdô, moâ chef !'),
    (3563, 'Soâ sympa, si moâ pa avoir kdô, femelle pas contente car dire moâ pas vrai chef.'),
    (3564, 'Panoplie Prespic et une baguette.'),
    (3565, 'Moâ savoir, moâ offrir ta tetê !'),
    (3618, 'Avec plumes pious moi remplir panse de bière !'),
    (3632, 'Un jour mon gob viendra et il me sauvera.'),
    (4013, 'Humpf ! Si je pouvais me faire embaucher, je gagnerais au moins quelques kamas honnêtement !'),
    (4055, 'Bonjour aventurier. Comme tu peux le voir, je suis bien Montay, le célèbre Garde Montay ! 
Je suis le responsable des montures de notre roi Allister, j''ai pour mission de lui en trouver de nouvelles, afin d''équiper tous ses hommes. 
Voudrais-tu m''aider ?'),
    (4095, 'La recette de notre bière ? Si tu y tiens, de toutes façons seuls les Bworks savent la préparer correctement.'),
    (4229, 'Ce que vous voyez là, nous avons pu le faire grâce à nos expériences sur les éléments. Nous savons désormais comment fabriquer de la glace, et garder des microclimats nous permettant de faire évoluer la bactérie d''Otomaï. Pour le meilleur. Et pour le pire.'),
    (4232, 'N''ayez pas peur, la bactérie que vous voyez là est en réalité microscopique. L''effet grossissant de la glace peut vous jouer des tours. Mais même contre cette minuscule bactérie, vous ne voudriez pas vous battre. C''est qu''elle est particulière.'),
    (4331, 'Tu n''as qu''à monter dans ce magnifique canon !'),
    (4516, 'Si comme moi tu en as assez de voir cette ségrégation qui partage la ville en deux, les riches d''un côté, et... 
AH !! Mais c''est TOI ! Je te préviens : mon nouveau compagnon, euh, ''Baweurk'' qu''il dit, va faire justice et me débarrasser de toi !'),
    (4557, 'Hé l''ami, qu''est-ce qui t''amène à Sufokia ?'),
    (4670, 'Héhé, quel bon coup de grisou t''amène jusqu''ici jeunot ? 
Je parie ma bougie que tu veux passer de l''autre côté ! 
J''étais comme toi avant, un peu fou, déluré, et souvent complètement à l''ouest. Mais les années ont passé, et j''ai pris de la bouteille. Bon d''accord j''ai également pris beaucoup de bouteilles. Mais c''était à chaque fois pour une bonne cause, tu sais pour tuer les microbes qui se cachent dans ma gorge. Il fallait bien les noyer. Je ne pouvais pas faire ça avec de l''eau. Les pauvres ils ne méritaient pas ça. 
Bon, tu vas me saouler encore longtemps avec tes histoires ?'),
    (5116, 'Bonjour, je suis très occupé pour l''instant. Je suis en train de travailler sur une potion d''invincibilité. Si on me dérange sans arrêt je ne pourrai jamais y arriver.'),
    (5482, 'Je suis Lina, fière mercenaire d''Astrub. On nous a signalé la présence suspecte d''un gobelin farceur dans les parages et je fais une petite enquête de routine.'),
    (5483, 'Ce gobelin semble s''appeler Ronan. Il n''est pas plus haut que 3 pommes mais avec un amour démesuré pour celles-ci. À première vue, il ne semble pas dangereux.'),
    (5484, 'Je ne sais pas ce que ce gobelin trouve aux pommes, c''est plein de pépins. 
Je préfères les fruits à noyaux, tels que les pêches, les abricots et les cerises.'),
    (5485, 'Ah ? Et quelle est selon-vous la plus belle des fleurs ?'),
    (5486, '*rougit*  
Vil flatteur.'),
    (5487, 'Si vous aimez la flore, discutez donc avec Erty, c''est un botaniste averti.'),
    (5695, 'Bonjour, je suis à la recherche de mes deux frères, Aigurraf et Tabach. Ils n''ont pas le moral en ce moment et se comportent comme des gamins. J''ai peur qu''ils finissent par s''attirer des ennuis.'),
    (6458, 'Qu''est-ce que tu veux ? C''est pas interdit de se promener à ce que je sache alors fous-moi la paix.'),
    (6483, 'Halte ! Qui va là ?'),
    (6963, 'J''ai entraîné des Dopeuls pour qu''ils apprennent les techniques de combat Pandawa. Ainsi ils font d''excellents adversaires pour s''entraîner, et ce quel que soit ton niveau.'),
    (7070, 'Krk Irk Verk Ak Lk Ak ?'),
    (7072, 'Salutations ! Je vois à votre air surpris que vous n''avez guère l''habitude de converser avec une plante. Je suppose que vous passez votre temps à tuer celles que vous croisez. Il ne faut point d''esprit pour être homme de guerre. Et comme me dit ma Racine : "Combien tout ce qu''on dit est loin de ce qu''on pense". Je ne dis rien sur vos actes mais ...');

-- Paramètres des questions.
INSERT INTO dialog_question_parameters (question_id, position, parameter) VALUES
    (1632, 0, 'PLAYER_NAME');

-- Réponses proposées, avec le texte du client.
INSERT INTO dialog_answers (id, text) VALUES
    (195, 'Continuer la discussion'),
    (215, 'Demander comment est-il devenu maître si jeune'),
    (227, 'Demander ce qu''il fait jeudi'),
    (228, 'Proposer son aide'),
    (237, 'Du crime...'),
    (238, 'Le sauveur...'),
    (242, 'De la société...'),
    (245, 'Tueur...'),
    (275, 'Se renseigner sur les métiers de Sculpture'),
    (282, 'Se renseigner sur le métier de Bijoutier'),
    (292, 'Se renseigner sur les parchemins'),
    (300, 'Se renseigner sur les ingrédients'),
    (309, 'Demander les conditions de l''échange'),
    (314, 'Demander la liste des ingrédients'),
    (350, 'Se renseigner sur le métier de Sculpteur de Baguettes'),
    (351, 'Se renseigner sur le métier de Sculpteur d''Arcs'),
    (352, 'Se renseigner sur le métier de Sculpteur de Bâtons'),
    (354, 'Apprendre le métier de Sculpteur d''Arcs'),
    (355, 'Apprendre le métier de Sculpteur de Bâtons'),
    (374, 'Demander comment augmenter la vitalité '),
    (386, 'Parler des Dragodindes'),
    (393, 'Prendre la Clé '),
    (398, 'Donner 100 cawottes'),
    (402, 'Saluer le wobot'),
    (414, 'Prendre le dofus'),
    (463, 'Proposer de ramener de la boisson.'),
    (473, 'Se renseigner sur les destinations.'),
    (488, 'Proposer de ramener un nouveau modèle.'),
    (493, 'Approcher du Kanniboul'),
    (504, 'Acheter ticket'),
    (528, 'Se renseigner sur le métier d''alchimiste'),
    (531, 'Montrer le parchemin'),
    (561, 'Se renseigner pour une alliance'),
    (563, 'Aller au canon'),
    (566, 'Proposer un échange'),
    (598, 'Demander son secret'),
    (599, 'Demander à apprendre l''invocation de Chaferfu.'),
    (600, 'Ne pas demander à apprendre l''invocation de Chaferfu.'),
    (806, 'Passer son chemin'),
    (838, 'Demander à devenir pêcheur'),
    (839, 'Parler d''amour'),
    (840, 'Accepter le deal'),
    (1164, 'Discuter du quartier'),
    (1165, 'Parler de cette maison'),
    (1166, 'Donner 100 kamas'),
    (1167, 'Menacer'),
    (1215, 'Attaquer les gelées'),
    (1216, 'Attaquer les gelées'),
    (1217, 'Attaquer gelée bleue'),
    (1219, 'Attaquer gelée citron'),
    (1221, 'Attaquer gelée fraise'),
    (1223, 'Attaquer gelée menthe'),
    (1241, 'Discuter des techniques ancestrales sacrieurs'),
    (1419, 'Se renseigner sur les dopeuls'),
    (1596, 'Demander où trouver une voile de Bateau'),
    (1597, 'Partir avec lui à Amakna'),
    (1970, 'Continuer la discussion'),
    (2090, 'Continuer la discussion'),
    (2147, 'Je refuse, je veux payer la taxe !'),
    (2148, 'Je VEUX payer la TAXE !'),
    (2150, 'D''accord...'),
    (2151, 'Vive Pandala !'),
    (2164, 'Une fiole de Pandaburg'),
    (2222, 'Se renseigner sur les armes'),
    (2223, 'Une fiole de Pandneken'),
    (2224, 'Une fiole de Pandapiler'),
    (2225, 'Une fiole de Pandapils'),
    (2226, 'Une fiole de Panduvel'),
    (2259, 'Demander des précisions sur le bouclier'),
    (2260, 'Demander les faiblesses de cet art ?'),
    (2262, 'Comment apprendre le Pandasiman'),
    (2358, 'Payer et s''embarquer'),
    (2359, 'J''écoute'),
    (2360, 'Entendu...'),
    (2432, 'Se renseigner sur les caractéristiques des Pandawas'),
    (2528, 'Plaît-il ?'),
    (2532, 'Se renseigner sur le métier de forgeur de bouclier'),
    (2533, 'Apprendre le métier de forgeur de bouclier'),
    (2575, 'Accepter la récompense'),
    (2578, 'Prendre le familier avec soi et sortir  du donjon.'),
    (2579, 'Donner la clé et rentrer dans le donjon.'),
    (2580, 'Prendre le Peki Peki avec soi et sortir du Donjon.'),
    (2723, 'Je vais me retrousser les manches et trouver ce dont tu as besoin.'),
    (2724, 'Je préfère aller flâner dans le château.'),
    (2735, 'De la bière j''imagine ?'),
    (2736, 'Je vous apporterai mon aide plus tard.'),
    (2741, 'Sortir du sanctuaire'),
    (2744, 'Continuer la discussion'),
    (2745, 'Continuer la discussion'),
    (2746, 'Continuer la discussion'),
    (2747, 'Continuer la discussion'),
    (2748, 'Continuer la discussion'),
    (2749, 'Prendre la coiffe et partir'),
    (2750, 'Prendre les bottes et partir'),
    (2751, 'Prendre le bâton et partir'),
    (2752, 'Prendre le sac et partir'),
    (2753, 'Continuer la discussion'),
    (2754, 'Donner les ingrédients pour la tisane'),
    (2755, 'Donner les fleurs et feuilles de Kaliptus'),
    (2756, 'Continuer la discussion'),
    (2757, 'Apprendre le sort'),
    (2758, 'Laisser Rigroulak parler'),
    (2761, 'Donner la panoplie du Koulosse'),
    (2769, 'Présenter les boomerangs'),
    (2787, 'Rester dans le sanctuaire pour faire l''échange'),
    (2796, 'Continuer la discussion'),
    (2797, 'Donner la clef du Tofulailler'),
    (2798, 'Nettoyer le Tofulailler Royal avec une petite équipe'),
    (2799, 'Nettoyer le Tofulailler Royal avec une grande équipe'),
    (2800, 'Nettoyer le reste du Tofulailler'),
    (2898, 'Oui je veux voir ça !'),
    (2901, 'Bof une île gelée... Sans moi'),
    (3032, 'Donner les clefs et rentrer dans le donjon'),
    (3039, 'Je vais retrouver vos enfants disparus.'),
    (3040, 'Ils vont sûrement revenir vite.'),
    (3143, 'J''en ai pas sur moi.'),
    (3144, 'Que veux-tu ?'),
    (3145, 'Ok'),
    (3146, 'Débrouille-toi !'),
    (3147, 'Viens la chercher !'),
    (3148, 'Si je peux sauver ton couple...'),
    (3531, 'Proposer son aide'),
    (3719, 'Echanger son bouclier cassé '),
    (3758, 'Accepter la proposition'),
    (3807, 'Monter dans le canon'),
    (4012, 'Monter dans le chariot'),
    (4590, 'Demander à en savoir plus'),
    (4591, 'S''enquérir du fruit préféré de Lina'),
    (4592, 'Répondre que vous n''y connaissez rien en fruits, mais que vous vous y connaissez en fleurs'),
    (4593, 'La plus belle des fleurs est moins belle que Lina'),
    (4594, 'Il y en a tellement ...'),
    (4597, 'Prendre congé de Lina'),
    (4840, 'Terminer la discussion.'),
    (6638, 'Donner la clef et entrer.');

-- Réponses proposées par chaque question, dans l'ordre.
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (93, 0, 164),
    (35, 0, 282),
    (35, 1, 283),
    (35, 2, 561),
    (37, 0, 275),
    (341, 0, 350),
    (426, 0, 353),
    (341, 1, 351),
    (427, 0, 354),
    (341, 2, 352),
    (428, 0, 355),
    (121, 0, 374),
    (121, 1, 215),
    (243, 0, 196),
    (243, 1, 195),
    (243, 2, 566),
    (285, 0, 228),
    (285, 1, 227),
    (300, 0, 242),
    (300, 1, 237),
    (302, 0, 244),
    (302, 1, 238),
    (303, 0, 248),
    (303, 1, 245),
    (326, 0, 292),
    (326, 1, 366),
    (357, 0, 294),
    (357, 1, 293),
    (360, 0, 300),
    (376, 0, 306),
    (382, 0, 308),
    (384, 0, 309),
    (390, 0, 314),
    (396, 0, 316),
    (400, 0, 318),
    (457, 0, 386),
    (467, 0, 391),
    (469, 0, 393),
    (472, 0, 398),
    (477, 0, 402),
    (497, 0, 414),
    (537, 0, 563),
    (4331, 0, 3807),
    (537, 1, 504),
    (537, 2, 473),
    (560, 0, 474),
    (548, 0, 1596),
    (548, 1, 463),
    (548, 2, 488),
    (566, 0, 493),
    (589, 0, 3758),
    (620, 0, 528),
    (626, 0, 531),
    (630, 0, 534),
    (662, 0, 598),
    (674, 0, 599),
    (674, 1, 600),
    (675, 0, 602),
    (675, 1, 601),
    (1130, 0, 805),
    (1130, 1, 806),
    (1530, 0, 1164),
    (1531, 0, 1165),
    (1532, 0, 1166),
    (1532, 1, 1167),
    (1167, 0, 839),
    (1167, 1, 838),
    (1168, 0, 840),
    (1464, 0, 4840),
    (1595, 0, 1217),
    (1595, 1, 1215),
    (1595, 2, 1216),
    (1591, 0, 1219),
    (1591, 1, 1215),
    (1591, 2, 1216),
    (1596, 0, 1221),
    (1596, 1, 1215),
    (1596, 2, 1216),
    (1594, 0, 1223),
    (1594, 1, 1215),
    (1594, 2, 1216),
    (1609, 0, 1241),
    (1768, 0, 6697),
    (1768, 1, 6772),
    (1768, 2, 1419),
    (1768, 3, 1509),
    (1772, 0, 6697),
    (1772, 1, 6772),
    (1772, 2, 1419),
    (1772, 3, 1509),
    (1764, 0, 6697),
    (1764, 1, 6772),
    (1764, 2, 1419),
    (1764, 3, 1509),
    (1799, 0, 6697),
    (1799, 1, 6772),
    (1799, 2, 1419),
    (1799, 3, 1509),
    (1835, 0, 1597),
    (2501, 0, 2151),
    (2501, 1, 2147),
    (2502, 0, 2148),
    (2503, 0, 2150),
    (2527, 0, 2223),
    (2527, 1, 2224),
    (2527, 2, 2225),
    (2527, 3, 2226),
    (2527, 4, 2164),
    (2600, 0, 2222),
    (2600, 1, 2432),
    (2689, 0, 3719),
    (2689, 1, 2532),
    (2895, 0, 2533),
    (2650, 0, 2259),
    (2650, 1, 2262),
    (2650, 2, 2260),
    (2739, 0, 2358),
    (2742, 0, 2359),
    (2743, 0, 2360),
    (6963, 0, 6697),
    (6963, 1, 6772),
    (6963, 2, 1419),
    (6963, 3, 1509),
    (2888, 0, 2528),
    (2938, 0, 2575),
    (2940, 0, 2576),
    (2941, 0, 2579),
    (2942, 0, 2578),
    (2944, 0, 2580),
    (3057, 0, 2723),
    (3057, 1, 2724),
    (3092, 0, 2735),
    (3092, 1, 2736),
    (3118, 0, 2741),
    (3118, 1, 2787),
    (3121, 0, 2744),
    (3122, 0, 2745),
    (3123, 0, 2746),
    (3124, 0, 2747),
    (3125, 0, 2748),
    (3126, 0, 2749),
    (3126, 1, 2750),
    (3126, 2, 2751),
    (3126, 3, 2752),
    (3127, 0, 2754),
    (3129, 0, 2755),
    (3130, 0, 2756),
    (3131, 0, 2757),
    (3127, 1, 2753),
    (3133, 0, 2758),
    (3134, 0, 1970),
    (3135, 0, 2090),
    (3136, 0, 2761),
    (3148, 0, 2769),
    (3174, 0, 2796),
    (3175, 0, 2797),
    (3176, 0, 2798),
    (3176, 1, 2799),
    (3176, 2, 2800),
    (3258, 0, 2901),
    (3258, 1, 2898),
    (3415, 0, 3032),
    (3430, 0, 3039),
    (3430, 1, 3040),
    (3562, 0, 3143),
    (3563, 0, 3146),
    (3565, 0, 3147),
    (3563, 1, 3148),
    (3562, 1, 3144),
    (3564, 0, 3145),
    (4055, 0, 3531),
    (4670, 0, 4012),
    (5482, 0, 4590),
    (5483, 0, 4591),
    (5484, 0, 4592),
    (5485, 0, 4594),
    (5485, 1, 4593),
    (5486, 0, 4597),
    (7072, 0, 6638);

-- Effets des réponses.
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (282, 0, 'CLOSE', NULL, NULL, NULL),
    (561, 0, 'ASK_QUESTION', 659, NULL, NULL),
    (275, 0, 'ASK_QUESTION', 341, NULL, NULL),
    (350, 0, 'ASK_QUESTION', 426, NULL, NULL),
    (351, 0, 'ASK_QUESTION', 427, NULL, NULL),
    (352, 0, 'ASK_QUESTION', 428, NULL, NULL),
    (374, 0, 'ASK_QUESTION', 447, NULL, NULL),
    (215, 0, 'ASK_QUESTION', 268, NULL, NULL),
    (195, 0, 'ASK_QUESTION', 3282, NULL, NULL),
    (566, 0, 'ASK_QUESTION', 663, NULL, NULL),
    (228, 0, 'ASK_QUESTION', 287, NULL, NULL),
    (227, 0, 'ASK_QUESTION', 286, NULL, NULL),
    (242, 0, 'ASK_QUESTION', 307, NULL, NULL),
    (237, 0, 'ASK_QUESTION', 302, NULL, NULL),
    (238, 0, 'ASK_QUESTION', 303, NULL, NULL),
    (245, 0, 'ASK_QUESTION', 307, NULL, NULL),
    (292, 0, 'ASK_QUESTION', 356, NULL, NULL),
    (300, 0, 'ASK_QUESTION', 368, NULL, NULL),
    (309, 0, 'ASK_QUESTION', 385, NULL, NULL),
    (314, 0, 'ASK_QUESTION', 393, NULL, NULL),
    (386, 0, 'ASK_QUESTION', 458, NULL, NULL),
    (563, 0, 'ASK_QUESTION', 4331, NULL, NULL),
    (473, 0, 'ASK_QUESTION', 560, NULL, NULL),
    (1596, 0, 'CLOSE', NULL, NULL, NULL),
    (463, 0, 'CLOSE', NULL, NULL, NULL),
    (598, 0, 'ASK_QUESTION', 674, NULL, NULL),
    (600, 0, 'ASK_QUESTION', 675, NULL, NULL),
    (806, 0, 'CLOSE', NULL, NULL, NULL),
    (1164, 0, 'ASK_QUESTION', 1531, NULL, NULL),
    (1165, 0, 'ASK_QUESTION', 1532, NULL, NULL),
    (1167, 0, 'ASK_QUESTION', 1534, NULL, NULL),
    (839, 0, 'CLOSE', NULL, NULL, NULL),
    (838, 0, 'ASK_QUESTION', 1168, NULL, NULL),
    (840, 0, 'ASK_QUESTION', 1170, NULL, NULL),
    (4840, 0, 'CLOSE', NULL, NULL, NULL),
    (1241, 0, 'CLOSE', NULL, NULL, NULL),
    (1419, 0, 'ASK_QUESTION', 205, NULL, NULL),
    (2151, 0, 'ASK_QUESTION', 2506, NULL, NULL),
    (2147, 0, 'ASK_QUESTION', 2502, NULL, NULL),
    (2148, 0, 'ASK_QUESTION', 2503, NULL, NULL),
    (2150, 0, 'CLOSE', NULL, NULL, NULL),
    (2223, 0, 'ASK_QUESTION', 2603, NULL, NULL),
    (2224, 0, 'ASK_QUESTION', 2603, NULL, NULL),
    (2225, 0, 'ASK_QUESTION', 2603, NULL, NULL),
    (2226, 0, 'ASK_QUESTION', 2603, NULL, NULL),
    (2164, 0, 'ASK_QUESTION', 2603, NULL, NULL),
    (2222, 0, 'ASK_QUESTION', 2601, NULL, NULL),
    (2432, 0, 'ASK_QUESTION', 2815, NULL, NULL),
    (3719, 0, 'CLOSE', NULL, NULL, NULL),
    (2532, 0, 'ASK_QUESTION', 2895, NULL, NULL),
    (2259, 0, 'ASK_QUESTION', 2651, NULL, NULL),
    (2262, 0, 'ASK_QUESTION', 2654, NULL, NULL),
    (2260, 0, 'ASK_QUESTION', 2652, NULL, NULL),
    (2359, 0, 'ASK_QUESTION', 2743, NULL, NULL),
    (2360, 0, 'CLOSE', NULL, NULL, NULL),
    (2579, 0, 'CLOSE', NULL, NULL, NULL),
    (2724, 0, 'CLOSE', NULL, NULL, NULL),
    (2736, 0, 'CLOSE', NULL, NULL, NULL),
    (2787, 0, 'CLOSE', NULL, NULL, NULL),
    (2744, 0, 'ASK_QUESTION', 3122, NULL, NULL),
    (2745, 0, 'ASK_QUESTION', 3123, NULL, NULL),
    (2746, 0, 'ASK_QUESTION', 3124, NULL, NULL),
    (2747, 0, 'ASK_QUESTION', 3125, NULL, NULL),
    (2748, 0, 'ASK_QUESTION', 3126, NULL, NULL),
    (2754, 0, 'ASK_QUESTION', 3129, NULL, NULL),
    (2755, 0, 'ASK_QUESTION', 3130, NULL, NULL),
    (2756, 0, 'ASK_QUESTION', 3131, NULL, NULL),
    (2753, 0, 'ASK_QUESTION', 3128, NULL, NULL),
    (2758, 0, 'ASK_QUESTION', 3134, NULL, NULL),
    (1970, 0, 'ASK_QUESTION', 3135, NULL, NULL),
    (2090, 0, 'ASK_QUESTION', 3136, NULL, NULL),
    (2796, 0, 'ASK_QUESTION', 3175, NULL, NULL),
    (2901, 0, 'CLOSE', NULL, NULL, NULL),
    (3040, 0, 'CLOSE', NULL, NULL, NULL),
    (3143, 0, 'ASK_QUESTION', 3563, NULL, NULL),
    (3146, 0, 'ASK_QUESTION', 3565, NULL, NULL),
    (3147, 0, 'CLOSE', NULL, NULL, NULL),
    (3148, 0, 'CLOSE', NULL, NULL, NULL),
    (3144, 0, 'ASK_QUESTION', 3564, NULL, NULL),
    (4590, 0, 'ASK_QUESTION', 5483, NULL, NULL),
    (4591, 0, 'ASK_QUESTION', 5484, NULL, NULL),
    (4592, 0, 'ASK_QUESTION', 5485, NULL, NULL),
    (4594, 0, 'ASK_QUESTION', 5487, NULL, NULL),
    (4593, 0, 'ASK_QUESTION', 5486, NULL, NULL),
    (4597, 0, 'CLOSE', NULL, NULL, NULL);

-- Questions d'accueil des PNJ « Parler » qui n'en avaient pas.
UPDATE npc_templates SET greeting_question_id = 101 WHERE id = 26;
UPDATE npc_templates SET greeting_question_id = 93 WHERE id = 40;
UPDATE npc_templates SET greeting_question_id = 103 WHERE id = 41;
UPDATE npc_templates SET greeting_question_id = 60 WHERE id = 42;
UPDATE npc_templates SET greeting_question_id = 35 WHERE id = 52;
UPDATE npc_templates SET greeting_question_id = 30 WHERE id = 53;
UPDATE npc_templates SET greeting_question_id = 32 WHERE id = 54;
UPDATE npc_templates SET greeting_question_id = 37 WHERE id = 63;
UPDATE npc_templates SET greeting_question_id = 121 WHERE id = 79;
UPDATE npc_templates SET greeting_question_id = 134 WHERE id = 80;
UPDATE npc_templates SET greeting_question_id = 171 WHERE id = 81;
UPDATE npc_templates SET greeting_question_id = 174 WHERE id = 82;
UPDATE npc_templates SET greeting_question_id = 175 WHERE id = 83;
UPDATE npc_templates SET greeting_question_id = 243 WHERE id = 88;
UPDATE npc_templates SET greeting_question_id = 285 WHERE id = 92;
UPDATE npc_templates SET greeting_question_id = 295 WHERE id = 95;
UPDATE npc_templates SET greeting_question_id = 300 WHERE id = 97;
UPDATE npc_templates SET greeting_question_id = 326 WHERE id = 101;
UPDATE npc_templates SET greeting_question_id = 345 WHERE id = 102;
UPDATE npc_templates SET greeting_question_id = 353 WHERE id = 103;
UPDATE npc_templates SET greeting_question_id = 354 WHERE id = 104;
UPDATE npc_templates SET greeting_question_id = 357 WHERE id = 106;
UPDATE npc_templates SET greeting_question_id = 360 WHERE id = 107;
UPDATE npc_templates SET greeting_question_id = 376 WHERE id = 113;
UPDATE npc_templates SET greeting_question_id = 378 WHERE id = 114;
UPDATE npc_templates SET greeting_question_id = 379 WHERE id = 115;
UPDATE npc_templates SET greeting_question_id = 382 WHERE id = 117;
UPDATE npc_templates SET greeting_question_id = 384 WHERE id = 118;
UPDATE npc_templates SET greeting_question_id = 386 WHERE id = 119;
UPDATE npc_templates SET greeting_question_id = 389 WHERE id = 120;
UPDATE npc_templates SET greeting_question_id = 390 WHERE id = 121;
UPDATE npc_templates SET greeting_question_id = 396 WHERE id = 123;
UPDATE npc_templates SET greeting_question_id = 398 WHERE id = 124;
UPDATE npc_templates SET greeting_question_id = 400 WHERE id = 125;
UPDATE npc_templates SET greeting_question_id = 457 WHERE id = 132;
UPDATE npc_templates SET greeting_question_id = 459 WHERE id = 133;
UPDATE npc_templates SET greeting_question_id = 470 WHERE id = 137;
UPDATE npc_templates SET greeting_question_id = 467 WHERE id = 141;
UPDATE npc_templates SET greeting_question_id = 464 WHERE id = 142;
UPDATE npc_templates SET greeting_question_id = 469 WHERE id = 144;
UPDATE npc_templates SET greeting_question_id = 471 WHERE id = 145;
UPDATE npc_templates SET greeting_question_id = 472 WHERE id = 146;
UPDATE npc_templates SET greeting_question_id = 477 WHERE id = 147;
UPDATE npc_templates SET greeting_question_id = 497 WHERE id = 149;
UPDATE npc_templates SET greeting_question_id = 537 WHERE id = 153;
UPDATE npc_templates SET greeting_question_id = 548 WHERE id = 156;
UPDATE npc_templates SET greeting_question_id = 566 WHERE id = 159;
UPDATE npc_templates SET greeting_question_id = 589 WHERE id = 160;
UPDATE npc_templates SET greeting_question_id = 620 WHERE id = 166;
UPDATE npc_templates SET greeting_question_id = 626 WHERE id = 167;
UPDATE npc_templates SET greeting_question_id = 630 WHERE id = 169;
UPDATE npc_templates SET greeting_question_id = 662 WHERE id = 175;
UPDATE npc_templates SET greeting_question_id = 711 WHERE id = 180;
UPDATE npc_templates SET greeting_question_id = 923 WHERE id = 184;
UPDATE npc_templates SET greeting_question_id = 950 WHERE id = 188;
UPDATE npc_templates SET greeting_question_id = 950 WHERE id = 189;
UPDATE npc_templates SET greeting_question_id = 1239 WHERE id = 191;
UPDATE npc_templates SET greeting_question_id = 1558 WHERE id = 198;
UPDATE npc_templates SET greeting_question_id = 1241 WHERE id = 201;
UPDATE npc_templates SET greeting_question_id = 4516 WHERE id = 203;
UPDATE npc_templates SET greeting_question_id = 1583 WHERE id = 204;
UPDATE npc_templates SET greeting_question_id = 1238 WHERE id = 206;
UPDATE npc_templates SET greeting_question_id = 1221 WHERE id = 207;
UPDATE npc_templates SET greeting_question_id = 950 WHERE id = 211;
UPDATE npc_templates SET greeting_question_id = 950 WHERE id = 212;
UPDATE npc_templates SET greeting_question_id = 950 WHERE id = 213;
UPDATE npc_templates SET greeting_question_id = 1556 WHERE id = 217;
UPDATE npc_templates SET greeting_question_id = 950 WHERE id = 218;
UPDATE npc_templates SET greeting_question_id = 918 WHERE id = 233;
UPDATE npc_templates SET greeting_question_id = 944 WHERE id = 235;
UPDATE npc_templates SET greeting_question_id = 1032 WHERE id = 236;
UPDATE npc_templates SET greeting_question_id = 1276 WHERE id = 244;
UPDATE npc_templates SET greeting_question_id = 1130 WHERE id = 269;
UPDATE npc_templates SET greeting_question_id = 1183 WHERE id = 272;
UPDATE npc_templates SET greeting_question_id = 1126 WHERE id = 280;
UPDATE npc_templates SET greeting_question_id = 1149 WHERE id = 293;
UPDATE npc_templates SET greeting_question_id = 1530 WHERE id = 295;
UPDATE npc_templates SET greeting_question_id = 1160 WHERE id = 298;
UPDATE npc_templates SET greeting_question_id = 1167 WHERE id = 300;
UPDATE npc_templates SET greeting_question_id = 2831 WHERE id = 305;
UPDATE npc_templates SET greeting_question_id = 1208 WHERE id = 308;
UPDATE npc_templates SET greeting_question_id = 5695 WHERE id = 309;
UPDATE npc_templates SET greeting_question_id = 1242 WHERE id = 314;
UPDATE npc_templates SET greeting_question_id = 1272 WHERE id = 319;
UPDATE npc_templates SET greeting_question_id = 1317 WHERE id = 333;
UPDATE npc_templates SET greeting_question_id = 1313 WHERE id = 334;
UPDATE npc_templates SET greeting_question_id = 1424 WHERE id = 356;
UPDATE npc_templates SET greeting_question_id = 1464 WHERE id = 363;
UPDATE npc_templates SET greeting_question_id = 1529 WHERE id = 369;
UPDATE npc_templates SET greeting_question_id = 1562 WHERE id = 370;
UPDATE npc_templates SET greeting_question_id = 1563 WHERE id = 371;
UPDATE npc_templates SET greeting_question_id = 1564 WHERE id = 372;
UPDATE npc_templates SET greeting_question_id = 1595 WHERE id = 374;
UPDATE npc_templates SET greeting_question_id = 1591 WHERE id = 375;
UPDATE npc_templates SET greeting_question_id = 1596 WHERE id = 376;
UPDATE npc_templates SET greeting_question_id = 1594 WHERE id = 377;
UPDATE npc_templates SET greeting_question_id = 1609 WHERE id = 384;
UPDATE npc_templates SET greeting_question_id = 1632 WHERE id = 391;
UPDATE npc_templates SET greeting_question_id = 4565 WHERE id = 425;
UPDATE npc_templates SET greeting_question_id = 4565 WHERE id = 427;
UPDATE npc_templates SET greeting_question_id = 4565 WHERE id = 430;
UPDATE npc_templates SET greeting_question_id = 1769 WHERE id = 433;
UPDATE npc_templates SET greeting_question_id = 1768 WHERE id = 435;
UPDATE npc_templates SET greeting_question_id = 1766 WHERE id = 436;
UPDATE npc_templates SET greeting_question_id = 1772 WHERE id = 438;
UPDATE npc_templates SET greeting_question_id = 1764 WHERE id = 440;
UPDATE npc_templates SET greeting_question_id = 1799 WHERE id = 443;
UPDATE npc_templates SET greeting_question_id = 1835 WHERE id = 444;
UPDATE npc_templates SET greeting_question_id = 318 WHERE id = 520;
UPDATE npc_templates SET greeting_question_id = 318 WHERE id = 522;
UPDATE npc_templates SET greeting_question_id = 2330 WHERE id = 547;
UPDATE npc_templates SET greeting_question_id = 2330 WHERE id = 554;
UPDATE npc_templates SET greeting_question_id = 2330 WHERE id = 559;
UPDATE npc_templates SET greeting_question_id = 2330 WHERE id = 563;
UPDATE npc_templates SET greeting_question_id = 2490 WHERE id = 615;
UPDATE npc_templates SET greeting_question_id = 2501 WHERE id = 622;
UPDATE npc_templates SET greeting_question_id = 2568 WHERE id = 623;
UPDATE npc_templates SET greeting_question_id = 2521 WHERE id = 625;
UPDATE npc_templates SET greeting_question_id = 2520 WHERE id = 626;
UPDATE npc_templates SET greeting_question_id = 2782 WHERE id = 629;
UPDATE npc_templates SET greeting_question_id = 2525 WHERE id = 630;
UPDATE npc_templates SET greeting_question_id = 2527 WHERE id = 631;
UPDATE npc_templates SET greeting_question_id = 2587 WHERE id = 632;
UPDATE npc_templates SET greeting_question_id = 2773 WHERE id = 633;
UPDATE npc_templates SET greeting_question_id = 2600 WHERE id = 644;
UPDATE npc_templates SET greeting_question_id = 2689 WHERE id = 645;
UPDATE npc_templates SET greeting_question_id = 2642 WHERE id = 649;
UPDATE npc_templates SET greeting_question_id = 2633 WHERE id = 650;
UPDATE npc_templates SET greeting_question_id = 2619 WHERE id = 653;
UPDATE npc_templates SET greeting_question_id = 2650 WHERE id = 654;
UPDATE npc_templates SET greeting_question_id = 2822 WHERE id = 660;
UPDATE npc_templates SET greeting_question_id = 2846 WHERE id = 661;
UPDATE npc_templates SET greeting_question_id = 2821 WHERE id = 662;
UPDATE npc_templates SET greeting_question_id = 2845 WHERE id = 663;
UPDATE npc_templates SET greeting_question_id = 2736 WHERE id = 665;
UPDATE npc_templates SET greeting_question_id = 2737 WHERE id = 666;
UPDATE npc_templates SET greeting_question_id = 2738 WHERE id = 667;
UPDATE npc_templates SET greeting_question_id = 2739 WHERE id = 668;
UPDATE npc_templates SET greeting_question_id = 2742 WHERE id = 669;
UPDATE npc_templates SET greeting_question_id = 2748 WHERE id = 671;
UPDATE npc_templates SET greeting_question_id = 6963 WHERE id = 672;
UPDATE npc_templates SET greeting_question_id = 2831 WHERE id = 679;
UPDATE npc_templates SET greeting_question_id = 2844 WHERE id = 682;
UPDATE npc_templates SET greeting_question_id = 318 WHERE id = 691;
UPDATE npc_templates SET greeting_question_id = 2888 WHERE id = 701;
UPDATE npc_templates SET greeting_question_id = 2926 WHERE id = 704;
UPDATE npc_templates SET greeting_question_id = 2938 WHERE id = 705;
UPDATE npc_templates SET greeting_question_id = 2940 WHERE id = 706;
UPDATE npc_templates SET greeting_question_id = 2941 WHERE id = 707;
UPDATE npc_templates SET greeting_question_id = 2942 WHERE id = 708;
UPDATE npc_templates SET greeting_question_id = 2944 WHERE id = 710;
UPDATE npc_templates SET greeting_question_id = 4557 WHERE id = 711;
UPDATE npc_templates SET greeting_question_id = 3034 WHERE id = 733;
UPDATE npc_templates SET greeting_question_id = 3057 WHERE id = 739;
UPDATE npc_templates SET greeting_question_id = 3092 WHERE id = 744;
UPDATE npc_templates SET greeting_question_id = 3118 WHERE id = 753;
UPDATE npc_templates SET greeting_question_id = 3121 WHERE id = 755;
UPDATE npc_templates SET greeting_question_id = 3127 WHERE id = 756;
UPDATE npc_templates SET greeting_question_id = 3133 WHERE id = 757;
UPDATE npc_templates SET greeting_question_id = 3148 WHERE id = 763;
UPDATE npc_templates SET greeting_question_id = 3174 WHERE id = 777;
UPDATE npc_templates SET greeting_question_id = 3176 WHERE id = 778;
UPDATE npc_templates SET greeting_question_id = 3258 WHERE id = 795;
UPDATE npc_templates SET greeting_question_id = 3300 WHERE id = 801;
UPDATE npc_templates SET greeting_question_id = 3330 WHERE id = 807;
UPDATE npc_templates SET greeting_question_id = 3415 WHERE id = 818;
UPDATE npc_templates SET greeting_question_id = 3430 WHERE id = 819;
UPDATE npc_templates SET greeting_question_id = 3436 WHERE id = 823;
UPDATE npc_templates SET greeting_question_id = 3495 WHERE id = 832;
UPDATE npc_templates SET greeting_question_id = 4095 WHERE id = 833;
UPDATE npc_templates SET greeting_question_id = 3458 WHERE id = 839;
UPDATE npc_templates SET greeting_question_id = 3518 WHERE id = 840;
UPDATE npc_templates SET greeting_question_id = 3550 WHERE id = 842;
UPDATE npc_templates SET greeting_question_id = 3562 WHERE id = 844;
UPDATE npc_templates SET greeting_question_id = 3618 WHERE id = 851;
UPDATE npc_templates SET greeting_question_id = 3632 WHERE id = 852;
UPDATE npc_templates SET greeting_question_id = 4013 WHERE id = 911;
UPDATE npc_templates SET greeting_question_id = 4055 WHERE id = 913;
UPDATE npc_templates SET greeting_question_id = 4229 WHERE id = 955;
UPDATE npc_templates SET greeting_question_id = 4232 WHERE id = 956;
UPDATE npc_templates SET greeting_question_id = 4670 WHERE id = 983;
UPDATE npc_templates SET greeting_question_id = 5116 WHERE id = 1010;
UPDATE npc_templates SET greeting_question_id = 5482 WHERE id = 1037;
UPDATE npc_templates SET greeting_question_id = 6458 WHERE id = 1110;
UPDATE npc_templates SET greeting_question_id = 6483 WHERE id = 1112;
UPDATE npc_templates SET greeting_question_id = 6594 WHERE id = 1127;
UPDATE npc_templates SET greeting_question_id = 7070 WHERE id = 1163;
UPDATE npc_templates SET greeting_question_id = 7072 WHERE id = 1165;
UPDATE npc_templates SET greeting_question_id = 2330 WHERE id = 1220;

-- Placements des PNJ du client qui n'en avaient aucun.
INSERT INTO npc_placements (map_id, cell_id, template_id, orientation) VALUES
    (30, 296, 107, 1),
    (31, 278, 95, 1),
    (31, 294, 94, 1),
    (32, 313, 78, 1),
    (35, 329, 108, 3),
    (37, 223, 178, 1),
    (38, 415, 115, 3),
    (40, 403, 122, 3),
    (42, 198, 104, 1),
    (43, 207, 103, 1),
    (44, 176, 123, 1),
    (48, 367, 110, 1),
    (50, 192, 109, 1),
    (165, 241, 120, 1),
    (165, 242, 118, 1),
    (167, 216, 134, 1),
    (216, 342, 114, 1),
    (226, 302, 823, 3),
    (226, 367, 913, 5),
    (251, 272, 113, 3),
    (425, 63, 151, 3),
    (436, 179, 157, 1),
    (437, 401, 154, 3),
    (461, 242, 35, 1),
    (464, 221, 80, 1),
    (465, 168, 102, 7),
    (465, 221, 81, 1),
    (465, 258, 839, 3),
    (482, 223, 106, 1),
    (486, 270, 112, 3),
    (488, 99, 166, 1),
    (496, 237, 125, 1),
    (524, 148, 53, 1),
    (524, 404, 54, 1),
    (531, 195, 121, 1),
    (537, 238, 117, 1),
    (542, 135, 124, 1),
    (578, 324, 167, 3),
    (646, 283, 239, 1),
    (692, 240, 23, 1),
    (692, 282, 26, 1),
    (705, 177, 173, 1),
    (708, 223, 168, 1),
    (713, 323, 119, 1),
    (714, 283, 111, 1),
    (741, 217, 37, 1),
    (741, 253, 1076, 1),
    (748, 192, 45, 1),
    (750, 183, 42, 3),
    (761, 353, 745, 1),
    (765, 388, 743, 3),
    (804, 97, 144, 1),
    (818, 264, 640, 1),
    (829, 124, 143, 1),
    (832, 165, 140, 1),
    (832, 185, 142, 1),
    (863, 129, 141, 1),
    (900, 231, 51, 1),
    (909, 138, 97, 1),
    (945, 99, 169, 3),
    (949, 78, 66, 1),
    (1010, 141, 830, 1),
    (1014, 222, 153, 1),
    (1015, 165, 830, 1),
    (1052, 241, 830, 3),
    (1053, 253, 52, 1),
    (1057, 224, 57, 1),
    (1064, 231, 58, 1),
    (1066, 206, 62, 1),
    (1100, 194, 830, 1),
    (1174, 255, 82, 3),
    (1174, 270, 83, 3),
    (1191, 209, 169, 1),
    (1279, 297, 132, 3),
    (1374, 309, 129, 1),
    (1384, 338, 777, 1),
    (1405, 241, 170, 1),
    (1466, 183, 442, 3),
    (1469, 190, 437, 7),
    (1470, 128, 440, 3),
    (1510, 266, 430, 1),
    (1514, 356, 391, 1),
    (1514, 367, 425, 3),
    (1544, 154, 438, 1),
    (1546, 181, 436, 1),
    (1553, 179, 429, 1),
    (1554, 192, 433, 1),
    (1558, 223, 439, 1),
    (1559, 142, 89, 1),
    (1561, 180, 90, 1),
    (1562, 209, 91, 3),
    (1578, 130, 830, 1),
    (1657, 222, 842, 1),
    (1658, 135, 844, 1),
    (1665, 238, 127, 1),
    (1667, 295, 447, 1),
    (1679, 270, 971, 5),
    (1777, 253, 133, 1),
    (1779, 224, 146, 3),
    (1780, 227, 137, 5),
    (1781, 213, 147, 3),
    (1840, 240, 161, 3),
    (1844, 252, 162, 1),
    (2053, 238, 166, 1),
    (2064, 279, 427, 1),
    (2109, 402, 1163, 5),
    (2198, 167, 176, 1),
    (2985, 293, 774, 1),
    (4079, 303, 190, 3),
    (4096, 434, 204, 1),
    (4104, 540, 302, 3),
    (4104, 567, 303, 1),
    (4104, 585, 304, 1),
    (4104, 656, 301, 5),
    (4169, 615, 801, 1),
    (4177, 344, 212, 7),
    (4177, 545, 211, 3),
    (4179, 521, 568, 3),
    (4219, 474, 205, 3),
    (4223, 600, 201, 3),
    (4252, 643, 213, 1),
    (4259, 169, 191, 1),
    (4260, 502, 217, 3),
    (4260, 520, 198, 1),
    (4269, 658, 207, 3),
    (4275, 430, 208, 3),
    (4275, 448, 206, 7),
    (4299, 269, 189, 3),
    (4302, 344, 188, 7),
    (4304, 373, 1110, 1),
    (4309, 219, 218, 1),
    (4337, 544, 186, 3),
    (4337, 582, 187, 3),
    (4739, 153, 978, 1),
    (4739, 167, 938, 1),
    (4786, 286, 712, 3),
    (5867, 146, 295, 5),
    (5867, 155, 235, 1),
    (5867, 209, 911, 3),
    (6015, 166, 830, 3),
    (6021, 146, 244, 1),
    (6021, 155, 262, 1),
    (6044, 170, 309, 1),
    (6064, 196, 185, 1),
    (6158, 221, 180, 1),
    (6162, 211, 184, 3),
    (6166, 164, 233, 3),
    (6168, 330, 1127, 3),
    (6265, 126, 356, 3),
    (6269, 241, 680, 1),
    (6554, 213, 305, 3),
    (6570, 208, 679, 1),
    (6688, 227, 1112, 1),
    (6694, 137, 684, 1),
    (6698, 227, 310, 3),
    (6705, 182, 683, 1),
    (6706, 195, 367, 1),
    (6899, 253, 393, 1),
    (6949, 209, 443, 1),
    (7346, 282, 615, 1),
    (7411, 350, 537, 1),
    (7553, 294, 454, 1),
    (7603, 152, 830, 3),
    (7704, 268, 1010, 1),
    (7896, 350, 700, 1),
    (7897, 193, 633, 3),
    (7985, 408, 1090, 3),
    (7985, 423, 1140, 1),
    (7989, 196, 622, 3),
    (7989, 269, 665, 1),
    (8036, 103, 671, 1),
    (8036, 106, 661, 5),
    (8036, 177, 660, 1),
    (8036, 223, 663, 1),
    (8167, 267, 706, 3),
    (8177, 211, 621, 3),
    (8179, 142, 662, 3),
    (8181, 381, 653, 1),
    (8181, 385, 669, 3),
    (8182, 108, 668, 1),
    (8182, 399, 631, 1),
    (8184, 169, 667, 1),
    (8195, 301, 682, 3),
    (8200, 178, 623, 1),
    (8200, 294, 630, 1),
    (8236, 356, 707, 3),
    (8255, 251, 625, 3),
    (8255, 279, 626, 7),
    (8255, 300, 632, 3),
    (8256, 211, 629, 7),
    (8307, 239, 650, 1),
    (8317, 254, 708, 1),
    (8323, 250, 664, 1),
    (8323, 268, 649, 3),
    (8323, 389, 654, 3),
    (8333, 219, 642, 1),
    (8334, 349, 634, 1),
    (8348, 291, 636, 1),
    (8362, 284, 645, 3),
    (8364, 164, 681, 3),
    (8366, 253, 691, 5),
    (8366, 282, 692, 1),
    (8467, 213, 709, 3),
    (8482, 279, 694, 1),
    (8525, 326, 704, 1),
    (8737, 270, 766, 3),
    (8757, 669, 718, 1),
    (8779, 285, 771, 1),
    (8905, 198, 754, 1),
    (8973, 389, 759, 3),
    (8978, 250, 761, 3),
    (8978, 265, 762, 3),
    (8978, 310, 764, 3),
    (9052, 254, 748, 3),
    (9248, 385, 757, 1),
    (9457, 294, 1080, 1),
    (9460, 162, 740, 1),
    (9461, 135, 803, 1),
    (9463, 205, 741, 1),
    (9503, 343, 758, 3),
    (9590, 205, 774, 1),
    (9604, 364, 774, 7),
    (9638, 117, 818, 1),
    (9946, 298, 795, 1),
    (10129, 279, 695, 1),
    (10256, 212, 830, 1),
    (10257, 212, 830, 1),
    (11066, 307, 942, 1),
    (11104, 270, 928, 1),
    (11136, 265, 946, 1),
    (11234, 313, 941, 1),
    (11242, 153, 1077, 1),
    (11242, 254, 914, 3),
    (11554, 238, 957, 1),
    (11862, 224, 983, 1),
    (11927, 330, 1036, 3),
    (12034, 185, 1092, 3);

-- Étals des marchands du client qui n'en avaient pas.
INSERT INTO npc_sales (npc_template_id, position, item_template_id) VALUES
    (23, 0, 770),
    (26, 0, 1336),
    (26, 1, 497),
    (35, 0, 311),
    (35, 1, 351),
    (37, 0, 1407),
    (37, 1, 1408),
    (37, 2, 1409),
    (37, 3, 1410),
    (37, 4, 1411),
    (37, 5, 1412),
    (37, 6, 1413),
    (37, 7, 1414),
    (37, 8, 1415),
    (37, 9, 1416),
    (37, 10, 1417),
    (37, 11, 1418),
    (37, 12, 1419),
    (37, 13, 1420),
    (37, 14, 1421),
    (37, 15, 1422),
    (37, 16, 1423),
    (37, 17, 1424),
    (37, 18, 1425),
    (37, 19, 1434),
    (38, 0, 1326),
    (38, 1, 578),
    (40, 0, 1324),
    (40, 1, 494),
    (41, 0, 496),
    (41, 1, 1332),
    (42, 0, 493),
    (42, 1, 700),
    (42, 2, 1334),
    (43, 0, 1284),
    (43, 1, 1285),
    (43, 2, 1286),
    (43, 3, 1287),
    (43, 4, 1288),
    (43, 5, 1289),
    (43, 6, 1290),
    (43, 7, 1291),
    (43, 8, 1292),
    (43, 9, 1293),
    (43, 10, 1294),
    (43, 11, 1295),
    (43, 12, 1296),
    (43, 13, 1297),
    (43, 14, 1298),
    (43, 15, 1299),
    (43, 16, 1300),
    (43, 17, 1301),
    (43, 18, 1302),
    (43, 19, 1303),
    (45, 0, 1264),
    (45, 1, 1265),
    (45, 2, 1266),
    (45, 3, 1267),
    (45, 4, 1268),
    (45, 5, 1269),
    (45, 6, 1270),
    (45, 7, 1271),
    (45, 8, 1272),
    (45, 9, 1273),
    (45, 10, 1274),
    (45, 11, 1275),
    (45, 12, 1276),
    (45, 13, 1277),
    (45, 14, 1278),
    (45, 15, 1279),
    (45, 16, 1280),
    (45, 17, 1281),
    (45, 18, 1282),
    (45, 19, 1283),
    (46, 0, 1380),
    (46, 1, 1381),
    (46, 2, 1382),
    (46, 3, 1384),
    (46, 4, 1385),
    (46, 5, 1386),
    (46, 6, 1387),
    (46, 7, 1388),
    (46, 8, 1389),
    (46, 9, 1390),
    (46, 10, 1391),
    (46, 11, 1392),
    (46, 12, 1394),
    (46, 13, 1395),
    (46, 14, 1396),
    (46, 15, 1397),
    (46, 16, 1398),
    (46, 17, 1400),
    (46, 18, 1401),
    (46, 19, 1402),
    (47, 0, 500),
    (47, 1, 1304),
    (47, 2, 1305),
    (47, 3, 1306),
    (47, 4, 1307),
    (47, 5, 1308),
    (47, 6, 1309),
    (47, 7, 1310),
    (47, 8, 1311),
    (47, 9, 1312),
    (47, 10, 1313),
    (47, 11, 1314),
    (47, 12, 1315),
    (47, 13, 1316),
    (47, 14, 1317),
    (47, 15, 1318),
    (47, 16, 1319),
    (47, 17, 1320),
    (47, 18, 1321),
    (47, 19, 1322),
    (47, 20, 1323),
    (51, 0, 286),
    (51, 1, 492),
    (52, 0, 491),
    (57, 0, 579),
    (58, 0, 493),
    (58, 1, 494),
    (58, 2, 495),
    (58, 3, 496),
    (61, 0, 1091),
    (61, 1, 1130),
    (61, 2, 1165),
    (61, 3, 1166),
    (61, 4, 1167),
    (61, 5, 1168),
    (61, 6, 1169),
    (61, 7, 1170),
    (61, 8, 1171),
    (61, 9, 1172),
    (61, 10, 1173),
    (61, 11, 1174),
    (61, 12, 1175),
    (61, 13, 1176),
    (61, 14, 1177),
    (61, 15, 1178),
    (61, 16, 1179),
    (61, 17, 1180),
    (61, 18, 1181),
    (61, 19, 1514),
    (62, 0, 493),
    (62, 1, 494),
    (62, 2, 495),
    (62, 3, 496),
    (63, 0, 498),
    (63, 1, 499),
    (63, 2, 500),
    (66, 0, 497),
    (79, 0, 697),
    (79, 1, 1325),
    (79, 2, 1184),
    (79, 3, 1185),
    (79, 4, 1186),
    (79, 5, 1187),
    (79, 6, 1188),
    (79, 7, 1189),
    (79, 8, 1190),
    (79, 9, 1191),
    (79, 10, 1192),
    (79, 11, 1193),
    (79, 12, 1194),
    (79, 13, 1195),
    (79, 14, 1196),
    (79, 15, 1197),
    (79, 16, 1198),
    (79, 17, 1199),
    (79, 18, 1200),
    (79, 19, 1201),
    (79, 20, 1202),
    (79, 21, 1203),
    (81, 0, 311),
    (81, 1, 351),
    (92, 0, 351),
    (92, 1, 1730),
    (92, 2, 1973),
    (92, 3, 1975),
    (92, 4, 1731),
    (92, 5, 1736),
    (92, 6, 1977),
    (115, 0, 286),
    (115, 1, 1731),
    (115, 2, 1734),
    (115, 3, 1736),
    (115, 4, 1973),
    (115, 5, 1975),
    (115, 6, 1977),
    (115, 7, 1978),
    (115, 8, 1983),
    (115, 9, 1984),
    (115, 10, 1985),
    (115, 11, 1986),
    (115, 12, 2012),
    (133, 0, 951),
    (163, 0, 6660),
    (163, 1, 6662),
    (201, 0, 1460),
    (201, 1, 1468),
    (201, 2, 1459),
    (201, 3, 1463),
    (221, 0, 6601),
    (236, 0, 2012),
    (236, 1, 1986),
    (236, 2, 1985),
    (236, 3, 1984),
    (236, 4, 1983),
    (236, 5, 1978),
    (236, 6, 1977),
    (236, 7, 1975),
    (236, 8, 1973),
    (236, 9, 1730),
    (236, 10, 1731),
    (236, 11, 1736),
    (236, 12, 1734),
    (236, 13, 286),
    (236, 14, 311),
    (237, 0, 2012),
    (237, 1, 1986),
    (237, 2, 1985),
    (237, 3, 1984),
    (237, 4, 1983),
    (237, 5, 1978),
    (237, 6, 1977),
    (237, 7, 1975),
    (237, 8, 1973),
    (237, 9, 1730),
    (237, 10, 1731),
    (237, 11, 1736),
    (237, 12, 1734),
    (237, 13, 286),
    (239, 0, 1934),
    (239, 1, 1936),
    (239, 2, 1942),
    (239, 3, 1943),
    (239, 4, 1938),
    (239, 5, 1941),
    (239, 6, 1939),
    (239, 7, 1940),
    (244, 0, 2085),
    (244, 1, 311),
    (272, 0, 1946),
    (272, 1, 2111),
    (280, 0, 1463),
    (280, 1, 1459),
    (280, 2, 1460),
    (280, 3, 1468),
    (280, 4, 1473),
    (280, 5, 1539),
    (280, 6, 1560),
    (280, 7, 1561),
    (280, 8, 1562),
    (280, 9, 1520),
    (297, 0, 8319),
    (297, 1, 8316),
    (297, 2, 8318),
    (297, 3, 8317),
    (297, 4, 2092),
    (297, 5, 7529),
    (297, 6, 7530),
    (297, 7, 7528),
    (297, 8, 7531),
    (297, 9, 2091),
    (297, 10, 2093),
    (297, 11, 2239),
    (300, 0, 1866),
    (300, 1, 1865),
    (300, 2, 1864),
    (300, 3, 1867),
    (300, 4, 1863),
    (300, 5, 1862),
    (300, 6, 1868),
    (300, 7, 1860),
    (300, 8, 1861),
    (300, 9, 2111),
    (313, 0, 1468),
    (313, 1, 1732),
    (313, 2, 1733),
    (314, 0, 1468),
    (314, 1, 1732),
    (314, 2, 1733),
    (379, 0, 2542),
    (384, 0, 1336),
    (463, 0, 286),
    (463, 1, 492),
    (472, 0, 1945),
    (482, 0, 493),
    (482, 1, 494),
    (482, 2, 495),
    (482, 3, 496),
    (482, 4, 922),
    (484, 0, 454),
    (502, 0, 286),
    (502, 1, 1731),
    (502, 2, 1730),
    (502, 3, 1736),
    (502, 4, 1973),
    (502, 5, 1975),
    (502, 6, 1977),
    (502, 7, 1978),
    (502, 8, 1983),
    (502, 9, 1984),
    (502, 10, 1985),
    (502, 11, 1986),
    (502, 12, 2012),
    (502, 13, 6765),
    (502, 14, 311),
    (502, 15, 1734),
    (503, 0, 498),
    (503, 1, 499),
    (503, 2, 500),
    (564, 0, 1934),
    (564, 1, 1936),
    (564, 2, 1938),
    (564, 3, 1939),
    (564, 4, 1940),
    (564, 5, 1941),
    (564, 6, 1942),
    (564, 7, 1943),
    (577, 0, 1946),
    (597, 0, 579),
    (622, 0, 7042),
    (679, 0, 7401),
    (679, 1, 7402),
    (679, 2, 7412),
    (682, 0, 7045),
    (682, 1, 7047),
    (682, 2, 7046),
    (682, 3, 7055),
    (694, 0, 6987),
    (694, 1, 7007),
    (694, 2, 7332),
    (694, 3, 7004),
    (694, 4, 7008),
    (694, 5, 7333),
    (694, 6, 7005),
    (694, 7, 7009),
    (694, 8, 7334),
    (694, 9, 7006),
    (694, 10, 7331),
    (694, 11, 7335),
    (694, 12, 7336),
    (694, 13, 7337),
    (694, 14, 7338),
    (694, 15, 9474),
    (694, 16, 9475),
    (694, 17, 9476),
    (704, 0, 7359),
    (704, 1, 7360),
    (704, 2, 7361),
    (704, 3, 7362),
    (704, 4, 7363),
    (704, 5, 7364),
    (704, 6, 7365),
    (704, 7, 7366),
    (704, 8, 7367),
    (704, 9, 7371),
    (704, 10, 7372),
    (704, 11, 7330),
    (730, 0, 7931),
    (771, 0, 597),
    (771, 1, 7799);
