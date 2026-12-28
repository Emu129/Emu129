package fr.emu129.application.service.admin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiFunction;

import fr.emu129.application.port.in.admin.AdminConsoleUseCase;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.fight.SoulArena;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.world.Dungeon;
import fr.emu129.domain.world.MapPlace;

/**
 * Commandes de la console des maîtres du jeu (touche ² ou ° du client, ou « !admin » dans le tchat). Les noms
 * ne tiennent pas compte des majuscules ; les messages sont en français, ils s'affichent tels quels dans le client.
 */
public final class AdminConsoleService implements AdminConsoleUseCase {

    static final int MAX_QUANTITY = 100_000;
    /** Exemplaires d'une panoplie donnés d'un coup au plus. */
    static final int MAX_SET_COPIES = 10;

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final TeleportUseCase teleport;
    private final Gifts gifts;
    private final MapCommands mapCommands;
    private final Progressions progressions;
    private final CombatCommands combatCommands;
    private final Optional<FightService> fights;
    private final Optional<Dungeons> dungeons;
    private final Map<String, Command> commands = new LinkedHashMap<>();

    public AdminConsoleService(PresenceRegistry presence, MapRepository maps, TeleportUseCase teleport,
                               Gifts gifts, MapCommands mapCommands, Progressions progressions,
                               CombatCommands combatCommands) {
        this(presence, maps, teleport, gifts, mapCommands, progressions, combatCommands, Optional.empty());
    }

    /** @param fights combats en cours, pour la commande WIN ; vide si le serveur n'en gère pas */
    public AdminConsoleService(PresenceRegistry presence, MapRepository maps, TeleportUseCase teleport,
                               Gifts gifts, MapCommands mapCommands, Progressions progressions,
                               CombatCommands combatCommands, Optional<FightService> fights) {
        this(presence, maps, teleport, gifts, mapCommands, progressions, combatCommands, fights, Optional.empty());
    }

    /** @param dungeons donjons, pour la commande DUNGEON ; vide si le serveur n'en a pas */
    public AdminConsoleService(PresenceRegistry presence, MapRepository maps, TeleportUseCase teleport,
                               Gifts gifts, MapCommands mapCommands, Progressions progressions,
                               CombatCommands combatCommands, Optional<FightService> fights,
                               Optional<Dungeons> dungeons) {
        this(presence, maps, teleport, gifts, mapCommands, progressions, combatCommands, fights, dungeons,
                Optional.empty(), Optional.empty(), Optional.empty());
    }

    /**
     * @param playerCommands    joueurs en jeu et allure (WHO, GONAME, NAMEGO, ANNOUNCE, MORPH, DEMORPH, SIZE)
     * @param characterCommands progression (CAPITAL, SPELLPOINT, LEARNSPELL, RESTAT, SPELLRESTAT)
     * @param worldEdits        cellules de placement et sorties de la carte (FIGHTPOS, TRIGGER)
     */
    public AdminConsoleService(PresenceRegistry presence, MapRepository maps, TeleportUseCase teleport,
                               Gifts gifts, MapCommands mapCommands, Progressions progressions,
                               CombatCommands combatCommands, Optional<FightService> fights,
                               Optional<Dungeons> dungeons, Optional<PlayerCommands> playerCommands,
                               Optional<CharacterCommands> characterCommands,
                               Optional<WorldEditCommands> worldEdits) {
        this(presence, maps, teleport, gifts, mapCommands, progressions, combatCommands, fights, dungeons,
                playerCommands, characterCommands, worldEdits, Optional.empty());
    }

    /** @param identityCommands titres et nom des personnages (TITLE, TITLES, RENAME) */
    public AdminConsoleService(PresenceRegistry presence, MapRepository maps, TeleportUseCase teleport,
                               Gifts gifts, MapCommands mapCommands, Progressions progressions,
                               CombatCommands combatCommands, Optional<FightService> fights,
                               Optional<Dungeons> dungeons, Optional<PlayerCommands> playerCommands,
                               Optional<CharacterCommands> characterCommands,
                               Optional<WorldEditCommands> worldEdits,
                               Optional<IdentityCommands> identityCommands) {
        this(presence, maps, teleport, gifts, mapCommands, progressions, combatCommands, fights, dungeons,
                playerCommands, characterCommands, worldEdits, identityCommands, Optional.empty());
    }

    /** @param mountCommands dragodinde équipée (DDLEVEL, DDCHAMELEON) */
    public AdminConsoleService(PresenceRegistry presence, MapRepository maps, TeleportUseCase teleport,
                               Gifts gifts, MapCommands mapCommands, Progressions progressions,
                               CombatCommands combatCommands, Optional<FightService> fights,
                               Optional<Dungeons> dungeons, Optional<PlayerCommands> playerCommands,
                               Optional<CharacterCommands> characterCommands,
                               Optional<WorldEditCommands> worldEdits,
                               Optional<IdentityCommands> identityCommands,
                               Optional<MountCommands> mountCommands) {
        this(presence, maps, teleport, gifts, mapCommands, progressions, combatCommands, fights, dungeons,
                playerCommands, characterCommands, worldEdits, identityCommands, mountCommands, Optional.empty());
    }

    /** @param jobCommands métiers des personnages (JOB, JOBUP, JOBXP, UNJOB, JOBS) */
    public AdminConsoleService(PresenceRegistry presence, MapRepository maps, TeleportUseCase teleport,
                               Gifts gifts, MapCommands mapCommands, Progressions progressions,
                               CombatCommands combatCommands, Optional<FightService> fights,
                               Optional<Dungeons> dungeons, Optional<PlayerCommands> playerCommands,
                               Optional<CharacterCommands> characterCommands,
                               Optional<WorldEditCommands> worldEdits,
                               Optional<IdentityCommands> identityCommands,
                               Optional<MountCommands> mountCommands, Optional<JobCommands> jobCommands) {
        this(presence, maps, teleport, gifts, mapCommands, progressions, combatCommands, fights, dungeons,
                playerCommands, characterCommands, worldEdits, identityCommands, mountCommands, jobCommands,
                Optional.empty());
    }

    /** @param questCommands quêtes des personnages (QUESTS, QUEST, UNQUEST) */
    public AdminConsoleService(PresenceRegistry presence, MapRepository maps, TeleportUseCase teleport,
                               Gifts gifts, MapCommands mapCommands, Progressions progressions,
                               CombatCommands combatCommands, Optional<FightService> fights,
                               Optional<Dungeons> dungeons, Optional<PlayerCommands> playerCommands,
                               Optional<CharacterCommands> characterCommands,
                               Optional<WorldEditCommands> worldEdits,
                               Optional<IdentityCommands> identityCommands,
                               Optional<MountCommands> mountCommands, Optional<JobCommands> jobCommands,
                               Optional<QuestCommands> questCommands) {
        this(presence, maps, teleport, gifts, mapCommands, progressions, combatCommands, fights, dungeons,
                playerCommands, characterCommands, worldEdits, identityCommands, mountCommands, jobCommands,
                questCommands, Optional.empty());
    }

    /** @param forgeCommands forgemagie réussie à coup sûr sur un objet porté (FM) */
    public AdminConsoleService(PresenceRegistry presence, MapRepository maps, TeleportUseCase teleport,
                               Gifts gifts, MapCommands mapCommands, Progressions progressions,
                               CombatCommands combatCommands, Optional<FightService> fights,
                               Optional<Dungeons> dungeons, Optional<PlayerCommands> playerCommands,
                               Optional<CharacterCommands> characterCommands,
                               Optional<WorldEditCommands> worldEdits,
                               Optional<IdentityCommands> identityCommands,
                               Optional<MountCommands> mountCommands, Optional<JobCommands> jobCommands,
                               Optional<QuestCommands> questCommands, Optional<ForgeCommands> forgeCommands) {
        this(presence, maps, teleport, gifts, mapCommands, progressions, combatCommands, fights, dungeons,
                playerCommands, characterCommands, worldEdits, identityCommands, mountCommands, jobCommands,
                questCommands, forgeCommands, Optional.empty());
    }

    /** @param allegianceCommands camp, honneur et déshonneur (ALIGN, HONOUR, DISGRACE…) */
    public AdminConsoleService(PresenceRegistry presence, MapRepository maps, TeleportUseCase teleport,
                               Gifts gifts, MapCommands mapCommands, Progressions progressions,
                               CombatCommands combatCommands, Optional<FightService> fights,
                               Optional<Dungeons> dungeons, Optional<PlayerCommands> playerCommands,
                               Optional<CharacterCommands> characterCommands,
                               Optional<WorldEditCommands> worldEdits,
                               Optional<IdentityCommands> identityCommands,
                               Optional<MountCommands> mountCommands, Optional<JobCommands> jobCommands,
                               Optional<QuestCommands> questCommands, Optional<ForgeCommands> forgeCommands,
                               Optional<AllegianceCommands> allegianceCommands) {
        this.dungeons = Objects.requireNonNull(dungeons, "dungeons");
        this.fights = Objects.requireNonNull(fights, "fights");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.mapCommands = Objects.requireNonNull(mapCommands, "mapCommands");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.combatCommands = Objects.requireNonNull(combatCommands, "combatCommands");
        register(new Command("HELP", "HELP", "liste des commandes", (admin, arguments) -> help()), "?");
        register(new Command("WHERE", "WHERE", "carte et cellule où tu te trouves", (admin, arguments) -> where(admin)),
                "INFOS", "POS");
        register(new Command("TELEPORT", "TELEPORT <carte> [cellule]", "aller sur une carte par son numéro",
                this::teleportToMap), "TP");
        register(new Command("TPPOS", "TPPOS <x> <y> [zone]",
                "aller sur une carte par ses coordonnées (zone : Incarnam, Amakna, Astrub…)",
                this::teleportToCoordinates), "GOTO");
        register(new Command("ITEM", "ITEM <numéro> [quantité] [MAX] [personnage]",
                "donner un objet par son numéro (à toi par défaut), rangé dans le sac (MAX : jet parfait)",
                this::giveItem), "OBJET");
        register(new Command("ITEMSET", "ITEMSET <numéro|nom> [MAX] [personnage]",
                "donner tous les objets d'une panoplie, ou chercher une panoplie par son nom", this::giveItemSet),
                "PANOPLIE");
        register(new Command("ITEMSETOF", "ITEMSETOF <objet> [exemplaires] [MAX] [personnage]",
                "donner la panoplie dont fait partie un objet (panel : choix de l'objet dans la liste du client)",
                this::giveItemSetOf));
        register(new Command("KAMAS", "KAMAS <montant> [personnage]", "donner des kamas (à toi par défaut)",
                this::giveKamas));
        register(new Command("LEVEL", "LEVEL <niveau> [personnage]",
                "passer un personnage (toi par défaut) à un niveau ; en baissant, son équipement est retiré, "
                        + "ses caractéristiques et ses sorts repartent de zéro", this::changeLevel), "NIVEAU", "LVL");
        register(new Command("LIFE", "LIFE <points|MAX> [personnage]",
                "fixer la vie actuelle d'un personnage (toi par défaut), pour essayer la régénération ou le pain",
                combatCommands::life), "VIE");
        register(new Command("ENERGY", "ENERGY <points|MAX> [personnage]",
                "fixer l'énergie d'un personnage (toi par défaut) ; à 0 il meurt, au-dessus il revient à la vie",
                combatCommands::energy), "ENERGIE");
        register(new Command("SPELL", "SPELL <sort> [niveau]",
                "coût, portée, taux et effets d'un niveau de sort (1 par défaut), ex. SPELL 141 6",
                combatCommands::spell), "SORT");
        register(new Command("MOBINFO", "MOBINFO <monstre> [grade]",
                "grades d'un monstre (vie, PA, PM, XP), ou le détail d'un grade : caractéristiques, résistances, sorts",
                combatCommands::monster));
        register(new Command("MOBSPAWN", "MOBSPAWN <monstre>[:niveau] …",
                "poser sur ta cellule un groupe temporaire (jamais réapparu), ex. MOBSPAWN 31 31:4 34",
                mapCommands::spawnGroup), "SPAWNMOB");
        register(new Command("MOBRELOAD", "MOBRELOAD", "replacer les monstres et PNJ de la carte d'après la base",
                mapCommands::reload), "RELOADMOBS");
        register(new Command("MOBRULES", "MOBRULES [groupes taille]",
                "voir ou changer le nombre de groupes et leur taille maximale sur la carte", mapCommands::rules),
                "MOBPROPS");
        register(new Command("MOBPOOL", "MOBPOOL [ADD|DEL <monstre> [niveau]]",
                "voir, ajouter ou retirer les monstres possibles sur la carte", mapCommands::pool));
        register(new Command("NPCADD", "NPCADD <pnj> [orientation]", "poser un PNJ sur ta cellule (enregistré)",
                mapCommands::addNpc), "ADDNPC");
        register(new Command("NPCDEL", "NPCDEL [cellule]", "retirer le PNJ sur ou à côté de toi (enregistré)",
                mapCommands::removeNpc), "DELNPC");
        register(new Command("WIN", "WIN", "gagner tout de suite ton combat en cours : tous les monstres tombent",
                this::winFight), "GAGNER");
        register(new Command("DUNGEON", "DUNGEON [numéro|nom]",
                "lister les donjons, ou entrer dans la première salle de l'un d'eux, ex. DUNGEON bouftou",
                this::dungeon), "DONJON");
        playerCommands.ifPresent(this::registerPlayerCommands);
        characterCommands.ifPresent(this::registerCharacterCommands);
        worldEdits.ifPresent(this::registerWorldEdits);
        identityCommands.ifPresent(this::registerIdentityCommands);
        mountCommands.ifPresent(this::registerMountCommands);
        jobCommands.ifPresent(this::registerJobCommands);
        questCommands.ifPresent(this::registerQuestCommands);
        forgeCommands.ifPresent(this::registerForgeCommands);
        allegianceCommands.ifPresent(this::registerAllegianceCommands);
    }

    private void registerAllegianceCommands(AllegianceCommands camps) {
        register(new Command("ALIGN", "ALIGN <camp|INFO> [personnage]",
                "faire rejoindre un camp (0 neutre, 1 Bonta, 2 Brâkmar, 3 mercenaire), où il repart de zéro ; INFO : "
                        + "voir son camp, son grade et son honneur",
                camps::align), "ALIGNEMENT");
        register(new Command("GRADE", "GRADE <1 à 10|UP|DOWN> [personnage]",
                "changer le grade d'un personnage aligné (UP : un de plus, DOWN : un de moins)", camps::grade));
        register(new Command("HONOUR", "HONOUR <points> [personnage]",
                "fixer l'honneur d'un personnage aligné (0 à 18000), donc son grade", camps::honour), "HONNEUR");
        register(new Command("DISGRACE", "DISGRACE <points> [personnage]",
                "fixer le déshonneur d'un personnage aligné, pour essayer ses sanctions", camps::disgrace),
                "DESHONNEUR");
        register(new Command("ALIGNLEVEL", "ALIGNLEVEL <niveau> [personnage]",
                "fixer le niveau d'alignement d'un personnage aligné (0 à 100)", camps::level));
        register(new Command("SPECIALIZATION", "SPECIALIZATION <numéro> [personnage]",
                "fixer la spécialisation d'un personnage aligné, par son numéro du client (Bonta 1 à 17, "
                        + "Brâkmar 18 à 33)", camps::specialization), "SPECIALISATION");
    }

    /** Ajoute les commandes de la conquête de territoire (PRISM). */
    public void register(ConquestCommands conquest) {
        register(new Command("PRISM", ConquestCommands.SYNTAX,
                "Conquête : INFO dit à qui est la zone où tu es, GIVE la donne à un camp sans combat (son prisme "
                        + "apparaît sous tes pieds), UNPROTECT permet d'attaquer son prisme tout de suite, GATES ouvre "
                        + "la porte du village", conquest::prism), "PRISME");
    }

    /** Ajoute les commandes des traques (HUNT). */
    public void register(HuntCommands hunts) {
        register(new Command("HUNT", HuntCommands.SYNTAX,
                "Traques : INFO dit qui un personnage chasse, RESET oublie ses contrats (il peut en redemander un tout "
                        + "de suite, sur les mêmes joueurs)", hunts::hunt), "TRAQUE");
    }

    /** Ajoute les commandes des guildes (GUILD). */
    public void register(GuildCommands guilds) {
        register(new Command("GUILD", GuildCommands.SYNTAX,
                "gérer les guildes : les voir, ouvrir la création sans guildalogemme (CREATE) ou fonder d'office (NEW), "
                        + "faire entrer ou sortir, rang (1 : meneur), droits, niveau (1 à 200), nom (« _ » pour une "
                        + "espace), dispense des membres nécessaires aux percepteurs (FREE), dissolution ; toi par "
                        + "défaut, sinon [personnage] à la fin", guilds::guild), "GUILDE");
    }

    /** Ajoute la commande des pierres d'âme (SOULSTONE). */
    public void register(SoulArena souls) {
        register(new Command("SOULSTONE", "SOULSTONE <monstre>[:niveau] …",
                "recevoir une pierre d'âme pleine, comme après avoir capturé ce groupe, ex. SOULSTONE 126 61 52",
                (admin, arguments) -> mapCommands.giveSoulStone(admin, arguments, souls)), "PIERREAME");
    }

    /** Ajoute les commandes des succès (ACHIEVEMENTS, ACHIEVEMENT, UNACHIEVEMENT). */
    public void register(AchievementCommands achievements) {
        register(new Command("ACHIEVEMENTS", "ACHIEVEMENTS [personnage]",
                "les succès d'un personnage : nombre, points, récompenses à réclamer", achievements::known));
        register(new Command("ACHIEVEMENT", "ACHIEVEMENT <numéro|nom> [personnage]",
                "donner un succès par son numéro, ou chercher un succès par son nom", achievements::grant), "SUCCES");
        register(new Command("UNACHIEVEMENT", "UNACHIEVEMENT <numéro> [personnage]",
                "retirer un succès à un personnage, qui peut le refaire", achievements::forget));
    }

    /** Ajoute la commande des marchands (UNMERCHANT). */
    public void register(MerchantCommands merchants) {
        register(new Command("UNMERCHANT", "UNMERCHANT <personnage>",
                "fermer l'étal d'un personnage en mode marchand ; ses objets et ses gains l'attendent",
                merchants::close));
    }

    private void registerForgeCommands(ForgeCommands forge) {
        register(new Command("FM", "FM <emplacement> <caractéristique> <points> | FM ARME <élément> [1|25|50]",
                "forgemagie réussie à coup sûr sur un objet porté (toi par défaut, sinon [personnage] à la fin) : "
                        + "ajouter des points à une caractéristique, même au-delà du maximum, ou rendre une arme "
                        + "élémentaire", forge::forge), "FORGEMAGIE");
    }

    private void registerQuestCommands(QuestCommands quests) {
        register(new Command("QUESTS", "QUESTS [personnage]",
                "les quêtes d'un personnage : étape en cours et objectifs remplis, ou terminée", quests::known),
                "QUETES");
        register(new Command("QUEST", "QUEST <quête> [personnage]", "commencer une quête par son numéro",
                quests::start), "QUETE");
        register(new Command("QUESTNEXT", "QUESTNEXT <quête> [personnage]",
                "finir l'étape en cours d'une quête et recevoir sa récompense", quests::finishStep));
        register(new Command("UNQUEST", "UNQUEST <quête> [personnage]",
                "effacer une quête d'un personnage, qui pourra la refaire depuis le début", quests::forget));
    }

    private void registerJobCommands(JobCommands jobs) {
        register(new Command("JOB", "JOB [métier [niveau|MAX] [personnage]]",
                "liste des métiers, ou apprendre un métier (par son numéro ou son nom) à un niveau (1 par défaut), "
                        + "ou changer son niveau", jobs::job), "METIER");
        register(new Command("JOBUP", "JOBUP [niveau|MAX] [personnage]",
                "passer tous les métiers d'un personnage à un niveau (100 par défaut)", jobs::levelUpAll),
                "METIERSMAX");
        register(new Command("JOBXP", "JOBXP <métier> <expérience> [personnage]",
                "donner de l'expérience dans un métier exercé (sans le taux du serveur)", jobs::experience),
                "XPMETIER");
        register(new Command("UNJOB", "UNJOB <métier|TOUS> [personnage]", "oublier un métier, ou tous",
                jobs::forget), "OUBLIER");
        register(new Command("JOBS", "JOBS [personnage]", "les métiers d'un personnage, niveau et expérience",
                jobs::known), "METIERS");
    }

    private void registerMountCommands(MountCommands mounts) {
        register(new Command("DDGAUGE", "DDGAUGE <ENERGY|MATURITY|STAMINA|LOVE|SERENITY|TIREDNESS> <valeur> [personnage]",
                "changer une jauge de la dragodinde équipée d'un personnage (toi par défaut)", mounts::gauge));
        register(new Command("DDABILITY", "DDABILITY <1 à 9> [ON|OFF] [personnage]",
                "donner une capacité à la dragodinde équipée d'un personnage (toi par défaut), ou la retirer",
                mounts::ability));
        register(new Command("DDBIRTH", "DDBIRTH [personnage]",
                "mener à terme la gestation de la dragodinde équipée d'un personnage (toi par défaut)", mounts::birth));
        register(new Command("DDLEVEL", "DDLEVEL <niveau> [personnage]",
                "changer le niveau de la dragodinde équipée d'un personnage (toi par défaut)", mounts::level),
                "MOUNTLEVEL");
        register(new Command("DDCHAMELEON", "DDCHAMELEON [ON|OFF] [personnage]",
                "rendre caméléone la dragodinde équipée d'un personnage (toi par défaut) : elle prend ses couleurs ; "
                        + "OFF lui rend les siennes", mounts::chameleon), "CAMELEONE", "DDCAMELEON");
    }

    private void registerIdentityCommands(IdentityCommands identities) {
        register(new Command("TITLE", "TITLE [numéro[:texte] | OFF | DEL <numéro>] [personnage]",
                "liste des titres, ou donner un titre (porté aussitôt, vu au survol du personnage), ne plus en "
                        + "porter, en retirer un", identities::title), "TITRE");
        register(new Command("TITLES", "TITLES [personnage]", "les titres d'un personnage et celui qu'il porte",
                identities::ownedTitles), "TITRES");
        register(new Command("EMOTE", "EMOTE <numéro> [personnage]", "apprendre une attitude (toi par défaut)",
                identities::emote), "ATTITUDE");
        register(new Command("RENAME", "RENAME [personnage] <nouveau nom>",
                "renommer un personnage (toi par défaut), en jeu ou non, nom libre (ex. [Admin]Bou-Tal)",
                identities::rename), "RENOMMER");
    }

    private void registerPlayerCommands(PlayerCommands players) {
        register(new Command("WHO", "WHO", "les joueurs en jeu, leur niveau et leur carte", players::who), "QUI");
        register(new Command("GONAME", "GONAME <personnage>", "rejoindre un joueur en jeu sur sa carte",
                players::goToPlayer), "JOIN");
        register(new Command("NAMEGO", "NAMEGO <personnage>", "faire venir un joueur en jeu sur ta carte",
                players::bringPlayer));
        register(new Command("ANNOUNCE", "ANNOUNCE <message>", "message affiché à tous les joueurs en jeu",
                players::announce), "ANNONCE");
        register(new Command("MORPH", "MORPH <apparence> [personnage]",
                "prendre l'apparence d'un monstre ou d'un PNJ par son numéro de dessin, jusqu'à la déconnexion",
                players::morph));
        register(new Command("DEMORPH", "DEMORPH [personnage]", "retrouver son apparence et sa taille",
                players::demorph));
        register(new Command("SIZE", "SIZE <pourcentage> [personnage]",
                "changer la taille d'un personnage (100 : normale), jusqu'à la déconnexion", players::size),
                "TAILLE");
    }

    private void registerCharacterCommands(CharacterCommands characters) {
        register(new Command("CAPITAL", "CAPITAL <points> [personnage]",
                "donner (ou retirer) des points de caractéristiques", characters::characteristicPoints));
        register(new Command("SPELLPOINT", "SPELLPOINT <points> [personnage]",
                "donner (ou retirer) des points de sorts", characters::spellPoints), "SPELLPOINTS");
        register(new Command("LEARNSPELL", "LEARNSPELL <sort> [niveau] [personnage]",
                "apprendre un sort, de sa classe ou non, à un niveau (1 par défaut)", characters::learnSpell));
        register(new Command("RESTAT", "RESTAT [personnage]",
                "remettre à zéro les caractéristiques (sauf parchemins) et rendre tous les points du niveau",
                characters::resetCharacteristics));
        register(new Command("SPELLRESTAT", "SPELLRESTAT [personnage]",
                "remettre les sorts de la classe au niveau 1 et rendre tous les points de sorts du niveau",
                characters::resetSpells), "RESTATSPELL");
    }

    private void registerWorldEdits(WorldEditCommands edits) {
        register(new Command("FIGHTPOS", "FIGHTPOS [ADD <1|2> [cellule] | DEL [cellule] | CLEAR]",
                "voir ou changer les cellules de placement des combats de la carte (enregistré)",
                edits::fightPlaces));
        register(new Command("TRIGGER", "TRIGGER [ADD <carte> <cellule> | DEL [cellule]]",
                "voir les sorties de la carte (cellules qui changent de carte), en poser une sur ta cellule ou en "
                        + "retirer une (enregistré)", edits::exits));
    }

    @Override
    public ConsoleReply execute(CharacterId gameMaster, String commandLine) {
        Optional<OnlinePlayer> admin = presence.find(gameMaster);
        if (admin.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Entre en jeu avant d'utiliser la console."));
        }
        if (!admin.get().gameMaster()) {
            return ConsoleReply.of(ConsoleLine.error("Commande réservée aux maîtres du jeu."));
        }
        String[] words = commandLine.trim().split("\\s+");
        if (words[0].isEmpty()) {
            return help();
        }
        Command command = commands.get(words[0].toUpperCase(Locale.ROOT));
        if (command == null) {
            return ConsoleReply.of(ConsoleLine.error("Commande inconnue : " + words[0] + ". Tape HELP."));
        }
        return command.action().apply(admin.get(), Arrays.asList(words).subList(1, words.length));
    }

    /** Noms des commandes, sans leurs alias, dans l'ordre de HELP. */
    public List<String> commandNames() {
        return commands.values().stream().distinct().map(Command::name).toList();
    }

    /** Nom de la commande désignée par un mot tapé (nom ou alias, sans tenir compte des majuscules). */
    public Optional<String> commandName(String word) {
        return Optional.ofNullable(commands.get(word.toUpperCase(Locale.ROOT))).map(Command::name);
    }

    private void register(Command command, String... aliases) {
        commands.put(command.name(), command);
        for (String alias : aliases) {
            commands.put(alias, command);
        }
    }

    private ConsoleReply help() {
        List<ConsoleLine> lines = commands.values().stream().distinct()
                .map(command -> ConsoleLine.info(command.usage() + " : " + command.description()))
                .toList();
        return new ConsoleReply(lines, Optional.empty());
    }

    private ConsoleReply where(OnlinePlayer admin) {
        String place = maps.findPlace(admin.mapId()).map(AdminConsoleService::describe).orElse("");
        return ConsoleReply.of(ConsoleLine.info("Carte " + admin.mapId() + place + ", cellule " + admin.cellId()));
    }

    private ConsoleReply teleportToMap(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> mapId = arguments.isEmpty() ? Optional.empty() : number(arguments.get(0));
        Optional<Integer> cellId = arguments.size() < 2 ? Optional.empty() : number(arguments.get(1));
        if (mapId.isEmpty() || arguments.size() > 2 || arguments.size() == 2 && cellId.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Usage : TELEPORT <carte> [cellule]"));
        }
        return reply(teleport.teleport(admin.character().id(), mapId.get(),
                cellId.map(OptionalInt::of).orElse(OptionalInt.empty())));
    }

    private ConsoleReply teleportToCoordinates(OnlinePlayer admin, List<String> arguments) {
        // « TPPOS 0 0 incarnam » ou « TPPOS 0,0 incarnam » ; la zone peut tenir en plusieurs mots.
        List<String> values = new ArrayList<>(arguments);
        if (!values.isEmpty() && values.get(0).contains(",")) {
            values.addAll(0, Arrays.asList(values.remove(0).split(",", 2)));
        }
        Optional<Integer> x = values.size() >= 2 ? number(values.get(0)) : Optional.empty();
        Optional<Integer> y = values.size() >= 2 ? number(values.get(1)) : Optional.empty();
        if (x.isEmpty() || y.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Usage : TPPOS <x> <y> [zone]"));
        }
        Optional<String> zone = values.size() > 2
                ? Optional.of(String.join(" ", values.subList(2, values.size())))
                : Optional.empty();
        return reply(teleport.teleportToCoordinates(admin.character().id(), x.get(), y.get(), zone));
    }

    private ConsoleReply giveItem(OnlinePlayer admin, List<String> arguments) {
        List<String> words = new ArrayList<>(arguments);
        Optional<String> recipientName = recipientName(words);
        boolean perfect = !words.isEmpty() && words.getLast().equalsIgnoreCase("MAX");
        if (perfect) {
            words.removeLast();
        }
        Optional<Integer> templateId = words.isEmpty() ? Optional.empty() : number(words.getFirst());
        int quantity = words.size() < 2 ? 1 : number(words.get(1)).orElse(0);
        if (templateId.isEmpty() || words.size() > 2 || quantity < 1 || quantity > MAX_QUANTITY) {
            return ConsoleReply.of(ConsoleLine.error("Usage : ITEM <numéro> [quantité 1 à " + MAX_QUANTITY
                    + "] [MAX] [personnage]"));
        }
        Optional<PlayerCharacter> recipient = recipient(admin, recipientName);
        if (recipient.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun personnage nommé " + recipientName.orElseThrow() + "."));
        }
        return gifts.giveItem(recipient.get().id(), templateId.get(), quantity, perfect)
                .map(template -> ConsoleReply.of(ConsoleLine.success(quantity + " × " + template.name() + " ("
                        + template.id() + ")" + (perfect ? ", jet parfait" : "") + " dans le sac de "
                        + recipient.get().name().value() + ".")))
                .orElseGet(() -> ConsoleReply.of(ConsoleLine.error("Aucun objet numéro " + templateId.get() + ".")));
    }

    /** ITEMSET &lt;numéro&gt; [MAX] [personnage], ou ITEMSET &lt;nom&gt; pour chercher une panoplie. */
    private ConsoleReply giveItemSet(OnlinePlayer admin, List<String> arguments) {
        String usage = "Usage : ITEMSET <numéro> [MAX] [personnage], ou ITEMSET <nom> pour chercher";
        if (arguments.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error(usage));
        }
        Optional<Integer> setId = number(arguments.getFirst());
        if (setId.isEmpty()) {
            List<ItemSet> found = gifts.findSetsNamed(String.join(" ", arguments));
            if (found.isEmpty()) {
                return ConsoleReply.of(ConsoleLine.error("Aucune panoplie ne contient « " + String.join(" ", arguments)
                        + " »."));
            }
            return new ConsoleReply(found.stream()
                    .map(set -> ConsoleLine.info(set.id() + " : " + set.name() + " (" + set.templateIds().size()
                            + " objets)"))
                    .toList(), Optional.empty());
        }
        List<String> words = new ArrayList<>(arguments.subList(1, arguments.size()));
        Optional<String> recipientName = recipientName(words);
        boolean perfect = !words.isEmpty() && words.getLast().equalsIgnoreCase("MAX");
        if (perfect) {
            words.removeLast();
        }
        if (!words.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error(usage));
        }
        Optional<PlayerCharacter> recipient = recipient(admin, recipientName);
        if (recipient.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun personnage nommé " + recipientName.orElseThrow() + "."));
        }
        return gifts.giveSet(recipient.get().id(), setId.get(), perfect)
                .map(set -> ConsoleReply.of(ConsoleLine.success(set.name() + " (" + set.templateIds().size()
                        + " objets" + (perfect ? ", jets parfaits" : "") + ") dans le sac de "
                        + recipient.get().name().value() + ".")))
                .orElseGet(() -> ConsoleReply.of(ConsoleLine.error("Aucune panoplie numéro " + setId.get() + ".")));
    }

    /** ITEMSETOF &lt;objet&gt; [exemplaires] [MAX] [personnage] : la panoplie d'un objet choisi dans la liste. */
    private ConsoleReply giveItemSetOf(OnlinePlayer admin, List<String> arguments) {
        List<String> words = new ArrayList<>(arguments);
        Optional<String> recipientName = recipientName(words);
        boolean perfect = !words.isEmpty() && words.getLast().equalsIgnoreCase("MAX");
        if (perfect) {
            words.removeLast();
        }
        Optional<Integer> templateId = words.isEmpty() ? Optional.empty() : number(words.getFirst());
        int copies = words.size() < 2 ? 1 : number(words.get(1)).orElse(0);
        if (templateId.isEmpty() || words.size() > 2 || copies < 1 || copies > MAX_SET_COPIES) {
            return ConsoleReply.of(ConsoleLine.error("Usage : ITEMSETOF <objet> [exemplaires 1 à " + MAX_SET_COPIES
                    + "] [MAX] [personnage]"));
        }
        List<ItemSet> sets = gifts.findSetsContaining(templateId.get());
        if (sets.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("L'objet " + templateId.get()
                    + " ne fait partie d'aucune panoplie."));
        }
        Optional<PlayerCharacter> recipient = recipient(admin, recipientName);
        if (recipient.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun personnage nommé " + recipientName.orElseThrow() + "."));
        }
        ItemSet set = sets.getFirst();
        gifts.giveSet(recipient.get().id(), set, copies, perfect);
        return ConsoleReply.of(ConsoleLine.success((copies > 1 ? copies + " × " : "") + set.name() + " ("
                + set.templateIds().size() + " objets" + (perfect ? ", jets parfaits" : "") + ") dans le sac de "
                + recipient.get().name().value() + "."));
    }

    /**
     * Retire des mots le nom du personnage visé, s'il est écrit à la fin : ni un nombre ni MAX.
     *
     * @return le nom ; vide si la commande vise le maître du jeu
     */
    private static Optional<String> recipientName(List<String> words) {
        if (words.size() < 2) {
            return Optional.empty();
        }
        String last = words.getLast();
        if (last.equalsIgnoreCase("MAX") || longNumber(last).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(words.removeLast());
    }

    private Optional<PlayerCharacter> recipient(OnlinePlayer admin, Optional<String> name) {
        return name.isPresent() ? progressions.findByName(name.get()) : Optional.of(admin.character());
    }

    private ConsoleReply winFight(OnlinePlayer admin, List<String> arguments) {
        if (!arguments.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Usage : WIN"));
        }
        boolean won = fights.map(service -> service.winFight(admin.character().id())).orElse(false);
        return ConsoleReply.of(won
                ? ConsoleLine.success("Combat gagné.")
                : ConsoleLine.error("Tu n'es pas en combat."));
    }

    private ConsoleReply dungeon(OnlinePlayer admin, List<String> arguments) {
        List<Dungeon> all = dungeons.map(Dungeons::all).orElse(List.of());
        if (all.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun donjon."));
        }
        if (arguments.isEmpty()) {
            return new ConsoleReply(all.stream().map(found -> ConsoleLine.info(found.id() + " : " + found.name()
                    + " (gardien sur la carte " + found.entranceMapId() + ", première salle "
                    + found.firstRoom().mapId() + ")")).toList(), Optional.empty());
        }
        String wanted = String.join(" ", arguments);
        Optional<Integer> id = number(wanted);
        List<Dungeon> matching = all.stream()
                .filter(found -> id.map(value -> found.id() == value)
                        .orElseGet(() -> found.name().toLowerCase(Locale.ROOT)
                                .contains(wanted.toLowerCase(Locale.ROOT))))
                .toList();
        if (matching.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun donjon « " + wanted + " ». Tape DUNGEON pour la liste."));
        }
        // Un nom exact l'emporte sur ceux qui le contiennent (« Blop » et « Blop Multicolore »).
        List<Dungeon> exact = matching.stream().filter(found -> found.name().equalsIgnoreCase(wanted)).toList();
        List<Dungeon> chosen = exact.size() == 1 ? exact : matching;
        if (chosen.size() > 1) {
            return ConsoleReply.of(ConsoleLine.error("Plusieurs donjons : " + String.join(", ",
                    chosen.stream().map(found -> found.id() + " " + found.name()).toList()) + "."));
        }
        Dungeon dungeon = chosen.getFirst();
        return reply(teleport.teleport(admin.character().id(), dungeon.firstRoom().mapId(),
                OptionalInt.of(dungeon.firstRoom().cellId())));
    }

    private ConsoleReply giveKamas(OnlinePlayer admin, List<String> arguments) {
        Optional<Long> amount = arguments.isEmpty() || arguments.size() > 2
                ? Optional.empty()
                : longNumber(arguments.getFirst());
        if (amount.isEmpty() || amount.get() <= 0) {
            return ConsoleReply.of(ConsoleLine.error("Usage : KAMAS <montant> [personnage]"));
        }
        Optional<String> name = arguments.size() == 2 ? Optional.of(arguments.get(1)) : Optional.empty();
        Optional<PlayerCharacter> recipient = recipient(admin, name);
        if (recipient.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun personnage nommé " + name.orElseThrow() + "."));
        }
        gifts.giveKamas(recipient.get().id(), amount.get());
        return ConsoleReply.of(ConsoleLine.success(amount.get() + " kamas donnés à " + recipient.get().name().value()
                + "."));
    }

    private ConsoleReply changeLevel(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> level = arguments.isEmpty() || arguments.size() > 2
                ? Optional.empty()
                : number(arguments.getFirst()).filter(value -> value >= Level.MIN && value <= Level.MAX);
        if (level.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Usage : LEVEL <niveau " + Level.MIN + " à " + Level.MAX
                    + "> [personnage]"));
        }
        Optional<PlayerCharacter> target = arguments.size() == 2
                ? progressions.findByName(arguments.get(1))
                : Optional.of(admin.character());
        if (target.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun personnage nommé " + arguments.get(1) + "."));
        }
        return progressions.changeLevel(target.get().id(), new Level(level.get()))
                .map(AdminConsoleService::describe)
                .orElseGet(() -> ConsoleReply.of(ConsoleLine.error("Personnage introuvable.")));
    }

    private static ConsoleReply describe(Progressions.LevelChange change) {
        String name = change.after().name().value();
        int before = change.before().level().value();
        int after = change.after().level().value();
        if (before == after) {
            return ConsoleReply.of(ConsoleLine.info(name + " est déjà niveau " + after + "."));
        }
        StringBuilder text = new StringBuilder(name).append(" passe du niveau ").append(before)
                .append(" au niveau ").append(after);
        if (change.lowered()) {
            text.append(" : ").append(count(change.unequipped(), "objet retiré", "objets retirés"))
                    .append(", caractéristiques et sorts remis à zéro");
        } else if (!change.learned().isEmpty()) {
            text.append(" et apprend ").append(count(change.learned().size(), "sort", "sorts"));
        }
        return ConsoleReply.of(ConsoleLine.success(text.append('.').toString()));
    }

    private static String count(int amount, String singular, String plural) {
        return amount + " " + (amount > 1 ? plural : singular);
    }

    @Override
    public ConsoleReply teleportOnWorldMap(CharacterId gameMaster, int x, int y) {
        Optional<OnlinePlayer> admin = presence.find(gameMaster);
        if (admin.isEmpty() || !admin.get().gameMaster()) {
            return ConsoleReply.of(ConsoleLine.error("Commande réservée aux maîtres du jeu."));
        }
        return reply(teleport.teleportToCoordinatesInCurrentSuperArea(gameMaster, x, y));
    }

    private ConsoleReply reply(TeleportResult result) {
        return switch (result) {
            case TeleportResult.Teleported teleported -> new ConsoleReply(List.of(ConsoleLine.success(
                    "Téléporté sur la carte " + teleported.map().id()
                            + maps.findPlace(teleported.map().id()).map(AdminConsoleService::describe).orElse("")
                            + ", cellule " + teleported.cellId() + ".")),
                    Optional.of(teleported));
            case TeleportResult.AmbiguousCoordinates ambiguous -> ConsoleReply.of(ConsoleLine.error(
                    "Plusieurs zones en " + ambiguous.x() + "," + ambiguous.y() + " : "
                            + String.join(", ", ambiguous.zones()) + ". Précise-la, par exemple : TPPOS "
                            + ambiguous.x() + " " + ambiguous.y() + " " + ambiguous.zones().getFirst() + "."));
            case TeleportResult.MapNotFound notFound -> ConsoleReply.of(ConsoleLine.error(
                    "Aucune carte : " + notFound.target() + "."));
            case TeleportResult.NoWalkableCell noCell -> ConsoleReply.of(ConsoleLine.error(
                    "La carte " + noCell.mapId() + " n'a aucune cellule praticable."));
            case TeleportResult.NotInGame notInGame -> ConsoleReply.of(ConsoleLine.error("Tu n'es pas en jeu."));
        };
    }

    /** « (0,0 — Amakna, Le village) ». */
    private static String describe(MapPlace place) {
        return " (" + place.map().coordinates().x() + "," + place.map().coordinates().y() + " — " + place.label() + ")";
    }

    private static Optional<Integer> number(String text) {
        try {
            return Optional.of(Integer.parseInt(text));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private static Optional<Long> longNumber(String text) {
        try {
            return Optional.of(Long.parseLong(text));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private record Command(String name, String usage, String description,
                           BiFunction<OnlinePlayer, List<String>, ConsoleReply> action) {
    }
}
