# Émulateur Dofus 1.29.1 (local)

Serveur écrit de zéro, pour jouer seul en local avec ton propre client 1.29.1 et y expérimenter
des concepts de gameplay. Le dépôt doit rester **privé** : `lang/` et les migrations du monde contiennent des
données d'Ankama. Le client lui-même n'est pas inclus.

## Ce qui fonctionne

- Connexion, liste des serveurs (nom, description et illustration réglables), création, suppression et
  choix des personnages.
- Première connexion d'un personnage : cinématique d'introduction (qu'on peut passer), puis fenêtre de bienvenue.
- Entrée en jeu, déplacements, changements de carte par les bords, les portes et les escaliers.
- Discussion sur tous les canaux, messages privés.
- PNJ et groupes de monstres sur les cartes ; les groupes se promènent tout seuls.
- Dialogues des PNJ, avec les réponses qui enchaînent ou téléportent. Les enchaînements absents du client sont
  repris de la base publique StarLoco quand le serveur sait faire tout ce que la réponse demande
  (`tools/generate_dialog_migrations.py`).
- Zaaps : arriver sur la carte d'un zaap le mémorise (« Tu viens de mémoriser un nouveau zaap. ») ; la liste ne propose
  que les zaaps connus de la super-zone (continent amaknien, Incarnam, Duty Free). Un trajet coûte 10 kamas par carte de
  distance à vol d'oiseau, le quart à Incarnam. Les personnages créés avant cette règle les connaissent tous. Réglages :
  `emu.zaaps.kamas-per-map` (0 : gratuit) et `emu.zaaps.known-from-start` (`ZaapDiscoveries`, `ZaapFares`).
- Zaapis : 38 à Bonta et 37 à Brâkmar. Chacun mène à tous ceux de sa cité (hôtels de vente, ateliers, tavernes…) pour
  20 kamas, ou 10 pour un citoyen de cette cité.
- Objets du décor : les puits donnent de 1 à 10 eaux puis restent vides deux minutes (tous les joueurs de la
  carte voient le puits se vider et se remplir) ; les sources de jouvence (personnages jusqu'au niveau 5) et les
  marmites rendent toute la vie ; les statues de classe ramènent à Incarnam, à tout niveau.
- **Statues de classe** (table `class_statues`, V163) : chaque classe commence au pied de sa statue d'Incarnam, y revient par
  les statues du continent, et arrive à sa statue d'Astrub (à Pandala pour le Pandawa) en partant avec Avaulé Ganymede.
  `emu.characters.start-map-id` et `emu.characters.incarnam-map-id`, à 0 par défaut, imposent la même carte à toutes.
- **Portes à leviers et à dalles** (table `gates`, V109) : une porte s'ouvre 30 secondes quand chaque dalle est occupée
  par un joueur, ou porte l'objet attendu, et que quelqu'un tire le levier ; sans levier, elle s'ouvre sous les pieds.
  Les grottes aux attitudes demandent de 5 à 9 joueurs et le donjon des larves deux ; à celui d'Incarnam, un seul joueur
  suffit, sur n'importe laquelle des trois dalles (V164). Au labyrinthe du Minotoror, un levier ouvre le passage entre la
  salle voisine et la suivante, dans sa direction, et referme tous les autres.
- Poubelles des villes : un coffre commun à tous, vidé au redémarrage. Foire du Trool : la canne à koinkoin coûte dix
  kamas à Krip Soue et sert une fois, un essai sur deux réussit, le koinkoin s'échange contre un lot ; la machine de
  force est gratuite ; les fées d'artifice se fabriquent sans métier. Objets sans menu (table `touchable_objects`) : la
  grille du donjon des squelettes prend la clef, les pierres des kwakeres réveillent leur gardien.
- **Maisons** : le clic sur la porte d'une maison donne son propriétaire, et fait entrer, acheter ou vendre. Une maison
  abandonnée coûte de 100 000 kamas (une pièce) à 2 000 000 (cinq et plus) ; 49 maisons ne se vendent pas, parce qu'un
  PNJ, des monstres ou une quête s'y trouvent, ou qu'elles mènent ailleurs (`tools/generate_houses_migration.py`, V86).
  Une maison appartient à un compte, qui n'en a qu'une. Son propriétaire la met en vente, change le prix ou renonce, à la
  porte ou de l'intérieur, et met les visiteurs à la porte ; la Potion de Foyer l'y ramène. Chaque coffre d'une maison
  possédée garde ses objets et ses kamas, dans la même fenêtre que la banque. La porte et chaque coffre peuvent avoir un
  code ; sans code, n'importe qui entre et se sert. À la vente, le prix, le contenu des coffres et leurs kamas vont à la
  banque du vendeur, même absent, et les codes disparaissent.
  Maisons de guilde : de l'intérieur, le propriétaire partage sa maison avec sa guilde (une par tranche de dix niveaux)
  et choisit ce qu'elle y gagne : entrer ou ouvrir les coffres sans code, s'y téléporter, s'y reposer deux fois plus
  vite, montrer le blason sur la porte aux membres ou à tous, et refuser la porte ou les coffres aux autres. Le partage
  cesse avec la vente, le départ du propriétaire ou la fin de la guilde.
- Inventaire : objets, kamas, équipement porté (avec ses bonus sur la fiche de caractéristiques et son
  apparence vue par tous), objets jetés. Pour porter un objet, il faut son niveau et remplir ses conditions
  telles que le client les affiche (caractéristiques totales ou de base, classe, sexe, niveau, kamas, objet
  possédé…) ; un objet dont les conditions ne tiennent plus, par exemple après avoir retiré celui qui donnait
  la force nécessaire, retourne dans le sac. Les conditions « quête en cours » (`Qa`) et
  d'alignement (camp `Ps`, niveau `Pa`, grade affiché `PP`, don `Pg`) sont vérifiées, comme celles de métier
  (niveau `PJ`, outil en main `Pj`), de mariage (`PR`) et de maître du jeu (`PX`). Au-delà de ses pods (1000 + 5 par point de force + bonus de pods), un
  personnage ne peut plus se déplacer. Les réponses de PNJ peuvent donner des objets ou des kamas.
- Objets au sol : un objet du sac se pose sur une cellule libre à côté du personnage, à la vue de toute la carte, et va au
  premier qui s'y arrête, s'il a assez de pods. Il disparaît au bout de 10 minutes (3 heures dans une maison) ou au
  redémarrage du serveur. Un objet favori, lié ou de quête ne se pose pas.
- Tous les objets, panoplies et recettes du client 1.29.1 sont dans la base ; ceux que l'ancien relevé n'avait pas viennent
  des textes du client et de la base publique de StarLoco (`tools/generate_missing_items_migration.py`, V133).
- Panoplies (151 du client) : à partir de deux objets portés d'une même panoplie, son bonus s'ajoute à la fiche
  selon le nombre d'objets portés, et le client l'affiche dans l'inventaire (paquet `OS`). Le bonus compte pour les
  conditions des autres objets. Un objet de panoplie ne se porte qu'une fois (pas deux anneaux identiques). Les
  bonus viennent de la base d'iCore (le client 1.29.1 ne les a pas) ; les réductions de dommages (effets 183 et
  184) sont affichées mais pas encore appliquées.
- Obvijevans (cape, chapeau, amulette, anneau) : déposé sur l'objet porté du type qu'il affectionne, l'Obvijevan s'y
  associe et lui donne son apparence, vue par tous pour la coiffe et la cape (« Vous ne pouvez pas équiper un objet
  vivant directement » sinon, ou si l'objet n'est pas échangeable). On le nourrit d'un objet du même type pris dans
  le sac : il gagne la moitié du niveau de l'objet en expérience, jusqu'au niveau 20 (paliers du client), et chaque
  niveau débloque une apparence à choisir. Un second repas en moins de douze heures le rend obèse, et obèse il refuse
  de manger jusqu'à ce que les douze heures soient passées ; trois jours sans repas le rendent maigre (l'humeur est
  mise à jour à la connexion et à chaque action). Dissocié, il revient dans le sac avec son niveau, son apparence et
  son humeur. Porté, il parle de temps en temps (toutes les trente minutes environ, plus tôt après un combat ou un
  coup critique) : le client choisit la phrase selon l'humeur (effet 971) et le niveau (effet 974) que lui donne le
  serveur, et l'envoie une fois sur cent à toute la carte, que le serveur relaie telle quelle.
- Incarnations : les cinq Tourmenteurs, les quatre armes des bandits Magik Riktus (V134), les neuf armes des héros du
  Wakfu TCG et le Bâton du Manitou Zoth (V135) donnent leur allure et leurs sorts à celui qui les porte. L'arme gagne l'expérience de ses combats contre des monstres, jusqu'au niveau 50 ; ses bonus
  grandissent avec elle, et ses sorts prennent un niveau tous les dix niveaux. Une incarnation va à pied, et il faut une
  minute de repos entre deux.
- Objets d'apparat Retro : utilisés, ils donnent leur apparence à l'objet porté au même emplacement (bouton
  « Dissocier » pour la retirer) ; ils ne se portent jamais à la place de cet objet.
- Familiers (54 du client 1.29, `V53`) : neufs, ils n'ont aucun bonus. Une ressource qu'ils aiment, déposée sur
  l'emplacement du familier porté, compte pour un repas ; trois repas donnent un point (10 pods, 5 en initiative),
  jusqu'au maximum du familier. Nourri trop tôt, il devient obèse, puis fait une indigestion (un point de vie en
  moins, repas perdu) ; oublié, il maigrit, puis perd un point de vie à chaque retour en jeu. Les dévoreurs d'âmes
  grandissent avec les monstres vaincus en les portant. Une défaite (hors défi) coûte un point de vie, que la poudre
  d'Eniripsa rend ; à zéro, le familier devient un fantôme. Doro le Blak (temple Xélor) et Oshima le ressuscitent
  contre une poudre de résurrection : il garde ses bonus et revient avec un point de vie. Une potion Eupéoh fait
  dépasser d'un dixième ses maximums au familier porté dont elle porte le nom (une seule dose). Le chanil d'Oshimo garde
  un familier contre un certificat : 10 kamas par heure depuis son dernier repas plus un forfait (sa puissance) pour le
  déposer, 10 kamas par heure de garde plus un pour le reprendre, tel qu'il était et sans avoir eu faim (`Kennel`).
- PNJ marchands : acheter à leur étal (objets neufs, effets tirés au hasard), leur revendre n'importe quel
  objet du sac pour le dixième de son prix.
- Zone Duty Free du serveur de test d'Ankama (neuf cartes en 0,0, dans leur propre super-zone, la 2, avec sa propre carte du monde ; on y vient par `!shop`, et son zaap ramène
  gratuitement à ceux d'Incarnam et du continent déjà découverts (à ceux d'Incarnam si le joueur n'en connaît aucun), sans retour : table `waypoint_links` de la base monde) : des vendeurs qui
  vendent tous les objets de leur catégorie (amulettes, anneaux, bottes, ceintures, coiffes, capes et sacs, Dofus,
  boucliers, familiers, dragodindes, pierres d'âme, un vendeur par type d'arme, sans les armes éthérées), plus le pain, les
  potions, les potions d'oubli, les parchemins, les runes, les clés, et des vendeurs de cosmétiques (obvijevants
  et les 616 objets d'apparat Retro ; les objets 1.29 sans effet restent sur les étals ordinaires). Au plus 150 objets par étal : au-delà, deux vendeurs (1-50 et 51 et plus).
  `emu.duty-free.enabled: false` (variable `EMU_DUTYFREE_ENABLED`, vrai par défaut, réglable serveur par serveur) ferme la zone :
  `!shop` ne marche plus et disparaît de `!help`, qui s'y était déconnecté revient à son point de sauvegarde, et s'être sauvegardé
  à son zaap ne compte plus (retour à la statue de sa classe). Les maîtres du jeu y vont encore par la console (`DutyFreeAccess`).
- Échange entre deux joueurs de la même carte : objets du sac et kamas, conclu quand les deux ont validé.
- Banque : « Consulter son coffre personnel » chez un banquier ouvre le coffre du compte, partagé par tous ses
  personnages. Chaque consultation coûte un kama par objet différent rangé dans le coffre (le banquier annonce le
  prix) ; sans cette somme, le coffre reste fermé. On y dépose et on en retire des objets du sac (pas ceux
  portés), qui s'empilent comme dans le sac et gardent leurs effets, et des kamas.
- Hôtels de vente : les 56 vendeurs d'Astrub, de Bonta, de Brâkmar, de Pandala… tiennent chacun le marché de leur
  carte (types d'objets, niveau maximal, taxe, ventes par compte et durée dans la base monde). On vend des lots de 1, 10 ou 100
  contre une taxe jamais rendue ; l'acheteur voit le lot le moins cher de chaque taille, le prix moyen des ventes des
  30 derniers jours et les changements en direct. Les kamas vont à la banque du vendeur, prévenu tout de suite ou à
  sa prochaine connexion ; un lot invendu à temps retourne à sa banque.
- Mode marchand : « Organiser mon magasin » garnit un étal de 20 objets au plus, chacun à son prix. « Passer en mode
  marchand » coûte un millième de la valeur du magasin (au moins un kama), déconnecte le joueur et laisse son
  personnage vendre à sa place, à cinq marchands par carte au plus. Les autres joueurs lui achètent au détail ; il
  disparaît quand tout est vendu ou quand son joueur revient, et celui-ci reçoit alors les kamas des ventes.
- Dragodindes : les 71 races du client, chacune avec son certificat. Aux enclos publics (Bonta, Brâkmar et le
  village d'Amakna, 12 cartes), la barrière (« Accéder ») ouvre l'étable : chacun y voit ses dragodindes, y dépose un
  certificat (un certificat vierge, par exemple donné avec `ITEM 7808`, donne une dragodinde neuve de niveau 1),
  range une dragodinde dans un certificat (qui s'échange et la garde avec son nom et son niveau), équipe sa
  dragodinde ou la laisse à l'étable. La dragodinde équipée se renomme, se libère et se monte dès le niveau 60 :
  le cavalier change d'allure pour tous, son familier retourne dans le sac, et il reçoit les bonus de la race
  au prorata du niveau de la dragodinde (les effets du certificat valent pour le niveau 100). En combat, la
  dragodinde chevauchée prend la part d'expérience réglée dans sa fiche (0 à 90 %) et monte jusqu'au niveau 100.
  Elle porte aussi des objets (Ctrl + D, ou depuis sa fiche), 500 pods plus 15 par niveau : elle se décharge avant
  de quitter son cavalier.
  Élevage : une dragodinde laissée en liberté dans un enclos public (10 par joueur et par enclos) y est vue de tous,
  s'y promène et se sert des objets d'élevage qu'elle rencontre. Un baffeur baisse sa sérénité et une caresseuse la
  monte ; le foudroyeur donne de l'endurance à une dragodinde agressive, la dragofesse de l'amour à une dragodinde
  sereine, l'abreuvoir de la maturité entre les deux, la mangeoire de l'énergie. Les objets de la cité ne s'usent
  pas ; chacun peut en poser 10 à lui par enclos, qui perdent un point de résistance par usage, et les reprendre
  avec un démonteur. L'émote « Faire signe » appelle ses dragodindes. La fatigue (240 au plus) redescend de 10 par
  heure. Une dragodinde se monte une fois adulte, avec de l'énergie : elle en perd 1 par changement de carte et en
  retrouve en mangeant (poisson, viande ou kaliptus). `emu.mounts.wandering=false` fige les enclos.
  Du Dofus Retro 1.50 : 66 objets d'enclos de plus, fabriqués par les bricoleurs, dont l'efficacité est écrite sur
  l'objet (`breeding_items.gain`) ; les filets amélioré (20 %) et robuste (40 %), à porter sans monture équipée ; les
  certificats sans poids. La Potion Kraméléhone (2), que préparent les alchimistes selon une recette à nous, donne le
  gène Caméléon à la dragodinde équipée.
  Reproduction : une femelle et un mâle adultes, de niveau 5 (dès le niveau 1 pour une sauvage), avec 7 500 d'amour et
  d'endurance, se cherchent dans l'enclos et s'accouplent en se rencontrant, même s'ils n'ont pas le même
  propriétaire. La gestation dure 48 h, plus 12 h par génération. À terme, la femelle met bas (1 à 3 petits) quand son
  propriétaire ouvre l'étable ou l'y range ; après 7 jours, les petits ne survivent pas. Leur race vient des deux
  parents ou de leurs ancêtres, selon les 63 croisements de la 1.29 (`mount_crossings`), et la fiche montre leur arbre.
  20 reproductions au plus, et la castration y met fin. Les parents sauvages s'enfuient une fois leur part faite.
  Capacités : un petit sur 21 en a une de naissance, un sur 11 en reçoit une de ses parents (deux sur 11 si l'un est
  prédisposé génétique). Infatigable double l'énergie et les repas, Porteuse donne 25 pods par niveau au lieu de 15,
  Reproductrice agrandit les portées, Sage double l'expérience, Endurante, Amoureuse et Précoce doublent leur jauge,
  Prédisposée génétique transmet mieux sa race. La fiche les montre.
  Capture : avec un filet de capture en main (objet 597) et le sort « Apprivoisement de monture » encore actif à la fin
  d'un combat gagné, on peut capturer une des dragodindes sauvages vaincues, une seule par combat. Chances : sort
  (5 à 35 %), filet (10 %) et race (15 % pour l'Amande et la Rousse, 5 % pour la Dorée). Le certificat arrive dans le
  butin et le filet est consommé ; en cas d'échec, il reste. Le même sort donne à la dragodinde chevauchée 5 à 35 %
  d'expérience en plus.
  Enclos de guilde : les 437 autres enclos des cartes se vendent, de 395 000 à 4 295 000 kamas selon leur taille
  (`tools/generate_guild_parks_migration.py`, V104). Le meneur en achète un par tranche de dix niveaux de la guilde, le
  met en vente, change le prix ou renonce, à la barrière ; le prix d'une revente va à la banque du meneur vendeur. La
  guilde s'y partage la place (sa taille, pour les dragodindes en liberté comme pour les objets d'élevage), et chacun y
  fait ce que permettent ses droits : ouvrir l'étable, poser et reprendre des objets, rentrer à l'étable les dragodindes
  des autres. Quand un enclos est vendu ou qu'un membre s'en va, ses dragodindes l'attendent dans la prochaine étable
  qu'il ouvre.
- Métiers (33 du client, dont les 11 spécialisations de forgemagie) : les maîtres de métier les apprennent
  (« Apprendre le métier de … » : bûcheron, mineur, paysan, alchimiste, pêcheur, boulanger, bijoutier, cordonnier,
  sculpteurs, forgeur de boucliers, bricoleur), sans limite de nombre, comme dans le Retro remastered ; il faut
  toutefois le niveau 30 dans tous ses métiers pour en apprendre un autre, le niveau 65 dans son
  métier de base pour une spécialisation ; sinon le maître refuse. Le livre des métiers montre niveau, expérience
  (table de la 1.29, jusqu'au niveau 100) et compétences : ressources récoltables selon le niveau (quantité et durée),
  cases et chance des ateliers. Chaque niveau de métier rapporte 5 pods, et le niveau 100 1 000 de plus.
  `emu.jobs.experience-rate` multiplie l'expérience de métier gagnée (1 par défaut). Les métiers sans maître dans la
  base (forgeurs, tailleur, chasseur, boucher, poissonnier, spécialisations) s'apprennent pour l'instant avec `JOB`.
- Récolte (bûcheron, mineur, paysan, alchimiste, pêcheur ; 53 ressources) : il faut exercer le métier au niveau
  requis et porter son outil (le client propose alors les compétences du métier ; sinon « Vous devez équiper votre
  outil pour cette action »). La récolte dure 12 s moins 0,1 s par niveau de métier, rapporte de 1 à 2 exemplaires au
  niveau requis et un de plus tous les 5 niveaux (toujours un poisson à la pêche), affiche la quantité au-dessus du
  personnage et donne l'expérience de métier de la ressource. Tous les joueurs de la carte voient la ressource
  s'épuiser ; elle repousse trois minutes plus tard. Une pêche remonte l'un des poissons de l'endroit, au hasard
  (`V108`, d'après la base publique StarLoco).
- Protecteurs de ressources (57, `V108`, d'après la base publique StarLoco) : dès le niveau 30 du métier, une récolte
  sur cent réveille le protecteur de la ressource, qui attaque aussitôt. Il est de niveau 10 contre un personnage de
  moins de 40, puis gagne 10 niveaux tous les 40 (50 au plus). `emu.jobs.protector-chance` règle la chance, en
  pour cent. Les vaincre fait avancer leurs trois succès ; leur âme ne se capture pas.
- Ateliers (2 129 recettes du client, 31 ateliers) : avec le métier et son outil en main, l'atelier ouvre la fenêtre
  de fabrication avec autant de cases que le niveau de métier (2 avant le niveau 10, puis 3 et une de plus tous les
  20 niveaux, 9 au niveau 100). Valider consomme les ingrédients posés, même si la recette n'existe pas (« Cette
  recette ne donne rien ») ou rate (« La recette est bonne mais a échoué »). Une recette qui laisse deux cases vides
  réussit toujours, sinon 50 % avant le niveau 10, puis 54 % et 5 % de plus par dizaine. Réussie, elle donne l'objet
  (effets tirés au hasard) et de l'expérience de métier selon le nombre d'ingrédients (table d'iCore : plus rien
  quand la recette est trop simple pour le niveau). On choisit combien de fois la refaire avant de valider, et on peut arrêter la
  série ou reposer les ingrédients de la dernière. Une rune de signature posée avec les ingrédients inscrit « Fabriqué
  par » et le nom de l'artisan sur l'objet.
- Concasseur de Munster (atelier de forgemagie de Bonta) : ouvert à tous, il brise jusqu'à 50 équipements à la fois et
  rend des runes, environ la moitié de chaque effet et bien moins pour les effets rares (PA, PM…). La formule est la
  nôtre : celle du Retro n'est pas publique.
- Travail à deux : un artisan, outil en main à quelques pas de son atelier, peut inviter un joueur (« Inviter à… » dans
  son menu) ; en mode public (livre des métiers), les autres peuvent le solliciter (« Demander à… »). Chacun pose des
  ingrédients, dans les cases de l'artisan. Le client reçoit l'objet et paie en objets ou en kamas, dans tous les cas
  ou seulement en cas de réussite. Le client choisit
  combien d'objets il commande, chacun avec son paiement ; l'artisan signe en cochant une case, avec une de ses runes.
  Le livre posé dans chaque atelier liste les artisans en mode public, avec leur niveau et leurs conditions (payant,
  gratuit en cas d'échec, sans ressources, nombre minimal d'ingrédients). Leur position n'y est que s'ils sont dans un atelier,
  ou s'ils ont activé la rune de leur métier (V129), qui la donne partout jusqu'à la déconnexion.
- Forgemagie à deux : le client confie un sac d'objets et de runes au forgemage, fixe son paiement et valide. L'artisan
  pose alors un objet et des runes de ce sac sur l'établi, les fusionne une fois ou à la suite, et peut signer avec ses
  runes. Tout reste au client, qui peut rouvrir son sac à tout moment ; le paiement est dû une seule fois, à la première
  tentative. Nous avons choisi cette règle : celle du Retro n'est pas publique.
- Armes éthérées : elles perdent un point de résistance à chaque combat (hors défi) où elles sont portées, et se
  dématérialisent à zéro. Le forgeron ou le sculpteur de leur type les répare à son atelier avec une potion de métal
  liquide (lames) ou de copeaux de bois (arcs, baguettes, bâtons) : 1 à 3 points, 4 à 6 ou 7 à 12 selon la potion, sans
  dépasser le maximum. La potion est perdue si la réparation échoue, l'arme non (`EtherealWeapon`).
- Forgemagie (15 ateliers, 48 runes, 12 potions) : l'atelier de forgemagie améliore un objet de son type avec une
  rune ou une potion, une de chaque par tentative. Chaque point d'effet a un poids (celui de la plus petite rune de
  l'effet : 1 pour la force, 1/3 pour la vitalité, 100 pour un PA…). La chance de réussite d'une rune est celle
  d'iCore : elle baisse avec le poids de l'objet et de la rune, et beaucoup pour un effet exotique (x0,25) ou déjà
  au maximum du modèle (x0,15). Réussite critique dans la première moitié des chances (l'effet est ajouté, rien
  n'est perdu), neutre sinon (d'autres effets perdent le poids de la rune), échec (le poids de la rune est perdu).
  Puits : le poids perdu s'accumule sur l'objet, invisible pour le client ; tant qu'il vaut au moins le poids de la
  rune, c'est lui qui paie. Une rune réduit d'abord le malus contraire. Les potions changent les dégâts neutres
  d'une arme en dégâts de leur élément (50, 65 ou 85 % des dégâts selon la potion), avec une chance qui monte avec
  le niveau de métier. Chaque tentative consomme la rune ou la potion et rapporte 10 d'expérience de forgemage.
  `emu.jobs.forgemagic-rate` multiplie les chances des runes (1 par défaut). Une rune de signature
  inscrit « Modifié par » si la tentative réussit.
- Amis et ennemis (par compte), attitudes, smileys, changement d'orientation.
- Un ami qui entre en jeu est annoncé, sauf si on a coupé l'avertissement (retenu par compte).
- Une annonce toutes les 30 s dans les canaux commerce et recrutement, et jamais deux fois de suite le même message ; les
  maîtres du jeu en sont dispensés (`FloodGuard`).
- **Attitudes à apprendre** (table `character_emotes`, V41 de la sauvegarde) : un nouveau personnage ne sait que
  s'asseoir ; ceux d'avant gardent leurs vingt attitudes. Les autres viennent des socles rouges des grottes
  (`emote_plinths`), des parchemins « Vent de panique » et « Pointer du doigt », de PNJ (`dialog_question_emotes` :
  Grizmine et l'écureuil clairvoyant, Don Rouann entre minuit et une heure, le Capitaine Igloute), du niveau 100 pour
  l'aura de puissance, ou d'objets portés, tant qu'on les porte (`gear_emotes` : flûte, Champion, Vampyre). Des objets
  portés affichent aussi leur titre, devant celui que l'on a choisi (`gear_titles`).
- `/away` : absent, on ne reçoit plus de messages privés et leur auteur l'apprend. `/invisible` : seuls les amis voient
  le joueur connecté et peuvent lui écrire. `/whois Nom` (ou `*Pseudo`) et `/whoami` : compte, personnage et zone, la zone
  pour soi et ses amis réciproques seulement. Ces états durent jusqu'à la déconnexion (`AvailabilityService`).
- Niveaux et progression : 5 points de caractéristiques et 1 point de sort par niveau, investis dans la fiche
  au prix des paliers de chaque classe (la vitalité du Sacrieur rapporte 2). Les sorts de la classe s'apprennent
  à leur niveau et se rangent dans la première case libre de la barre ; monter un sort du niveau n au niveau
  n + 1 coûte n points, le niveau 6 demande 100 niveaux de plus que l'apprentissage. Les sorts se déplacent
  dans la barre.
- Points de vie : la vie actuelle est gardée entre deux connexions et suit la vie maximale (niveau, vitalité,
  équipement). Hors combat, elle remonte d'un point toutes les deux secondes, toutes les secondes assis (attitude
  « s'asseoir »). Elle remonte aussi hors du jeu, au rythme debout, depuis la déconnexion (ou depuis la fin du
  combat pour qui s'est déconnecté en plein combat).
- Énergie et mort : une défaite, défis exclus, coûte 10 points d'énergie par niveau (10 000 au plus). Elle revient hors
  du jeu, d'un point par minute (deux dans une maison ou une taverne), ou avec des potions. À zéro, le personnage meurt :
  sa tombe reste sur place (au point de sauvegarde s'il est mort dans un donjon) jusqu'à ce qu'il libère son âme (fenêtre
  du client ou `/release`). Il arrive alors en fantôme près de la statue de phénix la plus proche ; il ne peut que marcher,
  et revient à la vie avec 1 000 points d'énergie en touchant la statue. `ENERGY <points>` fixe l'énergie pour essayer.
- Consommables : pains, bières, potions de soin, poissons et viandes rendent de la vie (on mange le pain et on
  boit la bière, attitudes 17 et 18 vues par toute la carte) ; parchemins de caractéristique (points de base
  définitifs, comptés à part dans la fiche : « Additionnel »), d'expérience, de points de sorts et de sorts ;
  bourses de kamas ; cadeaux ; potion de rappel (point de sauvegarde), potions de cité et Potion de Foyer (sa maison) ; fées d'artifice lancées sur la cellule visée ;
  parchemins de métier ; cadeaux surprises au contenu tiré au sort ; déguisements ; œufs de Bwak ; objets de dons (Sang de
  Phénix, soin et résurrection des alliés de la carte). Ceux qui ne font rien ont leur raison dans
  `usable-items-without-effect.csv`, vérifié par un test. Un objet qui ne
  servirait à rien reste dans le sac : pain à vie pleine, sort déjà connu, potion de rappel sur la carte de
  sauvegarde, potion d'énergie quand elle est pleine. Là où le client interdit la téléportation
  (capacités de la carte, donjons…), rappel et potions de cité sont refusés (« Cette action n'est pas autorisée
  sur cette carte »). Rien ne s'utilise en combat. Les friandises à bonus (Shigekax, Bonbon du Sage…) comptent
  pendant 5, 20 ou 30 combats, défis exclus, gagnés ou perdus ; une seule à la fois, la nouvelle remplace l'autre.
  Les potions d'oubli de sort enlèvent un niveau au sort et rendent ses points, celles de métier font oublier le
  métier. Pains, bières, potions de soin, poissons et viandes s'utilisent aussi sur un autre joueur de la carte
  (« Cibler »). Les potions de village mènent à un village de conquête que tient son camp. Pas encore : objets d'élevage.
- Données de combat : tous les sorts du client niveau par niveau (PA, portée, taux de
  coups critiques et d'échecs, limites de lancer, effets normaux et critiques avec leur zone, états requis ou
  interdits) et chaque grade de monstre (vie, PA, PM, initiative, expérience, caractéristiques, résistances,
  esquives, sorts). On les consulte avec `SPELL` et `MOBINFO`.
- Combats contre les monstres : marcher sur un groupe ou juste à côté lance le combat. Placement sur les
  cellules de son équipe (celles de la carte, ou choisies autour du joueur et du groupe si la carte n'en a pas),
  45 secondes ou jusqu'à ce que le joueur soit prêt. Les tours suivent l'initiative en alternant les équipes,
  30 secondes chacun. À son tour, on se déplace avec ses PM (un déplacement s'arrête au contact d'un ennemi, et
  le quitter demande d'échapper au tacle selon l'agilité) et on lance ses sorts avec ses PA : portée (et bonus de
  portée), lancer en ligne, ligne de vue (murs et combattants la coupent), case libre, limites par tour, par
  cible et délai de relance, zones (point, cercle, croix, ligne, ligne perpendiculaire, anneau). Effets
  appliqués : dégâts et vols de vie des cinq éléments (caractéristique de l'élément, dommages et % de dommages,
  puis résistances en % et fixes de la cible), soins (intelligence et bonus de soins), coups critiques (taux du
  sort, bonus et agilité) et échecs critiques. Les monstres jouent seuls (`fr.emu129.domain.ai`) : chacun a un
  groupe de comportements (mêlée, distance, soutien, invocateur, fuyard, passeur) et choisit à chaque tour celui qui
  convient (soutien quand un allié passe sous la moitié de sa vie, fuite pour les Tofus et les Pissenlits blessés…).
  Un comportement enchaîne des actions : frapper là où les dommages attendus rapportent le plus (ennemi affaibli ou
  à achever, sans blesser ses alliés), soigner, renforcer, affaiblir (poison, malus, PA et PM), invoquer, bondir,
  garder ses distances, s'approcher par le vrai chemin de la carte (en contournant un allié qui bloque) ou fuir (en
  échappant d'abord au tacle). Le combat se termine quand une
  équipe est hors de combat, par la fuite (le groupe revient sur la carte) ou avec la commande `WIN`. Une
  victoire rapporte de l'expérience (celle des monstres, bonus de groupe, sagesse, partage selon le niveau, arrondie à l'entier supérieur ;
  les niveaux passés sont montés), des kamas (selon la prospection) et des objets (table `monster_drops`, 2 970 objets possibles sur 788 monstres :
  chance selon la prospection de l'équipe, seuil de prospection, maximum par combat). `emu.fights.experience-rate`,
  `emu.fights.kamas-rate` et `emu.fights.drop-rate` multiplient chacun leur part de ce gain (1 par défaut). La colonne `availability` dit
  si un butin est permanent (`PERMANENT`) ou réservé au mode Temporis (`ALL_ITEMS`) : avec
  `emu.drops.all-items: true` (variable `EMU_DROPS_ALLITEMS`, faux par défaut), les équipements tombent aussi sur
  les monstres de leur niveau (plus ou moins 5) et ceux d'une panoplie de monstre sur sa famille, de 0,2 à 2 %, sans
  seuil ; les familiers tombent partout et les Dofus sur les monstres de niveau 150 et plus, à 0,02 %. L'encyclopédie du site suit ce réglage. Celle du client aussi : son fichier lang, commun à tous les serveurs
  de jeu, garde ces butins à part, et chaque serveur de jeu dit à l'entrée en jeu s'il faut les montrer (message `Ai`). Trente secondes après
  une défaite, un nouveau groupe apparaît sur la carte (le même pour un groupe fixe ; jamais pour un groupe
  posé par un maître du jeu). Étoiles : un groupe gagne une étoile (+20 %) par heure passée sur la carte sans être
  vaincu, jusqu'à dix (200 %) ; il les garde en se promenant ou après une fuite, et repart de zéro quand il
  réapparaît. Challenges : chaque combat contre des monstres en tire un (lang `fightChallenge`), ou deux compatibles
  entre eux dans un donjon (table `dungeon_maps`), choisis parmi ceux qui ont un sens pour les équipes (plusieurs monstres,
  plusieurs joueurs, les deux sexes…), avec sa cible marquée quand il en désigne une ; chacun est réussi à la victoire
  s'il n'a pas échoué entre-temps, et les bonus s'additionnent. Les 46 challenges du client sont suivis
  (Zombie, Statue, Désigné volontaire, Cruel, Intouchable, Économe, Élémentaire, Hardi, Duel, Partage…) ; Jardinier,
  Fossoyeur, Casino Royal et Araknophile ne sont tirés que si un joueur connaît le sort demandé, Contamination qu'à
  plusieurs, Les mules d'abord que si un joueur a plus de dix niveaux de moins que les autres. Un challenge
  impossible pour l'équipe ou gagné d'avance n'est pas tiré non plus (`TeamAbilities`, d'après les sorts que les joueurs
  ont les PA de lancer, leur arme et leurs invocations) : Mains propres demande des dégâts indirects, Le temps qui court
  un retrait de PA, Incurable un soin… Les bots, et leurs invocations, jouent sans faire échouer ceux qui disent où finir
  son tour, qui attaquer ou achever, et quels sorts lancer (`ChallengeDiscipline`) ; les monstres n'en tiennent aucun
  compte, et les bots ignorent ceux qui demandent une stratégie d'équipe (Duel, Partage, Mains propres…). Le bonus des
  étoiles et des challenges réussis s'ajoute à l'expérience et à la prospection de l'équipe pour le butin.
  Le Coffre animé de l'Enutrof, s'il est encore debout à la victoire, a sa ligne parmi les gagnants et prend sa part des
  kamas et des objets pour son maître (`LivingChest`) : 100 de prospection, plus le niveau du maître, plus le sort
  Prospection qu'il se lance. Il ne change rien à l'expérience.
- Archimonstres : les 286 archimonstres ne sortent plus comme des monstres ordinaires. Un groupe qui apparaît hors
  donjon a 2 % de chances d'en compter un, à la place d'un de ses congénères et au même niveau (tables
  `archmonster_bases` et `archmonster_barred_maps`, `Archmonsters`). Chacun n'a qu'un exemplaire par sous-zone, et n'y
  revient que deux heures après sa défaite ou sa capture. Les vraies valeurs n'ayant jamais été publiées, elles se
  règlent : `emu.archmonsters.chance` et `emu.archmonsters.respawn-delay`.
- Documents : les livres du sac s'ouvrent sans être consommés (table `item_documents`), les avis de recherche de la
  prison d'Astrub et les panneaux de route se lisent en cliquant dessus (table `map_documents`, `ReadDocumentService`).
  Le contenu est dans les fichiers `data/docs` du client, ouverts par `dCK`. Le lien au bas d'un avis commence sa quête
  (`GA034`), seulement si le personnage est près de l'avis.
- Mode spectateur : un combat commencé de sa carte se regarde depuis le bouton des combats (liste `fL`, combattants
  `fD`, puis « rejoindre ») ou l'icône de combat d'un ami. Le spectateur quitte la carte, voit tout ce que voient les
  combattants sauf les pièges, parle aux autres spectateurs et repart quand il veut (`GQ`), sans rien gagner ni perdre.
  Un combattant ferme le combat aux spectateurs (`fS`), ce qui renvoie ceux qui regardent. Suivi par `FightSpectators`.
- Boutons du combat : pendant le placement, le meneur d'une équipe la ferme (`fN`), la réserve à son groupe (`fP`) ou
  appelle à l'aide (`fH`) ; les épées le montrent sur la carte, et l'équipe le lit dans la discussion. À tout moment, un
  combattant montre une case à ses alliés (`Gf`) ou revoit la cible d'un challenge (`Gdi`). Suivi par `TeamOptions`.
  Pendant le placement aussi, le meneur exclut un joueur de son équipe (`GQ<id>`) : il revient sur la carte sans rien
  perdre et peut se représenter, sauf un bot, qui ne revient pas dans ce combat. Suivi par `Departures`.
- Attaques à l'arme : la case de l'arme dans la barre de sorts frappe avec l'arme portée (ou à mains nues, sort 0
  « Coup de poing »), avec son coût en PA, sa portée, ses taux et son bonus de coup critique (table `weapon_templates`,
  recopiée du client) et les effets de l'exemplaire porté, forgemagie comprise. Dégâts selon l'habileté de la classe
  (90 %, 95 ou 100 % pour ses armes de prédilection) plus les maîtrises d'arme (effet 165). Le bâton touche aussi les
  deux cases de part et d'autre de la cible, le marteau la croix autour d'elle. Un échec critique termine le tour.
- Effets de sort en combat : chaque sort joue son animation du client (sauf en échec critique). Effets qui durent,
  comptés en tours du porteur : bonus et malus (PA, PM, vitalité, portée, dommages, soins, coups critiques,
  caractéristiques, réductions de dommages), vols de caractéristiques, poisons (dont le poison de PA), armures,
  renvois de dommages et de sorts, états requis ou interdits, invisibilité et révélation, changement d'apparence,
  Chance d'Ecaflip, Brokle et Poisse, Châtiment, désenvoûtement. Déplacements : poussée (avec dégâts contre un
  obstacle), attirance, téléportation, échange de places, porter et jeter. Invocations (une à la fois plus les bonus
  d'invocations, statiques en plus, jouées par l'IA juste après leur lanceur et qui tombent avec lui), doubles,
  pièges et glyphes. Un piège ne se voit que du camp de son poseur ; Repérage et Perception montrent au camp du
  lanceur les pièges adverses de leur zone. Aussi : dommages selon la vie qui manque au lanceur ou selon sa vie
  (Combustion spontanée, Punition ; quand l'effet dure, comme Peste Noire ou le contrecoup de Contrecoup et de
  Furie, il frappe au début de chaque tour du porteur), Laisse spirituelle (relève le dernier allié tombé), Peur, Raulebaque, Soin sylvestre, Mot Lotof et vol
  de kamas (Arnaque). Aucun effet de sort du client n'est ignoré en silence : ceux qui n'ont pas de sens en combat
  (couleur, « pas d'effet », sorts inachevés du client) sont listés comme tels.
- Équipement en combat : en plus des caractéristiques, les réductions de dommages physiques et magiques (184,
  183), le renvoi de dommages, les dommages de pièges, les invocations et échecs critiques en plus, les
  résistances aux coups des joueurs (seulement entre joueurs) et le vol de kamas des armes. Les objets de classe
  modifient leur sort : portée (et portée modifiable), dommages, soins, coût en PA, délai de relance, coups
  critiques, lancer en ligne, ligne de vue et nombre de lancers.
- Fin de combat : après une défaite ou une fuite contre des monstres, le joueur revient à son point de sauvegarde
  (zaap sauvegardé, « Sauvegarder » sur un zaap) avec la vie qui lui reste. Une déconnexion en plein combat le
  laisse dans le combat, ses tours passent ; il le retrouve en se reconnectant, et tombe au-delà de 20 tours manqués.
- Guildes : au temple des guildes (carte 2196), cliquer l'objet de la seconde salle avec une guildalogemme ouvre la
  création (nom et blason uniques). Invitation, départ, exclusion, rangs (renommables par le meneur) et droits, canal
  de guilde (`%`), message du jour, page d'informations, nom et blason visibles sur la carte et sur les étals. Chaque
  membre donne une part de son expérience de combat (0 à 90 %) ; la guilde en reçoit le dixième, moins si son niveau
  est loin de celui du membre. Chaque niveau rapporte 5 points pour les percepteurs et une place de plus (40 membres
  plus le niveau). Comme en 1.29, il faut 10 membres pour que le client
  affiche toute la guilde, dépenser ses points et poser des percepteurs : `emu.guilds.min-members` (variable
  `EMU_GUILDS_MINMEMBERS`) change ce nombre, et 1 supprime ce minimum.
  Les onglets « Enclos » et « Maisons » de la fenêtre de guilde montrent ce qu'elle possède. On s'y téléporte en buvant
  une Potion d'enclos de Guilde (9035) ou une Potion de Foyer de Guilde (8883), qui ouvrent aussi ces onglets.
- **Percepteurs** : un membre qui en a le droit en pose un depuis la fenêtre de guilde (1000 kamas, et 10 de plus par
  niveau), si la guilde a assez de membres et l'a gagné avec ses points. Il faut une carte où l'on peut se battre : un seul
  percepteur par carte, un seul par zone et par guilde, et un temps de repos (10 minutes par niveau) après un départ.
  À chaque combat gagné contre des monstres sur sa carte, il reçoit sa part en plus de celle des joueurs : le dixième
  de l'expérience, des kamas, et des objets dans la limite de ses pods. Relever sa collecte le fait partir : son
  expérience va à la guilde, et ce qui est laissé dans la fenêtre est perdu. Les joueurs des autres guildes peuvent
  l'attaquer : les membres ont 45 secondes pour s'inscrire à sa défense depuis la fenêtre de guilde, puis ils sont
  amenés au combat, et ramenés chez eux s'ils gagnent. S'il meurt, ses attaquants se partagent sa récolte.
- Groupes de joueurs (jusqu'à 8) : invitation, chef, exclusion, canal de groupe (`$`). En combat contre des
  monstres, les épées du combat restent sur la carte pendant le placement et les autres joueurs peuvent rejoindre
  l'équipe ; expérience, kamas et butin sont partagés.
- Monstres agressifs (149 espèces, distances de la base publique StarLoco) : chafers, bworks, DragOeufs, rats, wabbits,
  koalaks… attaquent le joueur qui passe à 1, 2 ou 3 cases d'eux (10 pour les miliciens de Bonta, qui ne visent que
  leurs ennemis). Son trajet s'arrête à la première case de leur zone. Les Mineurs Sombres ne le font que dans les
  souterrains, le marécage et la mine d'Astrub. Un fantôme passe sans être vu. Suivi par `MonsterAggressions`.
- Combats entre joueurs : défi (accepté ou refusé, chacun garde sa vie et sa place) et agression (le perdant
  retourne à son point de sauvegarde). Fuir donne la victoire à l'autre équipe ; ni expérience ni butin.
- Alignements : Amayiro (milice de Bonta) et Oto Mustam (milice de Brâkmar) recrutent un neutre contre dix armes de
  boisaille. Un citoyen repart au niveau d'alignement 1, sans honneur, ailes déployées. Il agresse les ennemis et les
  neutres sur les cartes qui le permettent ; pendant le placement, d'autres joueurs peuvent aider l'un ou l'autre camp.
  Hors des terres de Bonta et de Brâkmar, un Chevalier de la force de l'agresseur (niveaux 50 à 200) défend le neutre.
  Battre un ennemi aux ailes déployées rapporte de l'honneur (plus il est fort, plus il rapporte ; rien au-delà de
  vingt niveaux d'écart) et rachète un point de déshonneur ; le vaincu perd 5 % du sien, 50 points au moins. L'honneur
  fait le grade, de 1 à 10. Agresser un neutre ou un ennemi aux ailes rangées coûte un point de déshonneur, qui ferme peu
  à peu la banque et le canal d'alignement (1), les zaapis (2), les zaaps (3), le mode marchand (4), l'hôtel de vente et
  les enclos (5). Ranger ses ailes coûte 5 % de l'honneur. Le canal d'alignement s'ouvre au grade 3, ailes déployées, ou
  dans un ordre. Morrie Gane rend sa neutralité à un citoyen contre des kamas selon son grade, et fait passer
  gratuitement à la cité qui compte le moins de citoyens, quatorze jours au moins après le dernier changement.
  Les quêtes d'Amayiro (57 à 94) et d'Oto Mustam (375 à 414) rapportent chacune un niveau d'alignement, jusqu'au 41 ;
  qui change de cité puis revient y retrouve le niveau de ses quêtes. Dans la cuisine de chaque milice, un tas de patates
  et un épluche-patates servent à tous, sans métier.
  Au niveau d'alignement 20, un citoyen peut entrer dans l'un des trois ordres de sa cité, puis y monter en rang aux
  niveaux 40 et 60 par les épreuves de son maître (quêtes 109 à 125 et 433 à 438, V85). Une guildalogemme suffit pour
  en sortir ; les épreuves se refont alors depuis la première. Faute de donnée connue, des marchands de fruits vendent
  les aubergines.
  La suite d'Amayiro (30 quêtes, de 257 à 333, V88) mène de l'enquête sur les bandits à la Corne Edfrit, jusqu'au niveau
  d'alignement 71. Un objet à dérober se trouve en arrivant sur sa carte, et s'y retrouve tant que l'étape dure. Ce que
  le client ne disait pas a été choisi : l'allure de quatorze PNJ et leur place, et la force des monstres que la base
  laissait à dix points de vie. Un joueur seul suffit là où l'histoire demande des complices.
  La suite d'Oto Mustam (36 quêtes, de 246 à 446, V90) mène de même jusqu'au niveau 71, dont on ne joue que 33 : perdre
  contre les voleurs de Milone (253) ou les vaincre, et payer, jouer ou vaincre le tacticien de Bonta (271), ouvre à
  chaque fois une quête différente. Les mêmes choix s'y ajoutent, et rien n'attend la nuit. La quête 312, que rien n'ouvre dans les textes du client, n'est pas donnée.
- **Prismes et conquête de territoire** : à partir du niveau 10 et du grade 3, ailes déployées depuis cinq minutes, un
  Prisme de conquête posé sur une zone neutre voisine d'une zone de son camp la lui donne. Il y a 109 zones, neutres
  tant que personne ne les prend ; Astrub et Incarnam n'en sont pas. Les sept villages (Amakna, Brigandins, les quatre
  de Pandala, Zoths) sont toujours à une cité (`conquest_villages.founder` au départ) : un camp ne tient que dix-sept
  zones par village qu'il possède. Un prisme est protégé une heure, puis l'autre camp peut l'attaquer depuis une zone
  voisine ; son camp a 45 secondes pour venir le défendre par la fenêtre Conquête, sept combattants et des réservistes
  qui prennent la place des absents. Vaincu, il disparaît et la zone redevient neutre. Un village n'a pas de
  prisme : vaincre un groupe de gardiens ouvre sa porte dix minutes, puis la salle de son cœur cinq minutes. Ce cœur est
  un monstre immobile, celui que le client a pour chaque village et chaque cité ; seule l'autre cité peut l'attaquer, et
  le battre lui donne le village, dont les gardiens et le cœur changent alors de camp (`village_owners`) ; les deux camps en sont prévenus, et ceux de la cité vaincue qui sont encore au village finissent
  devant sa porte (`VillageAlarms`). Ailes déployées, les zones de son camp donnent un bonus d'expérience, de butin et
  de récolte selon le grade, celles de l'ennemi un malus. Les prismes de son camp mènent les uns aux autres contre des
  kamas. - **Potions des ordres** (V128) : camouflage total (jusqu'au premier combat) ou immobile (jusqu'au premier
  pas), allure de poubelle, tonneau, tombe, rocher, tabouret, souche ou plante, remouflage qui révèle toute la carte.
  Les potions d'agression font attaquer d'office l'ennemi qui passe à 2 à 6 cases selon leur rang (portée déduite, dans
  `item_use_actions`). Toutes les transformations, sauf `MORPH`, cessent au premier combat. Les dessins 9900 à 9907 sont
  dans notre client. - **Prisons** (V131, sauvegarde V53) : qui perd une agression dans la cité ennemie ou dans un
  village qu'elle tient, ou échoue contre un prisme ennemi, est enfermé dans la prison de cette cité avec son papier de
  détention. Le gardien (Essacarf à Bonta, Pritt Ganslante à Brâkmar) le laisse sortir après une peine de 2 minutes à 1
  h 20 selon son grade, ou contre 1 000 à 128 000 kamas (`prison_sentences`). Aux grades 9 et 10, seul un compatriote le
  délivre, en entrant dans la prison (geste déduit) ; il y délivre alors tous les siens. La peine court aussi hors
  ligne.
- **Traques** : la fenêtre d'alignement (« Lancer une traque ») ou un membre de la famille Sacre (Thomas à Bonta, Emma à
  Brâkmar) donne à un citoyen de niveau 50, ailes déployées, une cible de l'autre cité en jeu, ailes déployées, à vingt
  niveaux au plus. La cible trouvée est réservée une minute (« accepter » dans le tchat) ; sans cible, la recherche continue. Dix
  minutes au moins séparent deux contrats, et une cible ne revient au même chasseur qu'après un jour. Le contrat donne 25
  ordres d'exécution, qui indiquent où est la cible (boussole et tchat). Il se règle dans une agression entre les deux,
  quel que soit l'agresseur : le chasseur vainqueur gagne 2 pévétons, 2 000 kamas et de l'expérience selon son niveau
  (`HuntRules`) ; la cible qui le bat, 1 pévéton et la moitié de l'expérience. Les parchemins de recherche vierges (Ebru
  Of El, à Bonta) s'utilisent sur un joueur du camp ennemi et donnent 1, 10 ou 100 parchemins à son nom ; ceux de
  mercenariat, vendus au même endroit, servent aux mercenaires sur tout joueur aligné. Les Sacre échangent les pévétons
  contre des parchemins de caractéristique (2, 3, 5 ou 16 selon leur puissance), de sort (100) et contre les gemmes
  spirituelles des gardiens de donjon, au prix et au niveau écrits dans leurs réponses. Les contrats sont dans la
  sauvegarde (`hunts`).
- Trocs : 51 PNJ échangent des objets contre d'autres (« Échanger » dans leur menu). Le PNJ montre ce qu'il donne dès que le
  compte exact, ou un multiple, est posé. Garde Montay prend un certificat de dragodinde contre un parchemin, et Oshimo
  rend la vie à un fantôme de familier contre une poudre d'Eniripsa. Trocs en base par
  `tools/generate_npc_barters_migration.py` (V84). Sans donnée connue : Charlotte, Mori Arty, Gobiere Trokeur, Trok et
  Zezette Nowel.
- Une session par compte : se connecter avec un compte déjà en ligne déconnecte l'autre connexion (« Tu viens de
  déconnecter un personnage utilisant déjà ce compte »).
- Quêtes : journal du client (liste des quêtes, puis étape en cours avec ses objectifs remplis ou non, étapes
  faites et à venir), « Nouvelle quête », « Quête mise à jour » et « Quête terminée » dans le tchat. Un PNJ
  accueille le joueur selon où il en est d'une quête (jamais commencée, en cours, visite attendue, objets remis,
  terminée), et si besoin selon son étape, sa classe, son niveau, un objet porté, la carte ou son camp ; une réponse peut
  commencer une quête (ou la suivante d'une série), remplir un objectif, donner de l'expérience ou lancer un monstre
  contre le joueur. Certains objectifs sont réservés à une classe. Les objectifs se remplissent
  aussi en remettant au PNJ tous les objets demandés (rien n'est pris s'il en manque un), en découvrant une carte ou une zone
  (parfois en y laissant un objet), en gagnant un combat contre assez de monstres d'une espèce, ou en le perdant quand
  c'est ce qu'on demande ; « Retourner voir » attend les autres objectifs
  de l'étape. Une étape remplie donne sa récompense (expérience, kamas, objets, sorts) et mène à la suivante. La
  progression est sauvegardée par personnage. Aborder un PNJ remplit d'office les objectifs « aller voir » et
  « retourner voir » qui le désignent (sauf ceux qu'une réponse de dialogue remplit) et lui remet les objets
  demandés. Quêtes en base : 183 « Bienvenue ! » et 184 « Piou » (Incarnam), plus 302 quêtes de la 1.29
  importées par `tools/generate_quest_migrations.py` (V47). Toutes celles d'Incarnam (172 à 200) se jouent de bout
  en bout, sauf 177 (son PNJ n'est pas posé) et 187 (absente du client) : leurs dialogues viennent de
  `tools/generate_incarnam_quest_migration.py` (V57). Celles du monde et des deux cités ont leurs dialogues écrits dans
  `tools/quest_dialogs/`, dont `tools/generate_quest_dialogs_migration.py <groupe>` tire les migrations
  V75, V83, V85, V88, V90, V91, V92, V93 et V94.
  Une quête peut se refaire après un délai (`quest_repeats`) : les Dopeuls des douze temples se combattent une fois par
  jour (23 h après la victoire), au grade qui convient au niveau du joueur. Ils rapportent expérience et kamas selon ce
  niveau (`quest_step_level_rewards`) et un doplon, monnaie propre à chaque maître (`npc_currencies`) contre laquelle il
  vend des parchemins de caractéristiques.
  Capture d'âmes (V92) : qui gagne un combat sous l'effet du sort Capture d'âmes, une pierre vide en main, peut y enfermer
  tout le groupe vaincu. Il faut que la puissance de la pierre atteigne le niveau du plus fort, et ses chances s'ajoutent
  à celles du sort ; une seule pierre se remplit par combat, et un échec la laisse vide. Les Dopeuls et quelques monstres
  à part (`monsters.capturable`) ne se capturent pas. Une pierre pleine relâche son groupe dans l'une des huit arènes
  (cartes 10131 à 10138), ou se donne à qui demande ces âmes : Otomaï apprend où trouver le sort (440) puis réclame les
  trente-quatre récoltes et le Kralamoure de « L'éternelle moisson » (439), qui rapporte le Dofus Ocre. Le mentor de
  chaque classe envoie aussi visiter son temple (471).
  Repartir de zéro (V93) : contre des doplons, les maîtres des temples font oublier un sort choisi par le joueur ou toutes
  ses caractéristiques, parchemins compris, et apprennent le sort de dopeul de sa classe. Otomaï vend les mêmes oublis, et
  un troisième qui garde 101 points partout, contre des reliques de plus en plus nombreuses selon le niveau et l'aide
  apportée à ses confrères. En Incarnam, Risette le fait gratuitement jusqu'au niveau 30.
  Mariage (V94) : Azra Lazarus vend l'alliance (25 or et 1 000 kamas). Les fiancés, alliance au doigt, se placent sur les
  deux cases devant l'autel de l'église (6,3), et le prêtre demande leur accord à l'un puis à l'autre. Mariés
  (`marriages`), ils se voient dans la fenêtre des amis, se suivent à la boussole et se rejoignent à dix cartes de distance
  au plus. Le divorce coûte 50 000 kamas.
  Mariage royal (V95) : au château d'Amakna, le conseiller Yse Vewybad envoie chercher le repaire des Roublards (208, 209),
  puis il faut choisir (211) entre l'intendant San Lavalss, qui marie la princesse au Pwince d'Wa (215, 221, 222, 224, 225),
  et Vil Smisse, qui veut l'en empêcher (216 à 220). La recommandation d'Yse, donnée à qui le suit, ferme l'autre voie.
  Petits travaux d'Incarnam (V96) : Potan et Poss'Ybel Nhin donnent à récolter puis à fabriquer selon les métiers appris du
  contremaître Ikul (`quest_jobs`), et redonnent du travail une heure après (`quest_repeats`).
  Un défi gagné contre un joueur remplit les objectifs « Vaincre un joueur en défi » du Pandawushu (V97), tout comme la
  victoire sur l'élève du Dojo que le maître propose.
  Les autres attendent leurs dialogues (objectifs
  « texte libre ») ou se donnent à la console (`QUEST`). Pas encore : émotes et titres en
  récompense, quêtes de compte, conditions pour prendre une quête.
- Labyrinthes (V115) : au Dragon Cochon, passer une porte la referme, celle d'en face aussi, et ouvre les deux autres ; une
  seule des quatre portes du centre est ouverte à la fois (table `maze_doors`, `tools/generate_maze_doors_migration.py`). Au
  Minotoror, dont les portes s'ouvrent par des leviers (V109), Mominotor et Déminoboule portent les reliques : ils se
  tiennent chacun dans une salle autour du centre, au hasard, et reviennent ailleurs dix minutes après leur défaite. Lorkos
  mène au cimetière contre un Poil de Gamino.
- Petits services des PNJ (V98) : Lorkos et Fwoued font entrer dans leur labyrinthe qui montre sa clef, ramènent à la salle des
  dalles et ouvrent la porte du centre contre clefs et reliques (`dialog_passages`). La
  malédiction des Abraknydes, l'enveloppe de fantôme de Walak et les potions de Wa Wabbit transforment le joueur jusqu'à sa
  déconnexion ou sa guérison (`dialog_answer_looks`). Grizmine joue aux chopines, à la tombola et à pierre-feuille-ciseaux
  (`dialog_answer_gambles`), Wob enseigne Cawotte contre 100 cawottes. Dernières quêtes (V99) : la faux maudite de Farle (245)
  et les recrues de Snori Nairb (441, 442, 447, 448).
- Astuces : le client montre seul la plupart de ses bulles d'aide ; le serveur déclenche les autres (`TT`, `Tip`) après une
  défaite, une mort, un sort ou un métier appris, une position sauvegardée, un percepteur posé.
- Retour des groupes fixes (V126) : `fixed_monster_groups.return_seconds` donne le délai propre au Dark Vlad, au Meulou, au
  Chouque… ; vide, 30 secondes. Yova Etna le prédit, avec l'état des villages de conquête (`dialog_answer_visions`).
- Foire du Trool (V124) : Tofu Smash, Tir au ballon, Mémoire de Blop et course de larves se jouent dans le client (`TC` lance le
  scénario, `TV` en rend le résultat) et rapportent des jetons, à échanger chez Hinss Hairt. La Roulette du Bouftou gagne une
  fois sur 200 ; sa cagnotte, sauvegardée, prend 50 kamas à chaque partie perdue (`jackpots`).
- Donjons (40) : le gardien à l'entrée ne propose d'entrer qu'à qui porte la clef du donjon, qu'il prend, ou un
  trousseau de clefs où elle reste. Une clef du trousseau sert une fois par jour ; le « Maître des clés » de Duty Free
  vend le trousseau, faute de l'épreuve du temple. Un gardien muet ailleurs parle sur les cartes où il garde une porte
  (`npc_map_greetings`). Chaque victoire dans une salle envoie les vainqueurs, ensemble, dans la salle suivante (au
  hasard parmi plusieurs dans un labyrinthe), et le groupe de la salle revient pour les suivants. Une salle gardée par
  un groupe fixe n'a plus de groupes au hasard. En sortant, le PNJ de la dernière salle remet la récompense (objets,
  sorts). Pas encore : l'émote d'Igloute.
- Contenus du Dofus Retro (V140 et suivantes) : `tools/generate_retro_content_migration.py` lit un plan de
  `tools/retro_content/` et importe monstres, sorts, butins, objets, panoplies, recettes et dialogues des textes du Retro ;
  relancé, il n'ajoute que ce qui manque. Le Belvédère d'Ilyzaelle et le Sanctuaire de Qu'Tan (V141) ont quatre combats, une
  salle de passage et un boss : entrer chez lui sans la potion de protection donne la « Fatigue » (−200 dans chaque
  caractéristique). Une malédiction comme elle pèse depuis le sac, ne se jette ni ne s'échange, et part au premier combat
  fini hors défi. Expérience et kamas de ces monstres sont estimés, faute de source.
- Sanctuaire de Pandala (V143) : la capitaine Morgane, au pied du pont de Grobe, fait traverser pour 500 kamas ; Vasco de
  Kama échange un Grobouclier contre l'entrée. Quatre branches (Eau, Air, Terre, Feu) ont deux combats et une bougie
  spectrale ; l'éteindre donne la relique de la branche. Chez le Fantôme de Péki Garou, chaque maître dont on n'a pas donné
  la relique se bat à ses côtés : quinze salles, une par choix de reliques. Composition des groupes et caractéristiques des
  monstres sont estimées.
- Réunification des six Dofus (V144 et V145) : Jack Kitshan, en [26,-47], confie un fragment à qui possède le Dofus
  correspondant. Porté avec lui, le fragment absorbe l'âme des monstres vaincus de ses espèces, chacun pour son niveau
  (tables `soul_vessels*`) ; plein, il se remet à Jack. Les six fragments et le Bouclier des âmes donnent la recette de la
  Dofusteuse Éclatante. Estimé : l'apparence de Jack, sa cellule et la liste exacte des espèces.
- La Source (V148 et V149) : le Père Stocar, en [6,4], raconte l'histoire de Dardondakal ; son rêve prête l'Épée d'Hyrkul,
  dont le porteur a la vie et les forces du monstre (`incarnation_bodies`). Kebenil, au port de Sufokia, emmène ensuite sur
  l'île. S'arrêter devant la statue (`shrines`, `shrine_gifts`) accorde un don tiré au hasard : deux heures, un seul à la
  fois, sans effet entre joueurs. Le zaap de Sufokia est ouvert. Estimés : le niveau demandé (50), la place et l'allure des
  PNJ, les monstres qui attaquent Kebenil, la force de Dardondakal et d'Hyrkul, et la corde à sauter vendue à la foire.
- Petits ajouts du Retro (V150 et V151) : l'avis de recherche de Ganos, sur la milice d'Astrub redessinée, se joue comme les
  autres. Huit archimonstres évadés errent sur Otomaï et y reviennent six heures après leur défaite ; chacun suit son
  vainqueur jusqu'à Otomaï, qui le reprend contre des kamas et de l'expérience. Au donjon des Forgerons, le Coffre au trésor
  ne donne plus rien : sa défaite mène à une salle où l'on ouvre un coffre parmi quatre. Estimés : cartes, récompenses et
  contenu des coffres. Pas repris : les groupes d'archimonstres de l'assistant d'Otomaï, que rien ne décrit.
- Halouine (V152 et V153) : du 20 octobre au 3 novembre, sept monstres maudits remplacent ceux de leurs sous-zones
  (`event_monsters`). Qui en vainc un sans porter la Tête de Citwouille prend son allure pendant trois combats, ou jusqu'à ce
  qu'il batte un autre joueur (`monster_curses`). Le Jack'O Lent et Terne, seul de son espèce, n'affronte que les maudits et
  reparaît dix minutes après sa défaite (`event_wanderers`). Un masque posé sur une coiffe attire parfois un cadeau et s'use en
  trente combats (`event_masks`). Les dates se règlent (`emu.events.halloween`). Estimés : les dates, le contenu des
  cadeaux, la chance d'en trouver, la force des monstres et celle du Jack'O Lent et Terne.
- Sain Ballotin (V165) : du 14 au 21 février, Ballotin le Bouftou remplace les Bouftous de leur coin, de Tainéla et des
  alentours d'Astrub. Qui le vainc attrape la rosissure : quinze combats en rose, avec 40 en prospection, que ni un duel ni la
  Tête de Citwouille ne lèvent. Ses dates se règlent (`emu.events.valentine`). Estimés : les quinze combats et les teintes de rose.
- Nowel (V154 et V155) : du 1er décembre au 6 janvier, Hector emmène du port de Madrestam à l'île de Nowel (il en ramène toute
  l'année), et Félix et Zezette s'installent au village d'Amakna (`event_npcs`). Félix désigne au hasard un gardien de donjon qui
  a volé une caisse (`gift_missions`, dès le niveau 20) ; la caisse est plus grosse si l'on porte le chapeau ou la cape du Papa
  Nowel, et vaut un cadeau à sa taille. On change d'ordre de mission après deux heures, on en redemande un vingt-quatre heures
  après une réussite. Zezette échange trois cadeaux contre un plus gros. Le Minotoboule se promène au village. Les dates se règlent
  (`emu.events.christmas`). Estimés : les dates, le niveau de chaque mission, le contenu des cadeaux, la force et l'expérience
  du Minotoboule. Pas repris : les boucliers trophées des gardiens de l'île, liés aux succès.
- Grozilla et Grasmera (V156 et V157) : du 1er au 31 août, neuf Krokilles mènent chacune un groupe sur la presqu'île, dans les
  souterrains et dans le sanctuaire des Dragoeufs (`event_clutches`). Elles gagnent un PA par tour et explosent à huit. La
  dernière détruite, les deux dragons s'éveillent ensemble sur la presqu'île (`event_sleepers`) et le serveur annonce où ; dix
  minutes après leur défaite, de nouvelles Krokilles apparaissent. `EVENT LIST` dit où en est la chasse. Syn Jorge, en [-4,24],
  échange l'éclat de coquille contre la Grozillamu et la canine contre le Bouclier Draconique. Les dates se règlent
  (`emu.events.grozilla`). Estimés : la date de fin, le nombre de Krokilles, le délai, les caractéristiques et l'expérience des
  dragons, la case de Syn Jorge. Pas repris : la Coquille de Krokille et ses dons par 1, 10, 100 ou 1000, que rien ne décrit.
- Commandes du tchat, préfixées par `!` (le client garde pour lui celles en `/` et n'envoie pas celles qu'il ne
  connaît pas). Une commande inconnue, ou réservée aux maîtres du jeu, reste un message ordinaire pour les autres.
  Pour en ajouter une dans le code : `ChatCommandService.register`, en disant qui peut l'utiliser.
- Commandes du tchat réglées en base, comme sur iCore : table `chat_commands` de la sauvegarde, une ligne par commande,
  relue à chaque usage (pas de redémarrage). `actions` enchaîne, séparées par `;`, `TELEPORT <carte> <cellule>` (une au
  plus) et `MESSAGE <texte>` ; `conditions` s'écrit comme celles des objets (`PL>19` : niveau 20 et plus, `PX=1` :
  maîtres du jeu), vide pour tous ; `price` est en kamas. Une ligne mal écrite est ignorée, avec un avertissement dans le
  journal. Une commande qui téléporte est refusée en combat, mort, pendant un échange et sur les cartes qui interdisent
  la téléportation (prisons…), sauf celles d'Incarnam, où elle marche. Exemple :
  `INSERT INTO chat_commands (name, description, actions, price) VALUES ('astrub', 'aller à Astrub', 'TELEPORT 7411 311', 100);`

| Commande | Pour | Effet |
| --- | --- | --- |
| `!help` (`!commandes`, `!aide`) | tous | liste des commandes du tchat permises au joueur |
| `!admin` (`!console`) | maîtres du jeu | ouvrir la console, en secours quand la touche ² ne marche pas (Linux, Mac) |
| `/wa <personnage> <message>` (envoyé par le client sous la forme `!mp`) | maîtres du jeu | écrire en rouge à un joueur en jeu, même absent ou invisible ; il voit « [Modération] Nom : message », et l'expéditeur « [Modération] à Nom : message » |
| `!shop` | tous | aller au Duty Free (table `chat_commands`), sauf si le serveur l'a fermé |

- Canal privé des admins : `/q <message>`, en rose, lu par les seuls maîtres du jeu connectés. La case rose du tchat l'affiche ou le masque.
- Console des maîtres du jeu (touche ², ou `!admin` dans le tchat) :

| Commande | Effet |
| --- | --- |
| `HELP` | liste des commandes |
| `FOR <personnage> <commande>` | n'importe quelle commande qui finit par `[personnage]`, le personnage d'abord : `FOR Bob KAMAS 500` fait `KAMAS 500 Bob`. Le panel s'en sert quand il te laisse finir de taper une commande |
| `WHERE` | carte, coordonnées, zone et cellule où tu te trouves |
| `TP <carte> [cellule]` | aller sur une carte par son numéro |
| `TPPOS <x> <y> [zone]` | aller à des coordonnées ; la zone départage, ex. `TPPOS 0 0 incarnam` |
| `ITEM <numéro> [quantité] [MAX] [personnage]` | donner un objet par son numéro (à toi par défaut) ; `MAX` pour un jet parfait, ex. `ITEM 2411 MAX` (Coiffe du Bouftou) |
| `ITEMSET <numéro> [MAX] [personnage]` | donner un exemplaire de chaque objet d'une panoplie (140 panoplies du client) ; `ITEMSET <nom>` cherche une panoplie, ex. `ITEMSET bouftou` |
| `ITEMSETOF <objet> [exemplaires] [MAX] [personnage]` | donner la panoplie dont fait partie un objet ; dans le panel, l'objet se choisit dans la liste du client |
| `FM <emplacement> <caractéristique> <points> [personnage]` | forgemagie réussie à coup sûr sur un objet porté : ajouter des points à une caractéristique, même au-delà du maximum de l'objet, ex. `FM COIFFE VITA 50`, `FM ANNEAU1 PA 1`. Emplacements : ARME, COIFFE, CAPE, AMULETTE, CEINTURE, BOTTES, ANNEAU1, ANNEAU2, BOUCLIER, FAMILIER, DOFUS1 à DOFUS6 ; caractéristiques : VITA, SAGESSE, FORCE, INTEL, CHANCE, AGI, PA, PM, PO, INVO, DO, %DO, SOINS, CC, INI, PP, PODS, RETERRE, %RETERRE… ou le numéro d'un effet |
| `FM ARME <TERRE\|FEU\|EAU\|AIR> [1\|25\|50] [personnage]` | rendre élémentaire l'arme portée, comme une potion de forgemagie de ce niveau (50 par défaut : 85 % des dégâts gardés) |
| `GUILD LIST` / `GUILD INFO [personnage]` | toutes les guildes / la fiche d'une guilde : niveau, membres, rangs et droits |
| `GUILD CREATE [personnage]` | ouvrir la création d'une guilde, sans temple ni guildalogemme : le joueur choisit nom et blason |
| `GUILD NEW <nom> [personnage]` | fonder la guilde d'office, avec un blason encore libre ; `_` pour une espace, ex. `GUILD NEW Les_Bouftous Bou-Tal` |
| `GUILD ADD <personnage>` / `GUILD JOIN <guilde> [personnage]` | le faire entrer sans invitation dans ta guilde / dans une autre, en jeu ou non |
| `GUILD KICK [personnage]` | le faire sortir de sa guilde ; un meneur est remplacé, et la guilde disparaît avec son dernier membre |
| `GUILD RANK <0 à 35> [personnage]` | changer son rang (0 à l'essai, 1 meneur, 2 bras droit, 3 trésorier…) ; au rang 1, l'ancien meneur devient bras droit |
| `GUILD RIGHTS <ALL\|NONE> [personnage]` | lui donner tous les droits de la guilde, ou les retirer |
| `GUILD LEVEL <niveau> [personnage]` | porter la guilde du personnage à un niveau, de 1 à 200 |
| `GUILD FREE [personnage]`, `GUILD STRICT [personnage]` | dispenser la guilde du minimum de membres, ou plus |
| `GUILD RENAME <nom> [personnage]` / `GUILD DISBAND [personnage]` | renommer sa guilde / la dissoudre |
| `KAMAS <montant> [personnage]` | donner des kamas (à toi par défaut) |
| `OGRINES <montant> <personnage> [motif]` | donner des ogrines au compte du personnage, en jeu ou non, ou en retirer avec un montant négatif (jamais sous zéro) ; le motif et ton compte restent dans l'historique, ex. `OGRINES 500 Bou-Tal Gagnant du concours` |
| `OGRINES <personnage>` | voir le solde de son compte |
| `LEVEL <niveau> [personnage]` | passer un personnage (toi par défaut, sinon par son nom, en jeu ou non) à un niveau. En montant, il gagne les points des niveaux passés et apprend ses sorts ; en baissant, tout son équipement retourne dans le sac, ses caractéristiques et ses sorts repartent de zéro avec tous les points de son nouveau niveau |
| `LIFE <points\|MAX> [personnage]` | fixer la vie actuelle d'un personnage (toi par défaut), pour essayer la régénération ou le pain, ex. `LIFE 10` |
| `ENERGY <points\|MAX> [personnage]` | fixer l'énergie d'un personnage (toi par défaut), ex. `ENERGY MAX` |
| `SPELL <sort> [niveau]` | coût, portée, taux et effets d'un niveau de sort (1 par défaut), ex. `SPELL 141 6` (Pression) |
| `MOBINFO <monstre> [grade]` | les grades d'un monstre (vie, PA, PM, XP), ou le détail d'un grade : caractéristiques, résistances, sorts, ex. `MOBINFO 36 2` |
| `MOBSPAWN <monstre>[:niveau] …` | poser sur ta cellule un groupe temporaire (1 à 8 monstres, niveau au hasard parmi ses grades si absent), ex. `MOBSPAWN 31 31:4 34` ; il disparaît au prochain `MOBRELOAD` ou redémarrage et ne réapparaît jamais |
| `SOULSTONE <monstre>[:niveau] …` | recevoir une pierre d'âme pleine, comme après avoir capturé ce groupe (1 à 8 monstres), ex. `SOULSTONE 126 61 52` |
| `MOBRELOAD` | replacer les monstres et PNJ de la carte d'après la base monde (les groupes temporaires disparaissent) |
| `MOBRULES [groupes taille]` | voir, ou changer, le nombre de groupes de la carte et leur taille maximale, ex. `MOBRULES 4 6` |
| `MOBPOOL` | lister les monstres qui peuvent apparaître sur la carte, avec leurs niveaux |
| `MOBPOOL ADD <monstre> [niveau]` / `MOBPOOL DEL <monstre> [niveau]` | ajouter ou retirer un monstre du pool de la carte ; sans niveau, tous ses grades |
| `NPCADD <pnj> [orientation]` | poser un PNJ sur ta cellule, tourné comme toi ou selon l'orientation (0 à 7) |
| `DUNGEON [numéro\|nom]` | lister les donjons, ou entrer dans la première salle de l'un d'eux, ex. `DUNGEON bouftou` |
| `WIN` | gagner tout de suite le combat en cours : tous les monstres tombent |
| `NPCDEL [cellule]` | retirer le PNJ sur ta cellule ou juste à côté, ou celui de la cellule donnée |
| `WHO` | les joueurs en jeu, avec leur niveau et leur carte |
| `GONAME <personnage>` / `NAMEGO <personnage>` | rejoindre un joueur en jeu sur sa carte / le faire venir sur la tienne |
| `ANNOUNCE <message>` | message affiché en rouge à tous les joueurs en jeu |
| `KICK <personnage> [motif]` | déconnecter un joueur en jeu ; son client affiche ton nom et le motif, et il peut revenir aussitôt |
| `BAN <personnage> [motif]` / `UNBAN <personnage>` | bannir le compte d'un personnage, en jeu ou non (il est déconnecté et ne peut plus se connecter, au jeu comme au site), ou lever le bannissement |
| `JAIL <personnage>` / `UNJAIL <personnage>` | l'enfermer, en jeu ou non, dans une cellule de la prison (carte 666), dont il ne sort ni à pied, ni par potion, ni en se reconnectant ; puis le renvoyer à son point de sauvegarde. Refusé en combat et pour un mort |
| `REBOOT <secondes>` / `REBOOT CANCEL` | redémarrer le serveur de jeu après un compte à rebours (0 : tout de suite, 86400 au plus), annoncé à tous : « Pour des raisons de maintenance, le serveur redémarrera dans 5 minutes. », puis à 1 h, 30, 15, 10, 5, 2 et 1 min, 30 et 10 s et les 5 dernières secondes. Un nouveau `REBOOT` remplace le précédent. Le serveur s'arrête proprement, tout est sauvegardé, et le lanceur de l'image Docker le relance ; sans lui (`run/Lancer.bat`), il faut le relancer à la main. Avec plusieurs serveurs de jeu, seul celui où tu es redémarre |
| `NEWSEASON <nom du serveur>` / `NEWSEASON CANCEL` | repartir sans aucun personnage au prochain démarrage du serveur de jeu où tu es (`REBOOT`), ou y renoncer. Comptes et VIP restent ; l'ancienne saison est gardée dans un schéma `<schéma>_archive_<date>`. Seulement avec PostgreSQL et un schéma propre au serveur |
| `MORPH <apparence> [personnage]` / `DEMORPH [personnage]` | prendre le dessin d'un monstre ou d'un PNJ par son numéro de gfx, ex. `MORPH 1563` (Larve Bleue), puis retrouver le sien ; vu par toute la carte, jusqu'à la déconnexion |
| `SIZE <10 à 500> [personnage]` | taille du personnage en pourcentage (100 : normale), jusqu'à la déconnexion |
| `CAPITAL <points> [personnage]` / `SPELLPOINT <points> [personnage]` | donner des points de caractéristiques / de sorts ; un nombre négatif en retire (sans descendre sous zéro) |
| `LEARNSPELL <sort> [niveau] [personnage]` | apprendre un sort, de sa classe ou non, à un niveau (1 par défaut) ; un sort déjà connu change de niveau |
| `RESTAT [personnage]` | remettre à zéro les caractéristiques d'un personnage (toi par défaut, en jeu ou non) : il récupère tous les points de caractéristiques de son niveau. Les points des parchemins sont gardés |
| `SPELLRESTAT [personnage]` | remettre les sorts de sa classe au niveau 1 (ils gardent leur case) et rendre tous les points de sorts de son niveau ; les sorts hors de sa classe ne changent pas |
| `DDLEVEL <niveau> [personnage]` | placer la dragodinde équipée d'un personnage (toi par défaut) à un niveau, de 1 à 100, au début de son expérience ; si elle est chevauchée, ses bonus suivent aussitôt |
| `DDABILITY <1 à 9> [ON\|OFF] [personnage]` | donner une capacité à la dragodinde équipée d'un personnage (toi par défaut), ou la retirer : 1 Infatigable, 2 Porteuse, 3 Reproductrice, 4 Sage, 5 Endurante, 6 Amoureuse, 7 Précoce, 8 Prédisposée génétique, 9 Caméléone |
| `DDBIRTH [personnage]` | mener à terme la gestation de la dragodinde équipée d'un personnage (toi par défaut) ; elle met bas dès qu'elle entre à l'étable |
| `DDGAUGE <ENERGY\|MATURITY\|STAMINA\|LOVE\|SERENITY\|TIREDNESS> <valeur> [personnage]` | régler une jauge de la dragodinde équipée d'un personnage (toi par défaut), ex. `DDGAUGE LOVE 7500` |
| `DDCHAMELEON [ON\|OFF] [personnage]` | rendre caméléone la dragodinde équipée d'un personnage (toi par défaut) : chevauchée, elle prend les couleurs du cavalier, vue par toute la carte et en combat ; `OFF` lui rend ses propres couleurs. Alias `CAMELEONE` |
| `FIGHTPOS [ADD <1\|2> [cellule] \| DEL [cellule] \| CLEAR]` | voir ou changer les cellules de placement des combats de la carte (équipe 1 rouge, 2 bleue ; ta cellule par défaut). Sans cellules, les combats se placent autour des combattants |
| `TRIGGER [ADD <carte> <cellule> \| DEL [cellule]]` | voir les sorties de la carte (cellules qui changent de carte), en poser une sur ta cellule ou retirer celle d'une cellule |
| `TITLE` | les titres du client (fichier lang `titles`), avec leur numéro |
| `TITLE <numéro>[:texte] [personnage]` | donner un titre à un personnage (toi par défaut, en jeu ou non), qui le porte aussitôt : toute la carte le voit au survol, ex. `TITLE 8 Bou-Tal` (Pourfendeur de Bworker). Les titres à « %1 » attendent un texte, ex. `TITLE 1:Bou-Tal` (Goule de Bou-Tal) |
| `TITLE OFF [personnage]` / `TITLE DEL <numéro> [personnage]` | ne plus porter de titre (il le garde) / lui retirer un titre |
| `TITLES [personnage]` | les titres d'un personnage et celui qu'il porte |
| `JOB [métier [niveau\|MAX] [personnage]]` | sans argument, la liste des métiers ; sinon apprendre un métier (par son numéro ou son nom, `_` pour les espaces) à un niveau (1 par défaut, `MAX` : 100), ou changer son niveau, ex. `JOB bucheron 30`, `JOB paysan MAX`, `JOB forgemage_de_dagues`. Sans niveau, un métier déjà exercé garde le sien. Les règles de la 1.29 s'appliquent : monte d'abord ses autres métiers |
| `JOBUP [niveau\|MAX] [personnage]` | passer tous les métiers d'un personnage à un niveau (100 par défaut), ex. `JOBUP`, `JOBUP 65 Bou-Tal` |
| `JOBXP <métier> <expérience> [personnage]` | donner de l'expérience dans un métier exercé, telle quelle (sans le taux du serveur) ; le joueur voit son niveau monter |
| `UNJOB <métier\|TOUS> [personnage]` | oublier un métier, ou tous ses métiers |
| `JOBS [personnage]` | les métiers d'un personnage, avec leur niveau et leur expérience |
| `QUESTS [personnage]` | les quêtes d'un personnage : étape en cours et objectifs remplis, ou terminée |
| `QUEST <quête> [personnage]` | commencer une quête par son numéro |
| `QUESTNEXT <quête> [personnage]` | finir l'étape en cours d'une quête, sans rien demander au joueur, et recevoir sa récompense |
| `UNQUEST <quête> [personnage]` | effacer une quête d'un personnage, qui peut la refaire depuis le début |
| `ALIGN INFO [personnage]` | son camp, son grade, son honneur, son déshonneur, son niveau d'alignement et sa spécialisation |
| `GRADE <1 à 10\|UP\|DOWN> [personnage]` | changer le grade d'un personnage aligné : il reçoit l'honneur auquel ce grade commence |
| `ALIGN <0\|1\|2\|3> [personnage]` | faire rejoindre un camp (0 neutre, 1 Bonta, 2 Brâkmar, 3 mercenaire), en jeu ou non : il y repart de zéro |
| `HONOUR <points> [personnage]` / `DISGRACE <points> [personnage]` | fixer l'honneur (0 à 18000, il fait le grade) ou le déshonneur (0 à 500) d'un personnage qui a un camp |
| `PRISM INFO` / `PRISM GIVE <BONTA\|BRAKMAR\|NEUTRAL>` | à qui est la zone de conquête où l'on se trouve, ou la donner à un camp sans combat (un village n'est jamais neutre) |
| `PRISM UNPROTECT` / `PRISM GATES` | lever l'heure de protection de son prisme, ou ouvrir les portes de son village |
| `EVENT LIST` / `EVENT <événement> <secondes\|ON\|OFF\|AUTO>` | les événements de l'année, leur numéro, le temps qui leur reste et la carte de leur monstre unique ; en lancer un pour un temps (`EVENT 1 3600` : Nowel pendant une heure), en lancer ou en couper un jusqu'au prochain démarrage, ou lui rendre ses dates. 1 : Nowel, 2 : Halouine, 3 : Grozilla et Grasmera, 4 : Sain Ballotin |
| `HUNT INFO` / `HUNT RESET` `[personnage]` | qui un personnage chasse, ou oublier ses contrats : il peut en relancer un tout de suite, sur les mêmes joueurs |
| `ALIGNLEVEL <niveau> [personnage]` / `SPECIALIZATION <numéro> [personnage]` | fixer son niveau d'alignement (0 à 100) ou sa place dans son camp (numéro du client, ex. 2 à 6 : Coeur Vaillant) |
| `ACHIEVEMENTS [personnage]` | ses succès : nombre, points et récompenses à réclamer |
| `ACHIEVEMENT <numéro> [personnage]` / `ACHIEVEMENT <mots du nom>` | lui donner un succès (la récompense reste à réclamer) / chercher un succès, ex. `ACHIEVEMENT niveau 100` |
| `UNACHIEVEMENT <numéro> [personnage]` | lui retirer un succès, qu'il peut refaire |
| `UNMERCHANT <personnage>` | fermer l'étal d'un personnage en mode marchand ; ses objets et ses gains l'attendent |
| `BOTS ON\|OFF\|STATUS` | allumer ou couper tous les bots de ce serveur, ou voir combien ils sont et où ; le reste se règle sur le site |
| `EMOTE <numéro> [personnage]` | apprendre une attitude à un personnage (toi par défaut), de 2 à 23 (fichier lang `emotes`) |
| `RENAME [personnage] <nouveau nom>` | renommer un personnage (toi par défaut), en jeu ou non, pas pendant un combat. Le nom est libre, ex. `RENAME [Admin]Bou-Tal` : 2 à 20 caractères, sans espace ni `; \| , * < > " ' & ~ % # : ^ \` ; un nom qui suit les règles du jeu est mis en forme comme à la création. En jeu, le client du joueur recharge aussitôt son personnage (comme à la sélection) : le nouveau nom s'affiche partout |

- Titres : ceux que le serveur propose sont ceux de `lang/text/titles_fr.txt`, que le client affiche aussi. Pour en
  créer un, ajoute une ligne, ex. `PT[100] = {t: "Maître du jeu", c: 16711680, pt: 0};` (`c` : couleur RGB en
  décimal, `pt` : 1 si « %1 » est un numéro de monstre) : le client le recharge à la connexion suivante, le serveur
  aussitôt. Les titres possédés sont dans la table `character_titles` de la sauvegarde. Le fichier reprend les 184
  titres du client Dofus Retro 1.50.2 (`tf` : texte au féminin, lu par le client Retro). Titres du staff ajoutés :
  900 « Admin » (rouge), 901 « Dev » (vert), 902 « Testeur » (bleu) ; ils étaient en 55 à 57, numéros que le Retro
  utilise (la migration `V14` de la sauvegarde les a déplacés).
- Bots (EMU129-66) : des personnages que le serveur fait vivre lui-même, coupés par défaut, réglés par serveur dans
  Administration > Bots sur le site (table `bot_settings`, relue toutes les 30 secondes). Leur nombre est fixe ou proportionnel aux
  vrais joueurs, avec un plafond (300 au plus) et une part par heure, à l'heure de Paris. Ils arrivent et repartent peu à peu ;
  coupés, ils partent tous d'un coup. Ils se relaient parmi des habitués, deux fois plus nombreux que les places,
  qui gardent leur nom, leur niveau, leur bourse et leurs biens dans des tables à part (`bot_characters`, `bot_spells`, `bot_items`,
  tenues en mémoire par `BotRoster`), avec des identifiants à partir de 1 900 000 000 (`CharacterId.isBot()`) : sans compte et
  loin des personnages des joueurs, ils ne sont dans les classements du site que si le visiteur les demande. Ils arrivent sans un kama et sans équipement : ils ne portent que ce
  qu'ils gagnent, fabriquent ou achètent en jeu. `geared` (non par défaut) leur donne à la place l'équipement de leur niveau, lié,
  repris à leur retour si on décoche le réglage. Les nouveaux débutent au niveau le plus
  bas des réglages (`from_start`, sinon à un niveau au hasard), et chacun a son rythme (`BotPace`) : deux acharnés sur dix, cinq
  réguliers et trois occasionnels, qui reviennent plus ou moins vite et restent plus ou moins longtemps ; leurs niveaux s'écartent peu à
  peu. `experience_percent` règle l'expérience de leurs combats par rapport à celle d'un joueur, sans toucher à leur butin. À chaque
  retour, un bot choisit une zone de son niveau (`BotZone`, bornes tirées des monstres qu'on y croise ; 22 régions au choix, dont celles sans zaap où l'on entre par `gates` ; sans combat à mener, il peut
  aussi flâner là où tout est devenu facile) et, équipé par le serveur, change les pièces qui ont six niveaux de retard sur lui. Ils se promènent sur les
  cartes en plein air autour des zaaps et des entrées de chaque zone, sans passer les portes. Ceux qui se battent
  attaquent les groupes à leur mesure, sauf ceux d'un archimonstre, par les mêmes services que les joueurs (`BotCombats`) : épées
  sur la carte, 20 à 35 secondes de placement pour qu'un joueur les rejoigne, tours joués par l'intelligence des monstres, gains et
  butin gardés. Un bot au repos peut aussi rejoindre un joueur de son niveau contre des monstres (`helpPercent`), deux par combat au
  plus, jamais si le combat est fermé ou réservé au groupe. Si le joueur demande de l'aide, tous ceux de son
  niveau (à vingt près) viennent à coup sûr, jusqu'à quatre, y compris depuis les cartes voisines ; ceux qui sont plus loin font le début
  du chemin d'un coup, là où aucun joueur ne les voit (`BotCompany`). `group_percent` (60 par défaut) donne les chances qu'un bot qui se bat suive un autre
  bot de carte en carte et rejoigne ses combats : à trois au plus, ils s'en prennent à des groupes plus forts. La limite de joueurs par
  combat du serveur vaut pour eux, et un combat de bots garde toujours une place pour un joueur. Un joueur peut aussi
  les appeler (`BotEscorts`) : « venez », « suivez-moi », « qui vient ? » ou « besoin d'aide » dans un canal qui n'est pas privé, avec
  un nombre s'il veut (« venez 2 »), ou « viens » en privé à l'un d'eux. Les plus proches de son niveau arrivent en quelques
  secondes par un bord de sa carte, dans n'importe quelle zone en plein air, le suivent de carte en carte et entrent dans ses combats
  sans attendre qu'il demande de l'aide. Ils s'en vont s'il écrit « partez », s'il se déconnecte ou au bout de trente minutes sans
  nouvel appel. `followers` (3 par défaut, 0 pour aucun) borne leur nombre par joueur. Chacun
  tient le rôle de sa classe (`BotRole`) : l'Eniripsa soigne dès qu'un allié passe sous 80 % de sa vie et reste à l'abri, le Féca, le
  Sacrieur et le Pandawa protègent puis vont au contact, les autres frappent ; « cherche un tank et un soin » fait venir ces
  rôles-là. Invité dans un groupe, un bot accepte s'il suit déjà le joueur ou si leurs niveaux sont à vingt près au plus, dans la limite de
  `followers`. Il suit alors partout, donjons compris, sans clef à lui, et enchaîne les salles ; il quitte le groupe si on l'en sort, si
  le joueur se déconnecte, ou cinq minutes après la sortie du donjon. Il garde sa part d'expérience et de butin, comme un joueur.
  Sans monstres à sa mesure sur sa
  carte, un bot marche droit vers l'un des six coins les plus proches qui en ont. Vaincu, il se réveille à un zaap de sa zone sans perdre d'énergie ; il
  dépense ses points tout seul et cesse d'apprendre au niveau le plus haut des réglages. Toutes les 4 à 12 minutes, un bot fait ses affaires (`BotTrader`) : il
  porte ce qu'il a trouvé de mieux (il y regarde aussi après chaque combat, comme aux sorts de la saison), met jusqu'à trois lots en vente dans son hôtel de vente habituel, puis achète de quoi s'habiller
  et manger, avec les seuls kamas qu'il a gagnés. Il se fie au prix moyen des trente derniers jours, borné selon le niveau de
  l'objet, et ne paie jamais plus de 120 % de ce prix. Ventes (`selling`), achats (`buying`) et nombre d'achats par jour pour tous les
  bots (`dailyPurchases`, compté en mémoire) se règlent. Sur un serveur de saison, il en joue les objets (`BotStudies`) : il
  identifie presque toutes ses pages, apprend et monte les sorts des parchemins de son niveau, et s'en sert en combat ; barre
  pleine, un nouveau sort prend la place d'un autre, jamais d'un sort de sa classe. Il ne vend que le surplus, au prix que le module
  donne (`PluginWorld.addWorth`) : à la pièce, trois exemplaires au plus par objet et par hôtel, trente ventes par jour pour tous
  les bots, et rien sur un étal. Un objet de saison sans prix ne se vend jamais. Il achète aussi les parchemins qu'il peut
  apprendre. Un bot n'a pas de banque : ses ventes et ses invendus lui reviennent en
  main propre. Ceux dont l'activité est « Métier » (`BotArtisan`) apprennent un métier de récolte praticable dans leur zone, puis un
  métier de fabrication au niveau 30, et progressent en pratiquant comme un joueur (table `bot_jobs`) : ils coupent, fauchent ou
  minent les ressources de leur niveau avec le geste visible, sans toucher à celles près desquelles se tient un joueur, qui
  s'épuisent et repoussent normalement. Leurs recettes suivent les chances de réussite de leur niveau ; comme ils n'entrent dans
  aucun bâtiment, on ne les voit pas à l'atelier. Ils gardent et achètent ce qu'il faut à leur ouvrage, le reste part à l'hôtel de
  vente. Leur outil leur est donné, lié, donc invendable. Ils parlent un peu (`BotChatter`) sur la carte, au commerce et au
  recrutement, seulement si un vrai joueur peut les lire, et jamais au-delà de `messages_per_hour` pour tout le serveur. Leurs phrases,
  une par ligne et sans lien, se changent sur le site ou dans `bot_settings` (`phrases_map`, `phrases_trade`, `phrases_recruitment`,
  `phrases_reply`) ; `{item}`, `{price}`, `{level}` et `{zone}` y sont remplacés par la vérité : ils n'annoncent que des lots qu'ils ont en
  vente. Ils n'écrivent jamais les premiers en privé, et ne répondent qu'une fois à chaque joueur. Un « Marchand » d'Astrub, de Bonta ou de
  Brâkmar garde son butin puis tient un étal près d'un zaap jusqu'à son départ (`StandingBots`) : deux bots au plus par carte, qui
  s'en vont dès qu'un vrai marchand veut leur cellule ou la dernière place. Leur magasin est leur sac (`BotAwareMerchantRepository`), au
  prix de l'hôtel de vente. Le réglage `stalls` décide : `SHOWCASE` (par défaut, rien ne s'achète), `SELLING` (vraie vente) ou `OFF`. Ils
  déclinent échanges, guildes et défis,
  ne peuvent pas être agressés, et `KICK`, `BAN` et `JAIL` marchent sur eux. Un seul fil les anime tous (`BotEngine`, `BotSchedule`),
  deux fois par seconde.
- Bots à la Tour des défis (EMU129-455), sur un serveur dont la saison a une tour (`BotTower`, `ClimbingBots`) : `tower_percent` (25 par
  défaut) donne la part des bots qui y passent un moment, 45 minutes au plus (`BotClimbs`). Ils n'y livrent que les combats des étages
  déjà ouverts, chacun au premier qu'il n'a pas vaincu, et ne cherchent ni ne remettent jamais de clé ; énigmes, collectes et
  Symmetron restent aux joueurs. Ils s'attendent pour attaquer à trois, tentent leur chance si leurs niveaux font la moitié de
  ceux des champions, et rentrent chez eux après trois défaites. Un joueur dans la salle passe d'abord : ils lui laissent deux minutes
  pour lancer le combat et y entrent avec lui. Un souvenir de héros se joue seul, à tout niveau. Leurs étages gagnés sont dans
  `bot_quests`, avec la récompense de chacun.
- Bots qui cherchent les bugs (EMU129-159), éteint par défaut : « Surveiller » (`watch`) tient en mémoire le journal de chaque bot
  en jeu (`BotWatchman` : ses `journal_size` dernières actions, avec l'heure, la carte et la cellule) et relève sept sortes
  d'anomalies : bot bloqué (8 départs ratés d'affilée ; au dixième il rentre au zaap), combat figé (3 minutes sans rien), combat sans fin (100 tours), sort qui n'a
  jamais d'effet, gains incohérents, erreur du serveur, et PNJ, zaap ou passage qui ne répond pas (un bot les essaie toutes les
  6 heures sur chaque carte). La même anomalie n'est notée qu'une fois, avec son nombre de fois et l'extrait du journal
  (table `bot_anomalies`). « Signaler » (`reporting`) ouvre en plus un Bug dans Jira (`JiraBugTracker`), `daily_reports` par jour au
  plus ; l'étiquette `bot-…` du ticket évite les doublons, même entre serveurs, et une anomalie qui revient n'ajoute qu'un
  commentaire par jour. Il lui faut sur chaque serveur de jeu `EMU_BOTS_JIRA_URL`, `EMU_BOTS_JIRA_EMAIL` et `EMU_BOTS_JIRA_TOKEN`
  (`emu.bots.jira`) ; sans jeton, rien ne part. Les bots ne voient pas ce que dessine le client : un défaut d'affichage leur échappe.
- Abonnement VIP (EMU129-345) : un maître du jeu est VIP sans limite de temps, un autre compte jusqu'à la date de la table
  `account_vip` (`expires_at`, en millisecondes) de la base des comptes, que la boutique du site prolonge contre des ogrines.
  Le serveur annonce le temps restant par `Av<millisecondes>` (`-1` sans limite, `0` sans
  abonnement) juste avant `AxK` et `ALK`. La durée de ces deux messages (`emu.login.subscription-millis`) reste la même pour
  tous : à 0, le client fermerait des classes et des serveurs aux joueurs. Un VIP a le titre 903
  « VIP » (bleu clair), qu'il choisit dans la fenêtre Titres et perd avec son abonnement. Tout le monde lit le canal VIP
  (`&`), seuls les VIP y écrivent (`/v`).
- Ogrines (EMU129-349) : la monnaie du compte, la même sur tous les serveurs de jeu, qui ne s'achète pas, ne s'échange pas et ne
  se change pas en kamas. Le solde (`ogrine_balances`, jamais sous zéro) et chaque mouvement (`ogrine_movements`) sont dans la
  base des comptes ; `OgrineLedger` est le seul à y écrire, dans la même transaction que ce qui est acheté. `GET /api/shop`
  donne les offres et leurs prix à tout le monde, `GET /api/account/ogrines` le solde, l'abonnement et les cent derniers
  mouvements du compte connecté, `POST /api/shop/vip/{week|month|quarter|half-year|year}` achète un abonnement, ou prolonge celui en cours.
  Prix : `emu.ogrines.vip.week`, `month`, `quarter`, `half-year` et `year` (`EMU_OGRINES_VIP_HALFYEAR`…) ; 0 retire la durée de la
  boutique.
- Emplacements de personnage (EMU129-426) : `GET` et `POST /api/account/characters/slots` disent combien le compte en a sur ce
  serveur et en vendent un de plus. Prix et limite : `emu.ogrines.services.slot` et `most-slots`. Une remise à zéro de saison les
  efface avec les personnages.
- Restauration (EMU129-429) : un personnage supprimé reste 30 jours dans la sauvegarde (`characters.deleted_at`,
  `emu.ogrines.services.restorable-days`), invisible pour tout le reste ; son nom est libre aussitôt. Il quitte sa guilde, son
  mariage, ses traques, sa prison et son étal, et garde objets, montures, métiers et quêtes. `GET` et
  `POST /api/account/characters/deleted` le rendent contre `emu.ogrines.services.restore`, s'il reste un emplacement.
- Transfert de compte (EMU129-430), `/api/account/characters/transfers` : `POST` propose un personnage au compte d'un pseudo,
  `POST …/{id}/accept` et `POST …/{id}/give-up` y répondent, `GET` montre les propositions. Celui qui donne paie à l'accord
  (`emu.ogrines.services.transfer`). Refusé tant que le personnage est en jeu ou porte un objet lié au compte, ou si l'autre
  compte n'a plus d'emplacement.
- Nom de guilde (EMU129-427) : `GET` et `POST /api/account/characters/guilds`, pour les guildes que mène un personnage du
  compte. Les membres en jeu voient le nouveau nom aussitôt. Prix : `emu.ogrines.services.guild-name`.
- Services sur un personnage (EMU129-350) : `GET /api/account/characters/services` donne les prix et les personnages du compte sur
  ce serveur, `POST /api/account/characters/{nom}/services/{name|gender|colors|new-life|breed}` (`newName`, `colors`, `breed`) en achète
  un. Le personnage doit être hors du jeu, et son nom suit les règles de la création. Un changement de classe (EMU129-428) rend tous
  ses points, range son équipement dans son sac, donne les sorts de la nouvelle classe et garde parchemins, sorts communs et quêtes. Prix : `emu.ogrines.services.*`, 0 retire le service.
  `OgrineTill` débite la base des comptes avant de livrer sur le serveur de jeu, et rembourse si la livraison échoue.
- Objets d'apparat en ogrines (EMU129-364) : les vendeurs de `emu.ogrines.cosmetics.sellers` (les six du Duty Free) vendent contre
  les ogrines du compte. Prix : `simple`, `sought` (ancien prix d'au moins 10 kamas), `rarest` (au moins 1 000), ou `per-item`.
  L'objet acheté porte l'effet 3043 « Lié au compte » (`ItemEffect.ACCOUNT_BOUND`) : ni échange, ni vente, ni sol, mais la banque
  du compte le garde pour ses autres personnages. L'objet associé (apparat ou Obvijevan) est lié le temps de l'association (`AccountBond`). Pour le client, le
  jeton 0 d'un étal veut dire « ogrines », et `EO<solde>` donne celles du compte.
- Roue des ogrines (EMU129-361) : un tour par compte et par jour, qui revient à minuit, heure de Paris. `GET /api/wheel` donne les
  lots et leurs chances, `GET /api/account/wheel` le temps avant le prochain tour, `POST /api/account/wheel` joue : le serveur tire
  le lot et le crédite dans la même transaction que le tour (`ogrine_wheel_spins`, dont la clé refuse un second tour). Lots :
  `emu.ogrines.wheel.prizes`, dont les chances font 100, sinon le serveur ne démarre pas.
- Banque et zaaps depuis n'importe où, pour les VIP (EMU129-375) : `VB` ouvre sa banque (`/banque`), `VZ` la liste des
  zaaps (`/zaap`), aux mêmes prix que devant le banquier ou le zaap, et seulement vers les zaaps connus. Refusés en combat,
  mort, en donjon, en prison et pendant un échange (`VipPerks`) ; les zaaps le sont aussi sur une carte qui interdit la
  téléportation, sauf à Incarnam. Chaque serveur peut les couper : `emu.vip.bank-anywhere` et `emu.vip.zaap-anywhere`
  (`true` par défaut).
- Fenêtre Titres du client Retro : `nT` demande ses titres, le serveur répond
  `nT<porté>|<titre>:<titre>*<paramètre>,…` (0 : aucun porté) ; `nt<titre>` en porte un (`nt0` : aucun), puis le
  serveur renvoie la liste. La fenêtre elle-même est côté client (EMU129-43).
- Écran de connexion : les news (à droite) et les encarts du bas viennent de la base de sauvegarde, tables
  `login_news` (titre, lien, image, date) et `login_banners` (image de `clips/gifts` du client ou adresse http, texte
  au survol, lien, position). Le serveur les sert sur `/dofus/news.xml` et `/dofus/banners.txt`, que le client
  Emu129 demande à son serveur de données. Sans encart, le client garde ses œufs de Dofus. Exemple :
  `INSERT INTO login_news (title, link) VALUES ('Serveur ouvert !', 'https://…');`
  Avec `emu.server.news-feed` (variable `EMU_SERVER_NEWSFEED`), les news viennent plutôt d'un flux RSS : celui du
  [site](https://github.com/Emu129/Emu129-site), `https://dofus.rawz06.fr/news.xml`, pour que les news écrites sur le
  site s'affichent aussi en jeu. Le flux est relu toutes les cinq minutes ; s'il ne répond pas, les dernières news lues
  restent, et à défaut celles de `login_news`. Les encarts du bas viennent toujours de la base.
- Nom et site du serveur : Emu129 est l'émulateur, le serveur de jeu a son propre nom (`emu.server.name`, variable
  `EMU_SERVER_NAME`, par exemple « Alaxar ») et son site (`emu.server.website`, variable `EMU_SERVER_WEBSITE`,
  `https://dofus.rawz06.fr` par défaut). Le client les affiche (« Compte Alaxar ») et ses liens (S'inscrire, Mot de passe
  oublié, aide, téléchargement, changelog…) mènent aux pages de ce site.
- Comptes sur le site : le serveur sert sur son port HTTP (8080) l'API des pages **Mon compte** et **Administration**
  du [site](https://github.com/Emu129/Emu129-site), qui la relaie sur `/api/`. Un joueur s'y connecte avec ses
  identifiants du jeu, voit ses personnages, change son mot de passe et sa question secrète. Un maître du jeu y crée
  des comptes, les bannit (le compte est aussitôt déconnecté du jeu) ou les débannit, change leur niveau de maître du
  jeu et réinitialise leur mot de passe ; il ne peut ni se bannir ni se retirer ses droits. Il y gère aussi les
  guildes (fonder, membres, rangs, droits, niveau, nom, dissolution) et les personnages (niveau, camp, grade). Une session du site dure
  trente jours après la dernière visite et survit au redémarrage du serveur : la base garde l'empreinte de son jeton dans
  `web_sessions`. Elle s'arrête avec la déconnexion, un changement de mot de passe (sauf celle qui le fait) ou un
  bannissement. Cookie `HttpOnly` et `SameSite=Strict`, cinq essais de mot de passe
  par quart d'heure et par compte. Routes : `POST/GET/DELETE /api/session`, `GET /api/session/game-master` (204 pour un maître du jeu, sert au site à protéger le wiki des maîtres du jeu), `GET /api/account`,
  `POST /api/account/password`, `POST /api/account/secret`, `GET/POST /api/admin/accounts`,
  `POST /api/admin/accounts/{id}/password`, `…/banned`, `…/game-master-level`,
  `GET/POST /api/admin/guilds`, `DELETE /api/admin/guilds/{id}`, `POST …/{id}/name`, `…/level`, `…/size-waiver`,
  `…/members`, `DELETE /api/admin/guilds/members/{personnage}`, `POST …/rank`, `…/rights`,
  `GET/POST /api/admin/bots`, `POST /api/admin/bots/switch`, `POST /api/admin/bots/renew`,
  `GET /api/admin/bots/anomalies`, `POST /api/admin/bots/anomalies/forget`, `GET /api/admin/bots/journal?name=`,
  `GET /api/admin/characters`, `POST /api/admin/characters/{id}/level`, `…/alignment`, `…/grade`,
  `POST /api/session/play-token`.
- Classements sur le site : `GET /api/ladder/characters?breed=&page=`, `…/guilds`, `…/jobs`, `…/jobs/{id}` et
  `…/achievements`, sans connexion. Ils sont relus dans la sauvegarde toutes les cinq minutes, sans les personnages
  des comptes bannis, et ne disent jamais à quel compte est un personnage. Un serveur de jeu en
  particulier : `/api/servers/{id}/ladder/…`. `emu.community.show-game-masters: false` (variable
  `EMU_COMMUNITY_SHOWGAMEMASTERS`, vrai par défaut) retire les maîtres du jeu des classements, des pages de personnage
  et des pages de guilde. Avec `bots=true`, les personnages et les métiers classent aussi les bots, sans page de personnage ;
  `hasBots` dit s'il y en a (aucun quand ils sont coupés).
- État d'un serveur : `GET /api/servers/{id}/status` donne le nombre de joueurs en jeu, sans les maîtres du jeu ; un
  serveur de jeu arrêté répond 503.
- Page d'un personnage : `GET /api/characters/{nom}` (classe, guilde, équipement porté, métiers, succès). Son joueur la
  masque depuis « Mon compte » (`GET /api/account/characters`, `PUT /api/account/characters/{nom}` avec
  `{"hidden":true}`) : elle répond alors 404.
- Page d'une guilde : `GET /api/guilds/{id}` (blason, niveau, expérience, membres et leur rang).
  Ses textes, ses droits et ses percepteurs restent internes.
- Jeu navigateur connecté avec la session du site : `POST /api/session/play-token` donne au joueur connecté sur le site
  son nom de compte et un jeton (`~` suivi de 24 caractères). La page `/play` le passe au client, qui
  l'envoie au serveur de connexion à la place du mot de passe : le joueur arrive directement à ses personnages. Le jeton
  ne vaut que pour ce compte, expire au bout de `emu.network.login-token-time-to-live` (5 minutes) s'il
  n'a pas servi. Une fois en jeu, il ne sert plus qu'à s'y reconnecter (changement de personnage ou de serveur, coupure),
  pendant 24 heures après sa dernière utilisation et même si le serveur redémarre : son empreinte est gardée dans
  `remembered_logins`. Un changement de mot de passe ou un bannissement l'annule.
- « Rester connecté » dans l'[Uplauncher](https://github.com/Emu129/Emu129-Uplauncher) : `POST /api/launcher/login`
  échange un jeton de jeu contre une clé, que l'Uplauncher envoie ensuite dans `Authorization: Bearer` pour obtenir un
  jeton à chaque partie (`POST /api/launcher/play-token`). La base ne garde que son empreinte, dans `remembered_logins` :
  la connexion survit au redémarrage du serveur. Elle s'arrête après 90 jours sans jouer, avec
  `DELETE /api/launcher/login`, un changement de mot de passe ou un bannissement.
- Connexion au site par Authelia (OpenID Connect), désactivée par défaut : la page **Mon compte** propose alors un
  bouton « Se connecter avec Authelia ». Le joueur s'identifie chez Authelia et revient connecté au site, sur le compte
  du jeu qui porte son nom d'utilisateur (`preferred_username`, sans tenir compte des majuscules) ; la page `/play` le
  fait ensuite entrer en jeu sans mot de passe, avec le jeton ci-dessus. Flux « code d'autorisation » avec PKCE, `state`
  lié au navigateur (cookie `emu129_oidc`, dix minutes, usage unique) et `nonce`. Routes : `GET /api/oidc` (le bouton
  est-il proposé, et son texte), `GET /api/oidc/login?next=/page/`, `GET /api/oidc/callback`. En cas d'échec, retour sur
  `/account/?oidc_error=<code>` (`no_game_account`, `not_in_group`, `banned`, `invalid_username`, `invalid_state`,
  `access_denied`, `provider_unavailable`, `provider_error`, `account_creation_failed`). Avec `GET /api/oidc/login?silent=true`, le
  site fait ce trajet dans un cadre caché (`prompt=none`) : un joueur déjà connecté à Authelia l'est aussitôt sur le site,
  sinon rien ne se passe et aucun compte n'est créé. Authelia l'accepte si elle est sur le même domaine que le site
  (`auth.exemple.fr` et `dofus.exemple.fr`) et si le client n'exige pas un accord à chaque connexion : `consent_mode`
  vaut `implicit`, ou `pre-configured` une fois l'accord mémorisé. Réglages `emu.web.oidc.*` :
  `enabled`, `issuer` (ex. `https://auth.exemple.fr`), `client-id`, `client-secret` (variable
  `EMU_WEB_OIDC_CLIENTSECRET`), `redirect-uri` (`https://<site>/api/oidc/callback`), `scopes`, `username-claim`,
  `allowed-group` (réservé aux membres de ce groupe Authelia), `create-accounts` (crée le compte du jeu absent, pseudo =
  nom du compte, mot de passe aléatoire : un maître du jeu peut lui en donner un), `button-label`. Client à déclarer
  dans la configuration d'Authelia :

  ```yaml
  identity_providers:
    oidc:
      clients:
        - client_id: emu129
          client_name: Emu129
          client_secret: '$pbkdf2-sha512$…'   # authelia crypto hash generate pbkdf2 --variant sha512
          authorization_policy: one_factor
          consent_mode: implicit              # sans page d'accord : nécessaire à la connexion silencieuse
          require_pkce: true
          pkce_challenge_method: S256
          redirect_uris:
            - https://dofus.exemple.fr/api/oidc/callback
          scopes: [openid, profile, email, groups]
          grant_types: [authorization_code]
          response_types: [code]
          token_endpoint_auth_method: client_secret_basic
  ```

  Le client de bureau garde le login classique : le mot de passe du jeu reste valable pour lui.
- Encyclopédie du site : sur le même port, en lecture seule et sans connexion, les monstres (grades, butin, zones),
  les objets (effets, conditions, panoplie, recette, monstres qui les laissent) et les panoplies (objets, bonus) de la
  base monde, pour la page **Encyclopédie** du site. Les textes des effets, les descriptions et les familles de
  monstres viennent de `lang/text`. Lue une fois au premier appel, puis gardée en mémoire. Routes :
  `GET /api/encyclopedia/filters`, `GET /api/encyclopedia/monsters?q=&family=&page=`, `…/monsters/{id}`,
  `GET /api/encyclopedia/items?q=&type=&minLevel=&maxLevel=&page=`, `…/items/{id}`,
  `GET /api/encyclopedia/sets?q=&page=`, `…/sets/{id}`,
  `GET /api/encyclopedia/dungeons?q=&page=`, `…/dungeons/{id}` (50 résultats par page).
- Événements : `GET /api/events` donne ceux en cours puis les prochains, avec leurs dates et ce qu'on y trouve. Un
  événement coupé (`mode: off` ou commande en jeu) n'y est plus, un événement forcé n'a pas de dates.
- Panel admin : avec un compte maître du jeu, **Ctrl + clic** sur un personnage (ou son nom dans le
  tchat), ou **Maj + clic** sur le tien, ouvre un menu qui donne accès à toutes les commandes de la console sans les taper :
  téléportations rapides (Incarnam, Astrub, Bonta, Brâkmar, village d'Amakna, tous les zaaps), donjons, choix
  d'un objet dans la liste du client (normal ou jet parfait), kamas, niveau et vie du personnage cliqué,
  monstres (choix dans la liste du client pour en poser, voir leur fiche ou les ajouter au pool de la carte),
  PNJ, victoire du combat. Il propose aussi les temples et statues de classe, les boss et groupes célèbres à poser
  en un clic, toutes les panoplies, et pour le personnage cliqué : points, sorts, objets, kamas, apparence et taille,
  le rejoindre ou le faire venir ; les cellules de combat et les sorties de la carte. Les commandes qui attendent un
  nombre ouvrent la console avec la commande déjà écrite.
  Le client lit ce menu dans `menuadmin.xml`, à côté de `Dofus.exe` : il est livré avec le client (dépôt
  Emu129-client, `client/menuadmin.xml`), y compris la version Ruffle. Le serveur n'y touche pas.
  « Recharger ce menu » (dans Console) relit le fichier sans relancer le client.
  À l'entrée en jeu, le menu active le mode debug du client : les objets affichent leur numéro et le nom de la carte
  le sien. Si les numéros disparaissent après un changement de personnage, Console, « Afficher ou masquer les
  numéros » les remet. Avec le client Emu129 (classes recompilées d'Emu129-client, `patches/sources`), les
  sélecteurs d'objets et de monstres restent ouverts après « Sélectionner » : chaque choix relance la commande de
  l'entrée qui a ouvert la fenêtre (objet, jet parfait, panoplie, objet pour le joueur cliqué, monstre à poser...),
  et « Annuler » la ferme sans rien envoyer. « Choisir une panoplie… » ouvre un sélecteur de panoplies, avec
  recherche par nom (`#itemset` dans le menu). Un client sans ces modifications ferme la fenêtre après chaque choix
  et ne connaît pas `#itemset` : utilise alors les sous-menus « Panoplies » ou « Panoplie d'un objet choisi… ».

`MOBRULES`, `MOBPOOL ADD/DEL`, `NPCADD`, `NPCDEL`, `FIGHTPOS` et `TRIGGER` écrivent dans `data\world.db` et s'appliquent tout de
suite à la carte. Ces changements sont perdus si tu supprimes `world.db` : pour les garder, recopie-les dans
une migration.

Pas encore (le détail et les priorités sont sur le [tableau Jira EMU129](https://rawz06.atlassian.net/jira/software/projects/EMU129/boards/1)) :

- bots qui simulent l'activité d'autres joueurs ;
- saisons Temporis.

## Lancer

1. Construis le serveur (voir plus bas), ou récupère `emu129.jar`, et place-le dans `run`.
2. Mets un Java 25 portable dans `run\runtime` (le script l'attend là), puis double-clique sur
   `run\Lancer.bat`.
3. Règle `run\application.yml` : dossier `data\maps` de ton client
   (`emu.world.client-maps`), nom du serveur…
4. Lance le client et choisis la configuration **Local**. Connecte-toi avec `admin` / `admin`.

| Port | Rôle |
| --- | --- |
| 450 | Serveur de connexion (doit correspondre au `<connserver>` du `config.xml` du client) |
| 5555 | Serveur de jeu |
| 8080 | Fichiers lang servis au client (`http://127.0.0.1:8080/dofus/`), compilés depuis `lang/text`, et API des comptes du site (`/api/`) |

Le serveur n'écoute que sur `127.0.0.1`. À côté de `Lancer.bat` :

- `data\save.db` : comptes et personnages (SQLite). Supprime-le pour repartir de zéro.
- `data\world.db` : le monde (zones, cartes, sorties de carte, zaaps, PNJ et dialogues, monstres, objets,
  dragodindes et enclos publics, étals des marchands, conditions des objets, panoplies et leurs bonus, table d'expérience, sorts des classes et prix des caractéristiques, sorts niveau par niveau
  et grades des monstres pour le combat). Créé et rempli au premier lancement par les migrations du code :
  supprime-le pour le recréer, tes personnages ne sont pas touchés.
  À chaque lancement, il est aligné sur les cartes de ton client (`emu.world.client-maps`, son dossier
  `data\maps`) : le client reste bloqué sur une carte dont il n'a pas la version exacte. Une carte dont
  le client a une autre version prend sa version, avec la clé retrouvée à partir de son fichier. Les
  cartes que ton client ne peut pas afficher sont listées dans `logs\cartes-manquantes.txt`.
- `logs\packets.log` : chaque paquet échangé avec le client, horodaté.

## Textes du jeu (lang)

Les fichiers lang du client (noms des objets, sorts, cartes, dialogues…) sont des SWF qui ne contiennent que
des affectations ActionScript. Dans le dépôt, chacun est gardé en texte, une entrée par ligne, dans
`lang/text/<nom>_fr.txt` :

```
I.u[311] = {n: "Eau", t: 15, d: "L'eau est utile pour de nombreuses choses…", ep: 1, g: 3, l: 1, wd: true};
```

On modifie directement ces fichiers. Le serveur les compile en SWF quand le client les demande, et annonce
pour chacun un numéro de version calculé à partir du texte : le client, qui garde les lang en cache, recharge
tout fichier modifié. Il n'y a donc rien à générer ni à committer en plus.

- Les lignes `FILE_BEGIN`, `allowDomain`, `VERSION` et `FILE_END`, communes à tous les fichiers, sont
  ajoutées à la compilation : elles ne sont pas dans le texte.
- Les chaînes s'écrivent entre guillemets, avec `\n`, `\"` et `\\` ; les commentaires `// …` et les lignes
  vides sont permis.
- `lang/versions_fr.txt` (celui d'Ankama) ne sert plus qu'à l'ordre des fichiers ; ses numéros sont ignorés.
  Un nouveau fichier `lang/text/<nom>_fr.txt` est annoncé après les autres.
- Sur un serveur Temporis, le client Retro lit une seconde banque, `/dofus/temporis/lang/` : les mêmes textes, complétés
  par les saisons activées (fichiers `lang/<nom>_fr.txt` du module de la saison).
  Le nôtre ne lit que les lignes ajoutées, servies en un seul fichier (`swf/season_fr.swf`), par-dessus les textes du jeu.
- `${server.name}` et `${server.website}` y sont remplacés par le nom et le site du serveur (`emu.server`).
- `tools/RetroLangToText.java` télécharge les lang de Dofus Retro et les convertit dans ce format, dans un dossier
  hors du dépôt, pour en reprendre les textes voulus (la commande est en tête du fichier).
- Une erreur de syntaxe fait échouer le build (test `LangTextFilesTest`) avec le fichier, la ligne et la
  colonne.

La conversion des SWF d'Ankama a été vérifiée : recompilé, chaque texte redonne exactement la même suite
d'actions que l'original (seul `guilds` change : son `VERSION` interne, 91, ne correspondait pas à son nom, 109).

## Lancer avec Docker

Chaque commit sur `main` publie une image prête à l'emploi sur `ghcr.io/emu129/emu129`, taguée `sha-<commit>` ; celle de
la dernière version en ligne est taguée `latest` et `v<version>`. Le package doit rester **privé** : `lang/` et les migrations du monde contiennent des données
d'Ankama.

1. Une fois, connecte Docker à ghcr.io avec un jeton GitHub (*classic*, droit `read:packages`) :

   ```
   docker login ghcr.io -u RawZ06
   ```

2. Récupère l'image et lance-la (PowerShell, adapte les chemins à ton dossier) :

   ```
   docker pull ghcr.io/emu129/emu129:latest
   docker run -d --name emu129 --restart unless-stopped `
     -p 450:450 -p 5555:5555 -p 8080:8080 `
     -v emu129-data:/emu129 `
     -v "C:\Users\user\Documents\DOFUS SERVEUR PRIVE\Eratz\Eratz\Dofus:/dofus/client" `
     -e EMU_SERVER_NAME="Mon serveur" `
     ghcr.io/emu129/emu129:latest
   ```

3. Lance le client en configuration **Local**, comme sans Docker. Journaux : `docker logs -f emu129`.

Pour mettre à jour : `docker pull`, puis `docker rm -f emu129` et la même commande `docker run`. Les
comptes et personnages restent dans le volume.

| Dans le conteneur | Contenu |
| --- | --- |
| `/emu129` (volume `emu129-data`) | `data/` (bases SQLite), `logs/`, et `config/application.yml` si tu veux tes réglages |
| `/dofus/lang` | textes du jeu (`lang/versions_fr.txt` et `lang/text/`), inclus dans l'image ; monte un dossier ici seulement pour les remplacer |
| `/dofus/client` | dossier du client (celui de `Dofus.exe`) : ses cartes `data/maps` alignent la base, l'illustration du serveur y est installée |

Réglages, du plus faible au plus fort : ceux du jar, ceux de l'image (`docker/application.yml` : écoute
sur `0.0.0.0`, chemins ci-dessus), `/emu129/config/application.yml`, puis les variables d'environnement
(`EMU_SERVER_NAME`, `EMU_GAME_WELCOMEMESSAGE`, `EMU_PLUGINS_ENABLED_0=start-boost`…).

### Un processus par serveur

L'image démarre un petit lanceur, qui met les bases à jour puis lance deux processus à partir du même jar :

| Processus | Rôle (`emu.role`) | Options Java | Paquets échangés |
| --- | --- | --- | --- |
| connexion, comptes, site et textes du jeu | `login` | `LOGIN_JAVA_OPTS` (`-Xmx128m` par défaut) | `logs/packets-login.log` |
| jeu | `game` | `JAVA_OPTS`, par exemple `-e JAVA_OPTS="-Xmx512m"` | `logs/packets.log` |

- Dans `docker logs`, chaque ligne commence par son processus : `[login]`, `[game]`, `[migration]` ou `[launcher]`.
- Un processus tombé est relancé seul, après 1 s, puis 2, 4… jusqu'à une minute. Sans le jeu, on peut toujours se
  connecter : le serveur est affiché hors ligne.
- `docker stop` arrête les deux : le jeu ferme ses connexions et enregistre avant de finir.
- Les deux processus se parlent sur des ports locaux du conteneur, avec un secret tiré à chaque lancement. Rien à
  régler, et aucun port de plus à ouvrir.
- Mémoire : environ 300 Mo de plus qu'avec un seul processus.

### Un conteneur par serveur

Par défaut, un seul conteneur tient tout : c'est le plus simple, pour le développement. En ligne, on peut donner un
conteneur à la connexion et un à chaque serveur de jeu, avec la même image : on redémarre un serveur de jeu sans couper
les autres, et chacun a ses journaux et sa mémoire. [docker/compose.split.yaml](docker/compose.split.yaml) en donne un
exemple.

| Variable | Conteneur de la connexion | Conteneur d'un serveur de jeu |
| --- | --- | --- |
| `EMU_ROLE` | `login` | `game` |
| `EMU_NETWORK_LINKSECRET` | un secret long, le même partout | le même |
| `EMU_LOGIN_GAMEADDRESSES` | nom des conteneurs de jeu, dans l'ordre de `emu.servers` : `game,fast` | inutile |
| `EMU_SERVERID` | inutile | avec `emu.servers`, l'identifiant de celui qu'il tient |

- Tout le reste (bases, `emu.servers`, règles) est identique dans tous les conteneurs. Le plus simple est de partager le
  volume `/emu129` et de tout écrire dans `config/application.yml`. Avec SQLite, ce partage est obligatoire.
- La connexion met les bases à jour. Un serveur de jeu attend qu'elle ait fini, et elle attend l'arrêt des serveurs de
  jeu de l'ancienne version : tous les conteneurs se mettent à jour ensemble, dans n'importe quel ordre.
- Les conteneurs se parlent par le réseau interne de Docker, sur les ports 5600 (lien) et 8080 (pages du site). Seuls le
  port de connexion, le site et les ports de jeu se publient ; **jamais le 5600**.
- Le client navigateur doit savoir où est le jeu : `EMU_GAME_PORT=game:5555`
  (voir [Emu129-client-ruffle](https://github.com/Emu129/Emu129-client-ruffle)).
- Le client navigateur se connecte à la place des joueurs et annonce leur vraie adresse, montrée à l'entrée en jeu. Le
  serveur ne le croit que s'il est dans `EMU_NETWORK_TRUSTEDRELAYS` (réseaux ou adresses, séparés par des virgules) ;
  l'image y met `10.0.1.0/24`, le réseau `dokploy-network`. Ne jamais y mettre un réseau d'où arrivent des joueurs.
- Retour arrière : arrête les conteneurs de jeu, puis enlève `EMU_ROLE` et `EMU_LOGIN_GAMEADDRESSES` de celui de la
  connexion. Les données ne changent pas de place.

### Plusieurs serveurs de jeu

Sans rien régler, il y a un seul serveur de jeu, décrit par les réglages généraux. Pour en avoir plusieurs, on les
déclare dans `config/application.yml` ; le lanceur démarre un processus pour chacun (`[game-4007]`, `[game-22]`…) :

```yaml
emu:
  servers:
    - id: 4007                 # le client choisit l'illustration d'après ce numéro
      name: Classique
      port: 5555               # sans "save" : il garde la base principale
    - id: 22
      name: Rapide
      description: Trois fois plus d'expérience.
      port: 5556
      save:
        schema: rapide         # PostgreSQL : un schéma de la base principale, créé au premier lancement
        # url: jdbc:sqlite:./data/rapide.db      ou bien une base à part (username, password)
      rules:
        fights:
          experience-rate: 3
        characters:
          start-level: 60
```

- `type` (`classic` par défaut, ou `temporis`) est seulement affiché dans la liste des serveurs : il ne change aucune règle.
- `emu.server.name` reste le nom commun, dans les textes du client (« Compte Alaxar ») et les news. Un serveur sans `name` le
  porte aussi.
- `rules` accepte les mêmes noms que sous `emu` : `characters`, `fights`, `drops`, `jobs`, `guilds`, `archmonsters`,
  `zaaps`, `vip`, `duty-free`, `events`, `plugins` et `game.welcome-message` / `welcome-color`. Ce qui n'y est pas vient des réglages généraux.
- Rien ne démarre si deux serveurs ont le même identifiant, le même port ou la même sauvegarde, ou si une règle est mal
  écrite.
- Personnages, banques, amis, guildes et ventes sont propres à chaque serveur ; les comptes sont communs.
- Le monde est commun aussi : ce qu'un maître du jeu y change par la console (PNJ, téléporteurs, groupes de monstres,
  places de combat) vaut pour tous, les autres serveurs le voyant à leur prochain lancement.
- Les paquets de chacun vont dans `logs/packets-<id>.log`. Chaque port de jeu doit être ouvert (`-p 5556:5556`).
- L'écran de connexion les propose tous, avec leur état et le nombre de personnages du joueur sur chacun, même éteint ; un serveur qui
  s'arrête ou revient change d'état sous ses yeux.

#### Ouvrir un serveur de plus, un conteneur par serveur

Le conteneur du premier serveur de jeu reste tel quel : ni réglage, ni redémarrage. Exemple en variables d'environnement,
à donner à la connexion et au nouveau conteneur :

```
EMU_SERVERS_0_ID=4007
EMU_SERVERS_0_NAME=Eratz
EMU_SERVERS_0_PORT=5555
EMU_SERVERS_1_ID=643
EMU_SERVERS_1_NAME=Lithiniel
EMU_SERVERS_1_DESCRIPTION=Le serveur Temporis.
EMU_SERVERS_1_TYPE=temporis
EMU_SERVERS_1_PORT=5556
EMU_SERVERS_1_SAVE_SCHEMA=lithiniel
```

- Le premier garde l'identifiant qu'il a déjà (`EMU_LOGIN_SERVERID`, 4007 par défaut) : le nombre de personnages annoncé en
  dépend. Son nom, lui, change librement.
- L'identifiant du nouveau choisit son illustration (`clips/artworks/servers/643.swf` du client). Il ne change plus une fois
  le serveur ouvert.
- La connexion ajoute le nouveau conteneur à `EMU_LOGIN_GAMEADDRESSES` ; le nouveau conteneur prend `EMU_ROLE=game` et
  `EMU_SERVERID=643`. Le client navigateur ajoute `nouveau:5556` à `EMU_GAME_PORT`.
- Il crée lui-même sa sauvegarde à son premier démarrage. Dans l'image Docker, les schémas d'Eratz (4007) et de Lithiniel
  (643) sont déjà réglés dans `emu.saves` (voir « Base de données ») : `EMU_SERVERS_1_SAVE_SCHEMA` n'y change plus rien.
- Pour le fermer un temps, arrêter son conteneur : ses joueurs le voient hors ligne et ses personnages restent. Ne pas
  l'enlever de `EMU_SERVERS`.

#### Un serveur Temporis

Une saison est un plugin, à activer dans les règles d'un seul serveur ; les autres n'en voient rien. Ses multiplicateurs sont
des règles ordinaires, chacune réglable. Pour Parchomancie :

```yaml
emu:
  servers:
    - id: 643
      type: temporis
      # nom, port, sauvegarde…
      rules:
        plugins:
          enabled: [parchomancy]
          settings:
            parchomancy:
              page-drop-common: 4     # pages perdues, en % par monstre ; de même -rare, -epic et -legendary
              page-worth-common: 500  # prix d'une page aux yeux des bots, en kamas ; de même -rare (1 500), -epic (5 000) et -legendary (50 000). Son parchemin vaut le double
              pods-per-level: 10      # pods en plus à chaque niveau
              key-reward: 100         # Parchotons à qui remet la clé d'un étage le premier (2 000 à l'époque)
              key-drop: 10            # chance, en pour cent, qu'un monstre de la zone laisse la clé d'un étage « au plus chanceux »
              relic-drop: 100         # chance, en pour cent, qu'un gardien de donjon laisse sa relique
              tower-life: 100         # vie des chefs de la tour, en % de celle des vidéos
              collection-3: 500       # laines à réunir par tous à l'étage 3 (250 000 à l'époque)
              collection-9: 200       # gelées à réunir à l'étage 9 (20 000 à l'époque)
              collection-12: 500      # feuilles à réunir à l'étage 12 (500 000 à l'époque)
              collection-17: 500      # poils à réunir à l'étage 17 (quantité inconnue)
              cookie-drop: 100        # Sablé Yé, en % par monstre, à qui n'en a pas sur lui
              recycle-common: 1       # Parchotons rendus par parchemin ; de même -rare, -epic et -legendary
              tower-dofus-drop: 100   # Dofus des boss de la tour, en %, à chaque vainqueur qui n'en a pas sur lui
              price-emerald: 300      # prix chez Cléo Melette ; les autres réglages sont dans parchotons.csv
              price-food-wisdom: 4    # prix d'une pâtée ; de même -strength, -intelligence, -chance, -agility et -vitality
        characters:
          spell-points-per-level: 0   # les sorts viennent des parchemins
        fights:
          experience-rate: 3
          drop-rate: 3
        drops:
          all-items: true
        jobs:
          experience-rate: 3
          crushing-rate: 3            # runes du concasseur
```

En variables d'environnement, avec le serveur en deuxième position : `EMU_SERVERS_1_RULES_PLUGINS_ENABLED_0=parchomancy`,
`EMU_SERVERS_1_RULES_FIGHTS_DROPRATE=3`…

La saison fixe elle-même le reste : quatre joueurs au plus contre des monstres, caractéristiques sans paliers. Du Duty Free, elle
ne garde que la salle de `!shop` et ses vendeurs de cosmétiques, que `emu.duty-free.enabled` soit vrai ou faux
(`CosmeticsShop`, dans `emu-temporis-common`).

Sans Docker (`Lancer.bat`, éditeur), `emu.role` vaut `all` : tout reste dans un seul processus. Pour essayer le
lanceur : `java -jar emu129.jar launch`.

Construire l'image soi-même : `docker build -t emu129 .`

### Déploiement automatique (Dokploy)

Un push sur `main` ne met rien en ligne. C'est la publication d'une version (ci-dessous) qui appelle le webhook de
déploiement Dokploy. Son URL est dans le secret `DOKPLOY_DEPLOY_URL` du dépôt (Settings, Secrets and variables, Actions) ;
sans lui, la publication échoue. Le client navigateur
([Emu129-client-ruffle](https://github.com/Emu129/Emu129-client-ruffle)) fait de même avec son propre secret.
Avec un conteneur pour le jeu, son webhook va dans un second secret, `DOKPLOY_GAME_DEPLOY_URL` : les deux se mettent à
jour ensemble. Les webhooks des autres serveurs de jeu vont dans `DOKPLOY_EXTRA_GAME_DEPLOY_URLS`, un par ligne : sans lui,
la connexion attendrait à la prochaine mise à jour des bases l'arrêt d'un serveur que personne ne met à jour.

Pour qu'un de ces serveurs reste fermé, l'arrêter dans Dokploy (Stop) et couper son interrupteur Autodeploy : la CI le
laisse alors tel quel. Pour le rouvrir, remettre Autodeploy et cliquer sur Deploy.

### Publier une version

Le serveur et le client partagent un numéro, `1.x.y` : x pour des nouveautés (celles d'un même jour ensemble), y pour des
correctifs. Chaque dépôt garde en plus son numéro de build, celui de l'exécution de sa CI. L'Uplauncher et le site ont leur
propre rythme.

```
tools/publish.sh 1.2.0 notes.md
```

1. Le client est construit avec ce numéro (Emu129-client-ruffle, Actions, Build) et mis en ligne, une dizaine de minutes.
2. L'image du serveur, déjà construite et essayée à la fusion, prend les tags `v1.2.0` et `latest`, puis est déployée
   (Actions, Publish).
3. La Release `v1.2.0` de ce dépôt porte les nouveautés et les numéros de build.

**Version requise** : à la connexion, le client annonce son numéro (« Alaxar 1.2.0 »). Le serveur refuse un client plus ancien
que `emu.login.required-client-version` (`docker/application.yml`, variable `EMU_LOGIN_REQUIREDCLIENTVERSION`, vide pour
admettre tout le monde), et le jeu dit au joueur de recharger la page ou de relancer l'Uplauncher. Ce réglage n'est pas le
numéro publié : le relever seulement quand les clients plus anciens ne marchent plus, jamais au-dessus de la version
publiée en même temps. Le client part en premier, donc il est déjà en ligne quand le serveur l'exige.

**Correctif urgent**, sans embarquer ce qui attend sur `main` : partir du tag de la version en ligne dans une branche
`hotfix/1.2.1`, y lancer Build & publish Docker image (« Run workflow »), puis donner ce commit à `tools/publish.sh`. Pour
le client, donner de même un commit d'Emu129-client. Reporter ensuite le correctif sur `main`.

**Retour arrière**, sans rien reconstruire :

- serveur : Actions, Publish, avec le numéro d'une version déjà publiée ;
- client : dans Emu129-client-ruffle, Actions, Rollback, avec le même numéro.

Le serveur recule **avant** le client : il refuse sinon un client plus ancien que sa `required-client-version`. Pour revenir
avant la 1.2.0 (client 1.0.x), publier d'abord, sous un nouveau numéro, le dernier commit du serveur sans version requise.

Les bases ne reviennent pas en arrière : les migrations de la version retirée restent, et l'ancien serveur les ignore. Une
migration qui supprime ou renomme une colonne encore lue par la version en ligne interdit donc ce retour : la couper en
deux versions.

## Architecture

Architecture hexagonale : le domaine au centre, les cas d'usage autour, les adaptateurs à
l'extérieur. Les dépendances ne vont que vers le centre, et `ArchitectureTest` (ArchUnit) fait
échouer le build si une couche triche.

| Module | Rôle | Dépend de |
| --- | --- | --- |
| `emu-domain` | Comptes, personnages, cartes, discussion : objets-valeurs, règles, événements. Java pur. | rien |
| `emu-application` | Un cas d'usage par classe ; ports d'entrée (`port.in`) et de sortie (`port.out`). Java pur. | domain |
| `emu-protocol` | Protocole texte 1.29 : messages entrants et sortants typés, chiffrements du client. Java pur. | rien |
| `emu-plugin-api` | Contrat des plugins : événements, réglages, messages du client. | domain |
| `emu-network` | Serveurs Netty ; une session (machine à états) par connexion. | application, protocol |
| `emu-infrastructure` | JDBC + Flyway (sauvegarde et monde), lecture des cartes du client, BCrypt, tickets, présence en jeu, bus d'événements. | application, plugin-api |
| `emu-plugins` | Tes concepts de gameplay. | plugin-api |
| `emu-temporis-common` | Ce qui revient à chaque saison Temporis ; n'en connaît aucune. | plugin-api |
| `emu-temporis-parchomancy` | Parchomancie (Temporis Retro 2) : ses règles et ses données. | temporis-common |
| `emu-bootstrap` | Application Spring Boot : configuration validée, câblage, `emu129.jar`. | tous |

Parcours d'un message : `FrameDecoder` (découpe) → `GameSession` (état), puis `InGameHandler` une
fois le personnage choisi → `GameMessageParser` (typage) → cas d'usage → réponses typées
(`GameResponse`, `MapResponse`, `FightResponse`…, `ChatResponse`) → `ServerMessageEncoder`.

Ce qui arrive aux autres joueurs (apparition, départ, message) passe par le port
`PlayerConnection` : les cas d'usage notifient, l'adaptateur réseau traduit en paquets.

Chaque fonctionnalité a sa famille de nouvelles (`FightNotification`, `ItemNotification`…), son traducteur
(`FightNotificationTranslator`…) et ses réponses (`FightResponse`, `ItemResponse`…) : ajouter une nouvelle ne touche que sa
famille.

`ArchitectureTest` garde aussi les frontières qui préparent la suite : rien ne dépend d'un plugin, le serveur de
connexion (`network.login`) et le serveur de jeu (`network.game`) s'ignorent, le transport TCP ne connaît aucune règle
de jeu, et un port ne dépend jamais d'un service.

Le serveur de connexion ne connaît que les comptes et leur nombre de personnages par serveur (`character_counts`), qu'il
peut donc annoncer même quand un serveur de jeu est éteint. Ce qu'il demande au serveur de jeu (s'il est en
ligne, d'y faire entrer un compte, le résumé de ses personnages pour le site, fermer sa partie) passe par le port `GameServerLink`. Le
ticket d'entrée est créé et consommé par le serveur de jeu lui-même : il ne vaut que chez lui.

Les règles d'un serveur de jeu (création des personnages, taux, butin, métiers, guildes, archimonstres, zaaps) tiennent
dans `ServerRules`. `ServerRulesConfiguration` est le seul endroit qui les lit dans la configuration ; les services les
reçoivent.

Par défaut les deux serveurs tournent dans le même processus et `LocalGameServerLink` répond en mémoire. Entre deux
processus ou deux conteneurs, le serveur de jeu ouvre `GameLinkEndpoint` (`emu.game.link-port` et `link-address`) et le
serveur de connexion l'interroge par `RemoteGameServerLink` (`emu.login.game-addresses`), avec le même
`emu.network.link-secret`. Un serveur de jeu qui ne répond pas apparaît hors ligne, sans bloquer la connexion.

L'API du site suit le même partage : `web.login` (sessions, comptes, Uplauncher, écran de connexion, fichiers lang) et
`web.game` (personnages, guildes, encyclopédie). Le site ne parle qu'au processus de connexion, aux mêmes adresses :
`GameApiRouter` transmet les pages du jeu au port HTTP du serveur de jeu (`emu.login.game-addresses`) en annonçant le
compte connecté, dont le serveur de jeu vérifie lui-même le niveau. `/api/servers/{id}/…` nomme un serveur de jeu ; sans
ce préfixe, c'est le premier.

Le câblage Spring est rangé par fonctionnalité dans `emu-bootstrap` : `config.login` pour les comptes, `config.game`
pour tout le jeu (personnages, monde, combats, objets, guildes…). Une seule horloge, dans `ClockConfiguration`, est
injectée partout où le câblage a besoin de l'heure.

## Conventions

- Code entièrement en anglais, commentaires en français.
- Conventions Java standard, vérifiées par Checkstyle à chaque build (`config/checkstyle`).
- Pas de primitives pour les notions métier (`CharacterName`, `Level`, `Kamas`…).
- Refus attendus exprimés par des types scellés (`CreateCharacterResult`…), exceptions réservées aux bugs.

## Écrire un plugin

1. Une classe dans `emu-plugins` qui implémente `GamePlugin` (exemple : `StartBoostPlugin`).
2. Son nom complet dans `META-INF/services/fr.emu129.plugin.api.GamePlugin`.
3. Son id dans `emu.plugins.enabled`, ses réglages sous `emu.plugins.settings.<id>`.

Une saison Temporis a son propre module Maven (`emu-temporis-parchomancy`), qui ne dépend que de `emu-temporis-common` :
`ArchitectureTest` refuse qu'une saison en connaisse une autre. Rien de propre à une saison n'entre dans le reste du serveur.

Événements disponibles : `CharacterCreating` (modifiable, annulable), `CharacterCreated`,
`CharacterDeleted`, `CharacterSelected`, `PlayerEnteredGame`, `PlayerEnteredMap`, `PlayerLeftMap`, `PlayerArrivedOnCell`, et
`ChatMessageSending` (annulable : idéal pour des commandes comme `.start`).

`PluginContext.addConsoleCommand` ajoute une commande à la console des maîtres du jeu : le serveur vérifie les droits et la
montre dans `HELP`. Côté serveur, chaque sujet a son groupe (`ConsoleCommands`) ; en ajouter un ne demande que de le citer
dans `AdminConsoleConfiguration`.

`PluginContext.packets` échange des messages avec le client : le plugin réserve un préfixe que le serveur ne connaît pas
(`YT2|`) et envoie les siens à un joueur en jeu.

`PluginContext.spells` ajoute des sorts, ou remplace ceux d'une classe. Ils montent alors seuls avec le niveau du personnage.
Un sort passif ne se lance pas : ses effets sont donnés au début du combat, et rien ne les retire. Les effets 3000 et plus
(`EffectKind`) sont les nôtres : meilleur élément, tous les éléments, recul du lanceur, proie, sorts à chaque tour, cartes…
L'objet qui apprend un sort (`UseAction.LearnSpell`) peut aussi le monter, un niveau par exemplaire, jusqu'au niveau donné.
Un effet peut aussi attendre une condition (`EffectTargets`) : tour pair ou impair, camp, cartes ou blessures du lanceur.

`PluginContext.monsters` ajoute des monstres que ces sorts invoquent. Aucune carte ne les fait apparaître. Un sort passif
d'un monstre agit dès qu'il entre en combat. `addDropToAll` ajoute un objet au butin de tous les monstres.

`PluginContext.players` dit quelles quêtes un personnage a commencées ou terminées et combien d'objets il a sur lui. Avec
`SeasonProgress` (`emu-temporis-common`), une saison en fait des jauges, que notre client montre derrière son bouton sablier.

`PluginContext.storage` retient des valeurs pour chaque personnage (`module_data`) : elles sont propres au plugin et partent
avec le personnage. `PluginSpells.limitFightsToBar` réserve le combat aux sorts des premières cases de la barre, et
`arrangeBar` range cette barre hors combat : c'est ainsi que Parchomancie tient ses decks.

## Base de données

Deux bases séparées, SQLite par défaut, PostgreSQL possible (`--spring.profiles.active=postgres`) :

- **Sauvegarde** (`db/common/{sqlite,postgresql}` et `db/server/{sqlite,postgresql}`) : comptes, personnages et leurs objets.
  `db/save` est l'ancienne suite, figée en V66 : elle ne sert plus qu'à reprendre une base d'avant la 1.4.1. Les deux versions ne
  diffèrent que par les clés auto-incrémentées et par la façon de modifier une contrainte.
- **Monde** (`db/world`, le même SQL pour les deux) : le contenu fixe du jeu. `V1` crée les tables, les
  migrations suivantes les remplissent. Pour ajouter ou corriger du contenu (un PNJ, un dialogue, une
  carte), on écrit une nouvelle migration.

La sauvegarde contient deux familles de tables, qui ne se référencent jamais par une clé étrangère :

- **communes à tous les serveurs de jeu** : `accounts`, `remembered_logins`, `character_counts` (nombre de personnages
  de chaque compte par serveur, écrit par les serveurs de jeu), `login_news`, `login_banners`, VIP, sessions du site,
  dernières connexions et remises à zéro demandées (`season_resets`) ;
- **propres à un serveur de jeu** : toutes les autres, y compris la banque, les amis et les ennemis. Elles ne
  connaissent d'un compte que son identifiant (`account_id`).

Avec SQLite, les deux familles du premier serveur sont dans `data/save.db`. Avec PostgreSQL, chacune a son schéma dans la base
principale :

- `common` pour les tables communes (`emu.login.database.schema`), créé et mis à jour par la connexion ;
- un schéma par serveur, créé et mis à jour par ce serveur, qui attend seulement que `common` soit prêt.

```yaml
emu:
  saves:                       # par identifiant de serveur ; l'emporte sur `save.schema` de emu.servers
    643:
      schema: lithiniel
      copy-from: lithiniel_140 # facultatif : d'où reprendre les personnages tant que son schéma n'existe pas (main : le principal)
```

`docker/application.yml` règle ainsi Eratz et Lithiniel. Un serveur PostgreSQL sans schéma garde ses personnages dans le schéma
principal.

**Passage d'une base d'avant la 1.4.1.** Il se fait seul, au premier démarrage, dans n'importe quel ordre de conteneurs : la
connexion attend l'arrêt des anciens serveurs de jeu, copie les comptes, puis chaque serveur copie ses personnages. La copie est
comparée ligne à ligne à l'original avant de prendre son nom ; interrompue, elle recommence. Rien n'est effacé : les anciens
schémas restent, et un ancien schéma qui portait déjà le nom voulu devient `<nom>_archive_<date>`. Un serveur qui s'ouvrirait
vide alors que des comptes y ont des personnages refuse de démarrer et dit pourquoi.

Revenir à la 1.4.0 retrouve les anciens schémas, tels qu'ils étaient au passage : ce qui a été joué depuis reste dans les nouveaux.
Repasser ensuite en 1.4.1 reprend les nouveaux schémas, pas ce qui a été joué en 1.4.0 ; pour repartir de la 1.4.0, renommer
d'abord `common`, `eratz` et `lithiniel`.

Un compte ne se supprime pas, il se bannit : effacer sa ligne à la main laisserait ses personnages dans chaque sauvegarde.

Règles du schéma : noms en anglais, une valeur par colonne (une liste devient une table avec une colonne
`position`), `NULL` plutôt que des valeurs magiques, clés étrangères et `CHECK` partout où c'est possible,
sauf vers `accounts`.
Les identifiants de cartes, PNJ, monstres et dialogues sont ceux du client 1.29.1, qui s'en sert pour
afficher dessins, noms et textes ; les noms et textes sont recopiés dans la base pour s'y retrouver.

## Construire

```
./mvnw verify              # Checkstyle, tests unitaires, JDBC, bout en bout, ArchUnit
./mvnw -pl emu-bootstrap -am package   # produit emu-bootstrap/target/emu129.jar
```

Les tests de bout en bout se jouent aussi sur PostgreSQL (la CI le fait) : créer deux bases vides `emu129` et
`emu129_world`, puis lancer `./mvnw verify -Dgroups=e2e` avec `EMU_TEST_POSTGRESQL_URL=jdbc:postgresql://localhost:5432`
et `SPRING_PROFILES_ACTIVE=postgres`. Une migration doit passer sur les deux : une colonne `BOOLEAN` reçoit `TRUE` ou
`FALSE`, jamais 1 ou 0.

Tests de bout en bout seuls (serveur assemblé, faux client 1.29) : `./mvnw verify -Dgroups=e2e` ; sans eux :
`./mvnw verify -DexcludedGroups=e2e`. La CI lance les deux à chaque PR, dans deux jobs (`verify` et `e2e`).

### Couverture et tests de mutation

Chaque module produit son rapport de couverture JaCoCo à `./mvnw verify`, dans `target/site/jacoco/index.html`.

Les tests de mutation (pitest) mesurent ce que les tests vérifient vraiment : pitest modifie le code compilé (une
condition inversée, un retour vidé, un appel retiré) et relance les tests ; un mutant qui survit est une ligne que rien
ne contrôle. Ils portent sur `emu-domain`, `emu-application`, `emu-protocol` et `emu-network`, derrière le profil
`mutation` :

```
./mvnw install -DskipTests                       # une fois, pour que les modules se trouvent entre eux
./mvnw -Pmutation verify -pl emu-domain          # un module (quelques minutes)
./mvnw -Pmutation verify -DexcludedGroups=e2e    # les quatre (long)
```

Le rapport est dans `target/pit-reports/index.html` de chaque module. Chaque module fixe dans son `pom.xml` la part
minimale de mutants tués (`pitest.mutation-threshold`) et de lignes couvertes (`pitest.coverage-threshold`) : en dessous,
la construction échoue. Ces seuils ne font que monter.
La CI rejoue les mutants des modules touchés par une PR (`.github/workflows/mutation.yml`) et garde le rapport en
artefact.

### Ajouter un scénario de bout en bout

Les scénarios sont dans `emu-bootstrap/src/test/java/fr/emu129/bootstrap/endtoend`. Chacun démarre le serveur (connexion
et jeu) sur des bases jetables et joue avec les paquets du client ; `FightScenarioTest` sert de modèle.

1. Créer une classe de test qui hérite de `EndToEndTest`.
2. Préparer le personnage : `newPlayer("Frappeur", 8).level(60).strength(100).spell(141, 5)`, et `.wear(objet, 6)` pour
   l'équiper. `command("…")` lance toute autre commande de maître du jeu. Chaque personnage a son compte : prendre un nom
   (des lettres) qu'aucun autre test n'utilise.
3. Préparer la cible : `Dummy.create(world, niveau, vie, expérience)`, un monstre qui ne joue pas et ne résiste à rien.
4. Se battre : `attack(cible)`, `cast(sort, TestPlayer.TARGET_CELL)`, `passTurn()` puis `awaitTurn()`.
5. Vérifier les paquets reçus, et la base avec `database("test.db")` (sauvegarde) ou `database("world.db")` (monde).

En combat, chaque tirage donne le plus haut résultat : dégâts maximum, ni coup critique, ni échec, ni butin. `dice.next(1, 0)`
choisit les prochains tirages : pour un sort, d'abord l'échec critique (0 : raté), puis le coup critique (0 : réussi).
Si le serveur ne répond pas, l'erreur montre les vingt derniers messages échangés.

Java 25 minimum pour compiler. Spring Boot 4.2, Netty 4.2, Maven 3.9.
