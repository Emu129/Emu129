package fr.emu129.protocol.incoming;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;

import fr.emu129.protocol.codec.PathCodec;

/** Messages du serveur de jeu. */
public sealed interface GameRequest extends ClientMessage {

    /** AT : ticket reçu du serveur de connexion. */
    record Ticket(String value) implements GameRequest {
    }

    /** AV : région du compte. */
    record Region() implements GameRequest {
    }

    /** Ai, Ag, Ak : identifiant machine, cadeaux, clé ; reçus mais sans effet ici. */
    record Acknowledged(String prefix) implements GameRequest {
    }

    /** Af : position dans la file d'attente. */
    record QueueStatus() implements GameRequest {
    }

    /** AL : liste des personnages. */
    record CharacterList() implements GameRequest {
    }

    /** AP : nom aléatoire. */
    record RandomName() implements GameRequest {
    }

    /** AA : création ; couleurs en décimal, -1 pour la couleur par défaut. */
    record CharacterCreation(String name, int breedId, int genderId,
                             int primaryColor, int secondaryColor, int tertiaryColor) implements GameRequest {
    }

    /** AD : suppression, avec la réponse secrète éventuelle. */
    record CharacterDeletion(long characterId, String secretAnswer) implements GameRequest {
    }

    /** AS : sélection. */
    record CharacterSelection(long characterId) implements GameRequest {
    }

    /** ping / qping : mesure de latence. */
    record Ping(boolean quick) implements GameRequest {
    }

    /** GC : création du contexte de jeu (1 = hors combat). */
    record GameContextCreation(int type) implements GameRequest {
    }

    /** GI : la carte est chargée côté client, il demande ce qu'elle contient. */
    record MapInformation() implements GameRequest {
    }

    /**
     * BM : message de discussion.
     *
     * @param channel     symbole du canal (* = général)
     * @param attachments objets liés, transmis tels quels
     */
    record ChatMessage(String channel, String text, String attachments) implements GameRequest {
    }

    /** GA001 : déplacement demandé, déjà découpé en segments. */
    record MovementRequest(List<PathCodec.Segment> path) implements GameRequest {
        public MovementRequest {
            path = List.copyOf(path);
        }
    }

    /** GA300 sort;cellule : lancer un sort pendant son tour de combat. */
    record SpellCastRequest(int spellId, int cellId) implements GameRequest {
    }

    /** GA303 cellule : frapper avec son arme (ou à mains nues) pendant son tour de combat. */
    record CloseCombatRequest(int cellId) implements GameRequest {
    }

    /** GKK : le client a terminé l'action annoncée (fin d'animation du déplacement). */
    record ActionFinished(int actionId) implements GameRequest {
    }

    /** GKE : le client a interrompu l'action, en s'arrêtant sur cette cellule. */
    record ActionInterrupted(int actionId, int cellId) implements GameRequest {
    }

    /**
     * cC : le joueur active (+) ou coupe (-) des canaux de discussion.
     *
     * @param channels symboles des canaux concernés, ex. « : » pour le commerce
     */
    record ChannelSubscription(boolean enabled, String channels) implements GameRequest {
    }

    /**
     * Yd : le joueur lance des dés.
     *
     * @param channel symbole du canal où montrer le résultat
     */
    record DiceRollRequest(int count, int faces, String channel) implements GameRequest {
    }

    /** Gp : pendant le placement, aller sur cette cellule. */
    record FightPlaceChange(int cellId) implements GameRequest {
    }

    /** GR : prêt (1) ou plus prêt (0) pendant le placement. */
    record FightReady(boolean ready) implements GameRequest {
    }

    /** Gt : le joueur finit son tour. */
    record TurnPass() implements GameRequest {
    }

    /** GT : le client a fini d'afficher la fin d'un tour ; rien à faire. */
    record TurnAcknowledged() implements GameRequest {
    }

    /** GQ : quitter le combat. */
    record FightLeave() implements GameRequest {
    }

    /** GQ[id] : « Exclure » un autre combattant pendant le placement. */
    record FightExpulsion(long fighterId) implements GameRequest {
    }

    /** BA : ligne tapée dans la console des maîtres du jeu. */
    record AdminCommand(String commandLine) implements GameRequest {
    }

    /** BYA : se dire absent, ou de retour. */
    record AwayToggle() implements GameRequest {
    }

    /** BYI : devenir invisible à qui n'est pas ami, ou redevenir visible. */
    record InvisibleToggle() implements GameRequest {
    }

    /** BW nom : où est ce joueur ? Sans nom, soi-même. */
    record WhoIsRequest(String name) implements GameRequest {
    }

    /** BD : le client demande la date et l'heure du serveur, pour son horloge et le calendrier du jeu. */
    record ServerTimeRequest() implements GameRequest {
    }

    /** DC : parler à un PNJ de la carte. */
    record DialogStart(int npcActorId) implements GameRequest {
    }

    /** DR : réponse choisie à une question. */
    record DialogAnswer(int questionId, int answerId) implements GameRequest {
    }

    /** DV : le joueur ferme le dialogue. */
    record DialogLeave() implements GameRequest {
    }

    /** jR : recevoir la récompense d'un succès, ou de tous ceux qui en attendent une (jR-1). */
    record AchievementRewardClaim(OptionalInt achievementId) implements GameRequest {
        public AchievementRewardClaim {
            Objects.requireNonNull(achievementId, "achievementId");
        }
    }

    /** QL : le journal de quêtes s'ouvre et demande la liste des quêtes. */
    record QuestList() implements GameRequest {
    }

    /** QS : le journal demande l'étape en cours d'une quête (QSquête, suivi d'un décalage que le serveur ignore). */
    record QuestSteps(int questId) implements GameRequest {
    }

    /** GA500 : utiliser un objet interactif de la carte avec une compétence (114 : utiliser un zaap). */
    record Interaction(int cellId, int skillId) implements GameRequest {
    }

    /** GA900 : défier ce joueur. */
    record Challenge(int targetId) implements GameRequest {
    }

    /** GA901 (accepter) ou GA902 (refuser, ou annuler son propre défi) : réponse au défi de l'autre joueur. */
    record ChallengeAnswer(int otherId, boolean accept) implements GameRequest {
    }

    /** GA906 : agresser ce joueur. */
    record Aggression(int targetId) implements GameRequest {
    }

    /** VB : un VIP ouvre sa banque sans banquier. */
    record BankAnywhere() implements GameRequest {
    }

    /** VZ : un VIP ouvre la liste des zaaps sans être devant l'un d'eux. */
    record ZaapAnywhere() implements GameRequest {
    }

    /** WU : voyager vers le zaap de cette carte. */
    record ZaapTravel(int mapId) implements GameRequest {
    }

    /** GF : la tombe libère son âme. */
    record SoulRelease() implements GameRequest {
    }

    /** Wu : voyager vers le zaapi de cette carte. */
    record ZaapiTravel(int mapId) implements GameRequest {
    }

    /** Wv : fermer la liste des zaapis. */
    record ZaapiClose() implements GameRequest {
    }

    /** WS : se sauvegarder au zaap dont la liste est ouverte. */
    record ZaapSave() implements GameRequest {
    }

    /** WV : fermer la liste des zaaps. */
    record ZaapClose() implements GameRequest {
    }

    /** BaM : clic d'un maître du jeu sur la carte du monde, aux coordonnées x,y. */
    record AdminWorldMapTeleport(int x, int y) implements GameRequest {
    }

    /** Liste d'amis (FL) ou d'ennemis (iL). */
    record ContactList(ContactListKind kind) implements GameRequest {
    }

    /**
     * Ajout à la liste d'amis (FA) ou d'ennemis (iA).
     *
     * @param target « %nom » pour un personnage, « *pseudo » pour un compte, ou un nom de personnage seul
     */
    record ContactAddition(ContactListKind kind, String target) implements GameRequest {
    }

    /** Retrait de la liste d'amis (FD) ou d'ennemis (iD) : nom de personnage ou pseudo de compte. */
    record ContactRemoval(ContactListKind kind, String target) implements GameRequest {
    }

    /** FN ou iN pseudo|note : la note personnelle du joueur sur un ami ou un ennemi. */
    record ContactNoteChange(ContactListKind kind, String accountNickname, String note) implements GameRequest {
    }

    /** Ce que demande un personnage marié, ou sur le point de l'être. */
    sealed interface SpouseRequest extends GameRequest {

        /** GA618 ou GA619 : dire oui ou non au prêtre. */
        record PriestAnswer(boolean accepted) implements SpouseRequest {
        }

        /** FJS : rejoindre son conjoint. */
        record Join() implements SpouseRequest {
        }

        /** FJC+ ou FJC- : suivre son conjoint à la boussole, ou arrêter. */
        record Follow(boolean following) implements SpouseRequest {
        }
    }

    /** FO+ ou FO- : être prévenu, ou non, quand un ami se connecte. */
    record FriendConnectionNotice(boolean enabled) implements GameRequest {
    }

    /** nT : la liste de ses titres, pour la fenêtre Titres du client Retro. */
    record TitleList() implements GameRequest {
    }

    /** nt&lt;titre&gt; : porter un de ses titres ; vide pour n'en porter aucun (numéro 0 ou négatif). */
    record TitleChoice(OptionalInt titleId) implements GameRequest {
    }

    /** xG : ses ensembles d'équipement rapide, à l'ouverture de leur panneau (propre au client Emu129). */
    record EquipmentSetList() implements GameRequest {
    }

    /** xE&lt;ensemble&gt;|&lt;icône&gt;|&lt;nom&gt; : renommer un ensemble, ou le créer avec l'équipement porté. */
    record EquipmentSetEdition(int number, int icon, String name) implements GameRequest {
    }

    /** xS&lt;ensemble&gt; : y enregistrer l'équipement porté. */
    record EquipmentSetSave(int number) implements GameRequest {
    }

    /** xD&lt;ensemble&gt; : le supprimer. */
    record EquipmentSetDeletion(int number) implements GameRequest {
    }

    /** xL&lt;ensemble&gt; : tout équiper. */
    record EquipmentSetEquip(int number) implements GameRequest {
    }

    /** OrA&lt;case&gt;;&lt;objet&gt; : mettre un objet dans la barre (Dofus Retro). */
    record ItemShortcutAddition(int position, long itemId) implements GameRequest {
    }

    /** OrM&lt;case&gt;;&lt;nouvelle case&gt; : déplacer un raccourci d'objet. */
    record ItemShortcutMove(int from, int to) implements GameRequest {
    }

    /** OrR&lt;case&gt; : enlever un raccourci d'objet de la barre. */
    record ItemShortcutRemoval(int position) implements GameRequest {
    }

    /** eU : jouer une attitude (s'asseoir, saluer…). */
    record EmoteUse(int emoteId) implements GameRequest {
    }

    /** BS : afficher un smiley au-dessus de son personnage. */
    record SmileyUse(int smileyId) implements GameRequest {
    }

    /** eD : se tourner dans une direction (0 à 7). */
    record DirectionChange(int direction) implements GameRequest {
    }

    /** OM id|position[|quantité] : déplacer un objet (équiper, ranger dans le sac : -1). */
    record ItemMove(long itemId, int position, int quantity) implements GameRequest {
    }

    /** Od id|quantité : détruire des exemplaires d'un objet. */
    record ItemDestruction(long itemId, int quantity) implements GameRequest {
    }

    /** OD : poser des exemplaires d'un objet du sac au sol. */
    record ItemDrop(long itemId, int quantity) implements GameRequest {
    }

    /**
     * OU id[|cible[|cellule[|quantité]]] : utiliser un objet du sac, sur soi, sur un autre joueur ou sur une cellule
     * visée (fée d'artifice), une ou plusieurs fois de suite (Dofus Retro).
     */
    record ItemUse(long itemId, OptionalLong targetId, OptionalInt cellId, int quantity) implements GameRequest {
        public ItemUse(long itemId, OptionalLong targetId, OptionalInt cellId) {
            this(itemId, targetId, cellId, 1);
        }

        public ItemUse(long itemId) {
            this(itemId, OptionalLong.empty(), OptionalInt.empty());
        }
    }

    /** Ol id,1 ou Ol id,0 : marquer un objet comme favori, ou retirer la marque (Dofus Retro). */
    record ItemFavorite(long itemId, boolean favorite) implements GameRequest {
    }

    /**
     * ET 1|objets ou ET 2|objets : déposer d'un coup ces objets du sac dans le coffre ouvert, ou seulement ceux qui
     * s'y trouvent déjà. Dofus Retro y donne des familles d'objets ; notre client donne ceux qu'il montre, car ses
     * filtres (runes, pierres d'âme, objets d'apparat) ne sont pas tous des familles.
     */
    record TransferAll(boolean onlyStored, Set<Long> itemIds) implements GameRequest {
        public TransferAll {
            itemIds = Set.copyOf(itemIds);
        }
    }

    /** Ox id|position : séparer l'Obvijevan de l'objet qui le porte. */
    record LivingItemDissociation(long itemId) implements GameRequest {
    }

    /** Of id|position|nourriture : nourrir l'Obvijevan d'un objet avec un objet du sac. */
    record LivingItemFeeding(long itemId, long foodId) implements GameRequest {
    }

    /** Os id|position|apparence : choisir l'apparence d'un objet vivant (1 à 20). */
    record LivingItemSkinChange(long itemId, int skin) implements GameRequest {
    }

    /** ER type|cible : ouvrir l'étal d'un PNJ (0) ou proposer un échange à un joueur (1). */
    record ExchangeRequest(int type, long targetId, int skillId) implements GameRequest {

        public static final int NPC_SHOP = 0;
        public static final int PLAYER_TRADE = 1;
        /** « Échanger », dans le menu d'un PNJ : troquer des objets contre d'autres. */
        public static final int NPC_BARTER = 2;
        /** « Acheter » à l'étal d'un marchand. */
        public static final int MERCHANT = 4;
        /** « Organiser mon magasin » : sans cible. */
        public static final int OWN_SHOP = 6;
        /** « Vendre » puis « Acheter », dans le menu du vendeur d'un hôtel de vente. */
        public static final int AUCTION_SELL = 10;
        public static final int AUCTION_BUY = 11;
        /** « Inviter à » puis « Demander à » fabriquer, dans le menu d'un joueur : la compétence suit la cible. */
        public static final int CRAFT_FOR_CLIENT = 12;
        public static final int ASK_CRAFTER = 13;
        /** « Relever la collecte », dans le menu d'un percepteur. */
        public static final int TAX_COLLECTOR = 8;
        /** Inventaire de la dragodinde équipée : sans cible. */
        public static final int MOUNT_BAG = 15;
        /** « Ressusciter un familier », dans le menu d'un PNJ. */
        public static final int KENNEL = 9;
        public static final int PET_RESURRECTION = 17;
        /** « Échanger une monture », dans le menu d'un PNJ : son certificat contre un parchemin. */
        public static final int MOUNT_BARTER = 18;

        public ExchangeRequest(int type, long targetId) {
            this(type, targetId, 0);
        }
    }

    /** EP barre O+objet|quantité ou O-objet|quantité : paiement d'un artisan, dû ou seulement en cas de réussite. */
    record CraftPaymentItem(boolean onSuccess, boolean added, long itemId, int quantity) implements GameRequest {
    }

    /** EP barre G montant : kamas du paiement en tout. */
    record CraftPaymentKamas(boolean onSuccess, long amount) implements GameRequest {
    }

    /** EW+ ou EW- : mode public de l'artisan. */
    record CraftPublicMode(boolean enabled) implements GameRequest {
    }

    /** EJF métier : les artisans de ce métier, dans la liste ouverte. */
    record CraftersOfJob(int jobId) implements GameRequest {
    }

    /** JO place|conditions|cases minimales : conditions d'artisan du métier à cette place dans le livre. */
    record JobOptionsChange(int index, int conditions, int minSlots) implements GameRequest {
    }

    /** EA : accepter l'échange proposé. */
    record ExchangeAccept() implements GameRequest {
    }

    /** EK : valider ou dévalider l'échange. */
    record ExchangeReady() implements GameRequest {
    }

    /** EV : fermer l'étal, refuser ou annuler l'échange. */
    record ExchangeLeave() implements GameRequest {
    }

    /** EB objet|quantité : acheter à l'étal ouvert ; un modèle chez un PNJ, un objet du magasin d'un marchand. */
    record ShopBuy(int itemId, int quantity) implements GameRequest {
    }

    /** ES objet|quantité : revendre à l'étal ouvert. */
    record ShopSell(long itemId, int quantity) implements GameRequest {
    }

    /** EMO+objet|quantité ou EMO-objet|quantité : poser ou reprendre des exemplaires sur la table d'échange. */
    record ExchangeItemMove(boolean added, long itemId, int quantity) implements GameRequest {
    }

    /** EMO-objet|quantité-objet|quantité… : plusieurs objets posés ou repris d'un coup. */
    record ExchangeItemMoves(List<ExchangeItemMove> moves) implements GameRequest {

        public ExchangeItemMoves {
            moves = List.copyOf(moves);
        }
    }

    /**
     * EMO+ objet|quantité|prix : mise en vente. La quantité est le numéro de la taille du lot (1 à 3) dans un hôtel
     * de vente ; dans son magasin, 0 change le prix d'un objet qui y est déjà.
     */
    record PricedItemOffer(long itemId, int quantity, long price) implements GameRequest {
    }

    /** EO : les ogrines du compte, demandées par l'inventaire qui s'ouvre (ajout d'Emu129). */
    record OgrineBalance() implements GameRequest {
    }

    /** Eq : ce que coûterait le mode marchand. */
    record MerchantQuote() implements GameRequest {
    }

    /** EQ : passer en mode marchand, une fois la taxe acceptée. */
    record MerchantStart() implements GameRequest {
    }

    /** Guilde. */
    sealed interface GuildRequest extends GameRequest {

        /** Onglets de la fenêtre de guilde. */
        enum Tab { GENERAL, MEMBERS, INFORMATION, BOOSTS, TAX_COLLECTORS, MOUNT_PARKS, HOUSES }

        /** gC : fonder une guilde. */
        record Creation(int background, int backgroundColor, int symbol, int symbolColor, String name)
                implements GuildRequest {
        }

        /** gV : fermer la fenêtre de création. */
        record CreationCancel() implements GuildRequest {
        }

        /** gI… : remplir un onglet. */
        record Consultation(Tab tab) implements GuildRequest {
        }

        /** gJR nom : inviter un joueur. */
        record Invite(String name) implements GuildRequest {
        }

        /** gJK : accepter une invitation. */
        record Accept() implements GuildRequest {
        }

        /** gJE : refuser une invitation, ou annuler la sienne. */
        record Refuse() implements GuildRequest {
        }

        /** gK nom : exclure un membre, ou partir si c'est son propre nom. */
        record Dismissal(String name) implements GuildRequest {
        }

        /** gP : changer le rang, la part d'expérience et les droits d'un membre. */
        record MemberProfile(long memberId, int rank, int experiencePercent, int rights) implements GuildRequest {
        }

        /** gEN texte : le message du jour. */
        record NoteEdition(String text) implements GuildRequest {
        }

        /** gEI texte : la page d'informations. */
        record InformationEdition(String text) implements GuildRequest {
        }

        /** gER rang;nom|… : renommer des rangs ; un nom vide rend celui d'origine. */
        record RankNamesEdition(Map<Integer, String> names) implements GuildRequest {
            public RankNamesEdition {
                names = Map.copyOf(names);
            }
        }

        /** gER-1;0 : rendre à tous les rangs leur nom d'origine. */
        record RankNamesReset() implements GuildRequest {
        }

        /** gB lettre : améliorer une caractéristique des percepteurs. */
        record Improvement(char characteristic) implements GuildRequest {
        }

        /** gb sort : améliorer un sort des percepteurs. */
        record SpellImprovement(int spellId) implements GuildRequest {
        }

    }

    /** Maisons, et codes des portes et des coffres. */
    sealed interface HouseRequest extends GameRequest {

        /** GA507 compétence : une action du menu de la maison où l'on se trouve. */
        record IndoorAction(int skillId) implements HouseRequest {
        }

        /** hB prix : acheter la maison au prix affiché. */
        record Purchase(long price) implements HouseRequest {
        }

        /** hS prix : la mettre en vente à ce prix ; 0 pour ne plus la vendre. */
        record PriceChange(long price) implements HouseRequest {
        }

        /** hV : fermer la fenêtre de vente. */
        record SaleClose() implements HouseRequest {
        }

        /** hQ joueur : le mettre à la porte de sa maison. */
        record KickOut(long characterId) implements HouseRequest {
        }

        /** KK type|code : donner le code demandé, ou celui qu'on choisit ; vide sans code. */
        record CodeEntry(String code) implements HouseRequest {
            public CodeEntry {
                Objects.requireNonNull(code, "code");
            }

            /** Un code n'a rien à faire dans les journaux. */
            @Override
            public String toString() {
                return "CodeEntry[]";
            }
        }

        /** KV : fermer la fenêtre des codes. */
        record CodeClose() implements HouseRequest {
        }

        /** hG : la maison où il se trouve est-elle partagée avec sa guilde ? */
        record ShareQuery() implements HouseRequest {
        }

        /** hG+ ou hG- : la partager avec sa guilde, ou ne plus la partager. */
        record Sharing(boolean shared) implements HouseRequest {
        }

        /** hG droits : ce que sa guilde peut y faire, en somme de bits. */
        record ShareRights(int rights) implements HouseRequest {
        }
    }

    /** Enclos et maisons de guilde, depuis la fenêtre de guilde. */
    sealed interface GuildTravelRequest extends GuildRequest {

        /** gf carte : se téléporter dans un enclos de sa guilde. */
        record ToMountPark(int mapId) implements GuildTravelRequest {
        }

        /** gh maison : se téléporter dans une maison de sa guilde. */
        record ToHouse(int houseId) implements GuildTravelRequest {
        }
    }

    /** Percepteurs de guilde. */
    sealed interface TaxCollectorRequest extends GuildRequest {

        /** gITV : l'onglet des percepteurs se ferme. */
        record ListClosed() implements TaxCollectorRequest {
        }

        /** gH : poser un percepteur sur la carte. */
        record Hire() implements TaxCollectorRequest {
        }

        /** gF acteur : retirer un percepteur de la carte. */
        record Dismissal(int actorId) implements TaxCollectorRequest {
        }

        /** gTJ percepteur|défenseur : venir le défendre, à la place d'un autre ou (-1) sur une place libre. */
        record Defence(int collectorId, int replacedId) implements TaxCollectorRequest {
        }

        /** gTV percepteur : ne plus aller le défendre. */
        record DefenceEnd(int collectorId) implements TaxCollectorRequest {
        }

        /** GA909 acteur : attaquer un percepteur de la carte. */
        record Attack(int actorId) implements TaxCollectorRequest {
        }
    }

    /** Traques. */
    enum HuntRequest implements GameRequest {
        /** Ghr : il cherche une cible. */
        SEARCH,
        /** Ghu : il ne cherche plus. */
        CANCEL,
        /** GhA : il accepte la cible trouvée. */
        ACCEPT
    }

    /** Conquête de territoire. */
    sealed interface ConquestRequest extends GameRequest {

        /** CB : ce que rapportent les zones de son camp. */
        record BonusQuery() implements ConquestRequest {
        }

        /** Cb : la balance du monde et de la zone. */
        record BalanceQuery() implements ConquestRequest {
        }

        /** CWJ : l'onglet des zones s'ouvre. */
        record WorldWatch() implements ConquestRequest {
        }

        /** CWV : il se ferme. */
        record WorldWatchEnd() implements ConquestRequest {
        }

        /** CIJ : l'onglet de défense du prisme de la zone s'ouvre. */
        record PrismWatch() implements ConquestRequest {
        }

        /** CIV : il se ferme. */
        record PrismWatchEnd() implements ConquestRequest {
        }

        /** CFJ : venir défendre ce prisme. */
        record Defence() implements ConquestRequest {
        }

        /** CFV : ne plus aller le défendre. */
        record DefenceEnd() implements ConquestRequest {
        }

        /** CFS joueur : échanger sa place avec lui, entre combattants et réservistes. */
        record PlaceExchange(long characterId) implements ConquestRequest {
        }

        /** GA912 acteur : attaquer un prisme de la carte. */
        record PrismAttack(int actorId) implements ConquestRequest {
        }

        /** GA512 acteur : utiliser un prisme de la carte pour voyager. */
        record PrismUse(int actorId) implements ConquestRequest {
        }

        /** Wp carte : aller au prisme de cette carte. */
        record PrismTravel(int mapId) implements ConquestRequest {
        }

        /** Ww : fermer la liste des prismes. */
        record PrismListClose() implements ConquestRequest {
        }
    }

    /** Fenêtre d'achat des hôtels de vente. */
    sealed interface AuctionRequest extends GameRequest {

        /** EHT type : les modèles en vente de ce type. */
        record BrowseType(int itemTypeId) implements AuctionRequest {
        }

        /** EHl modèle : ce qui est en vente de ce modèle. */
        record BrowseTemplate(int templateId) implements AuctionRequest {
        }

        /** EHP modèle : son prix moyen dans cet hôtel. */
        record AveragePrice(int templateId) implements AuctionRequest {
        }

        /** EHS type|modèle : recherche par nom, que le client a déjà traduite en modèle. */
        record Search(int itemTypeId, int templateId) implements AuctionRequest {
        }

        /** EHB ligne|taille du lot|prix : acheter le lot affiché à ce prix. */
        record Purchase(int lineId, int lotRank, long price) implements AuctionRequest {
        }
    }

    /** EMG montant : kamas posés sur la table d'échange (le total). */
    record ExchangeKamas(long amount) implements GameRequest {
    }

    /** Ec nombre : combien de fois faire la recette posée. */
    record CraftQuantity(int quantity) implements GameRequest {
    }

    /** Em1 ou Em0 : l'artisan signe, ou non, ce qu'il fabrique pour un client. */
    record CraftSignature(boolean signed) implements GameRequest {
    }

    /** EFa objet;quantité ou EFr objet;quantité : le client remplit le sac d'une forgemagie, ou en reprend. */
    record ForgeBagChange(long itemId, int quantity, boolean added) implements GameRequest {
    }

    /** EFm1;objet;quantité ou EFm0;objet;quantité : l'artisan pose sur l'établi ce que le sac contient, ou l'y remet. */
    record ForgeBenchMove(long itemId, int quantity, boolean placed) implements GameRequest {
    }

    /** EFb1 ou EFb0 : valider le sac d'une forgemagie, ou le rouvrir. */
    record ForgeBagLock(boolean locked) implements GameRequest {
    }

    /** EFl1 ou EFl0 : passer toutes les runes posées, ou s'arrêter. */
    record ForgeAll(boolean started) implements GameRequest {
    }

    /** EMR nombre : refaire la dernière recette de l'atelier autant de fois de plus. */
    record CraftRepeat(int times) implements GameRequest {
    }

    /** EMr : arrêter de refaire la recette. */
    record CraftRepeatStop() implements GameRequest {
    }

    /** EL : reposer les ingrédients de la dernière recette dans l'atelier. */
    record CraftReplay() implements GameRequest {
    }

    /**
     * AB caractéristique : y investir des points (10 force, 11 vitalité, 12 sagesse, 13 chance, 14 agilité,
     * 15 intelligence). Seul, le paquet monte la caractéristique d'un cran. AB caractéristique|crans (Dofus Retro)
     * la monte d'un coup jusqu'à ce nombre de crans.
     */
    record CharacteristicBoost(int characteristicId, OptionalInt times) implements GameRequest {
    }

    /** Au1 : verrouiller son expérience ; Au0 : la déverrouiller (Dofus Retro). */
    record ExperienceLock(boolean locked) implements GameRequest {
    }

    /** SB sort : monter un sort d'un niveau. */
    record SpellBoost(int spellId) implements GameRequest {
    }

    /** SM sort|case : ranger un sort dans une case de la barre. */
    record SpellMove(int spellId, int position) implements GameRequest {
    }

    /** SF sort : oublier ce sort chez un PNJ ; SF-1 : la fenêtre se ferme sans choix. */
    record SpellForgetting(OptionalInt spellId) implements GameRequest {
    }

    /** TV résultat[|cellule|direction] : le client a fini de jouer un scénario ; seul son résultat sert. */
    record ScenarioEnd(int outcome) implements GameRequest {
    }

    /** SR case : vider une case de la barre de sorts (Dofus Retro). */
    record SpellRemoval(int position) implements GameRequest {
    }

    /** Les deux listes de contacts du client. */
    enum ContactListKind {
        FRIENDS,
        ENEMIES
    }

    /** PI nom : inviter ce joueur dans son groupe. */
    record PartyInvite(String name) implements GameRequest {
    }

    /** PA : accepter l'invitation. */
    record PartyAccept() implements GameRequest {
    }

    /** PR : refuser l'invitation, ou l'annuler pour celui qui invite. */
    record PartyRefuse() implements GameRequest {
    }

    /** PV : quitter son groupe ; PV suivi d'un identifiant : exclure ce membre (chef seulement). */
    record PartyLeave(OptionalLong memberId) implements GameRequest {
    }

    /** PL identifiant : le chef laisse sa place à un membre. */
    record PartyPromotion(long memberId) implements GameRequest {
    }

    /** PF+ ou PF- identifiant : suivre un membre à la boussole, ou arrêter ; PG : le chef le demande à tout le groupe. */
    record PartyFollow(long memberId, boolean follow, boolean everyone) implements GameRequest {
    }

    /** PW : où sont les membres du groupe ? */
    record PartyLocation() implements GameRequest {
    }

    /** GA976 combat;joueur : regarder le combat d'un ami. */
    record FriendFightWatching(int fightId, long playerId) implements GameRequest {
    }

    /** GA903 combat, sans équipe : regarder un combat de la liste. */
    record FightWatching(int fightId) implements GameRequest {
    }

    /** GA034 quête : le lien au bas d'un avis de recherche. */
    record DocumentQuest(int questId) implements GameRequest {
    }

    /** dV : fermer le document. */
    record DocumentClose() implements GameRequest {
    }

    /** fL : les combats de la carte. */
    record FightList() implements GameRequest {
    }

    /** fD combat : qui se bat dans ce combat. */
    record FightDetails(int fightId) implements GameRequest {
    }

    /** fN, fP, fH : le meneur d'une équipe la ferme, la réserve à son groupe ou appelle à l'aide, ou l'inverse. */
    record TeamOptionToggle(TeamOptionKind kind) implements GameRequest {
    }

    enum TeamOptionKind {
        CLOSED,
        PARTY_ONLY,
        HELP_WANTED
    }

    /** Gf : montrer cette case à son équipe. */
    record CellPointing(int cellId) implements GameRequest {
    }

    /** Gdi : revoir la cible de ce challenge. */
    record ChallengeTargetQuery(int challengeId) implements GameRequest {
    }

    /** fS : fermer son combat aux spectateurs, ou le rouvrir. */
    record SpectatorsToggle() implements GameRequest {
    }

    /** GA903 combat;équipe : rejoindre un combat en placement. */
    record FightJoin(int fightId, long teamId) implements GameRequest {
    }

    /** Dragodindes : fiche, chevauchée, étable de l'enclos. */
    sealed interface MountRequest extends GameRequest {

        /** Rd id|date : la fiche d'une dragodinde, depuis son certificat. */
        record Description(long mountId) implements MountRequest {
        }

        /** Rn nom : renommer sa dragodinde équipée. */
        record Rename(String name) implements MountRequest {
        }

        /** Rr : monter sur sa dragodinde ou en descendre. */
        record Ride() implements MountRequest {
        }

        /** Rx pourcentage : part de son expérience de combat donnée à la dragodinde. */
        record ExperienceShare(int percent) implements MountRequest {
        }

        /** Rf : libérer sa dragodinde équipée. */
        record Free() implements MountRequest {
        }

        /**
         * Efm départ|arrivée|id : déplacement depuis l'étable ouverte. Les lieux sont ceux du client : 0 certificats
         * du sac, 1 étable, 2 enclos, 3 monture équipée.
         */
        record Move(int from, int to, long mountId) implements MountRequest {
        }

        /** Efr lieu|id|nom : renommer une dragodinde depuis l'étable ouverte. */
        record RenameIn(int place, long mountId, String name) implements MountRequest {
        }

        /** Eff lieu|id : libérer une dragodinde depuis l'étable ouverte. */
        record FreeIn(int place, long mountId) implements MountRequest {
        }

        /** Rp acteur : la fiche d'une dragodinde en liberté dans l'enclos de la carte. */
        record ParkedDescription(long actorId) implements MountRequest {
        }

        /** Rb prix : acheter pour sa guilde l'enclos de la carte, au prix affiché. */
        record ParkPurchase(long price) implements MountRequest {
        }

        /** Rs prix : le mettre en vente à ce prix ; 0 pour ne plus le vendre. */
        record ParkPriceChange(long price) implements MountRequest {
        }

        /** Rv : fermer la fenêtre de vente de l'enclos. */
        record ParkSaleClose() implements MountRequest {
        }

        /** Ro cellule : reprendre un objet d'élevage de l'enclos de sa guilde. */
        record LaidObjectRemoval(int cellId) implements MountRequest {
        }

        /** Rc : castrer sa dragodinde équipée. */
        record Castrate() implements MountRequest {
        }

        /** Efc lieu|id : castrer une dragodinde depuis l'étable ouverte. */
        record CastrateIn(int place, long mountId) implements MountRequest {
        }

        /** EfF lieu|id|nourriture|quantité : nourrir une dragodinde depuis l'étable ouverte. */
        record FeedIn(int place, long mountId, long foodId, int quantity) implements MountRequest {
        }
    }

    /** GP* : ce que ranger ses ailes d'alignement coûterait. */
    record WingsLossQuery() implements GameRequest {
    }

    /** GP+ ou GP- : déployer ou ranger ses ailes d'alignement. */
    record WingsToggle(boolean shown) implements GameRequest {
    }
}
