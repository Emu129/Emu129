package fr.emu129.bootstrap.config;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import fr.emu129.application.port.in.shop.CharacterService;
import fr.emu129.domain.calendar.EventSchedule;
import fr.emu129.application.service.shop.CosmeticSales;
import fr.emu129.domain.account.ogrine.OgrineWheel;
import fr.emu129.domain.account.ogrine.VipPlan;
import fr.emu129.network.transport.TcpServerSettings;
import fr.emu129.network.transport.TrustedRelays;

/**
 * Tous les réglages de l'émulateur (préfixe {@code emu}), validés au démarrage.
 *
 * @param role       ce que ce processus tient : tout, la connexion ou le jeu
 * @param launchPlan fichier où la mise à jour des bases écrit au lanceur les identifiants des serveurs à démarrer
 */
@Validated
@ConfigurationProperties(prefix = "emu")
public record EmuProperties(
        @NotNull @DefaultValue("all") ServerRole role,
        @NotNull @DefaultValue("") String launchPlan,
        @Valid @DefaultValue Network network,
        @Valid @DefaultValue Login login,
        @Valid @DefaultValue Game game,
        @Valid @DefaultValue Characters characters,
        @Valid @DefaultValue DefaultAccount defaultAccount,
        @Valid @DefaultValue Lang lang,
        @Valid @DefaultValue Server server,
        @Valid @DefaultValue Client client,
        @Valid @DefaultValue World world,
        @Valid @DefaultValue Jobs jobs,
        @Valid @DefaultValue Fights fights,
        @Valid @DefaultValue Drops drops,
        @Valid @DefaultValue Guilds guilds,
        @Valid @DefaultValue Archmonsters archmonsters,
        @Valid @DefaultValue Zaaps zaaps,
        @Valid @DefaultValue Vip vip,
        @Valid @DefaultValue Ogrines ogrines,
        @Valid @DefaultValue DutyFree dutyFree,
        @Valid @DefaultValue Events events,
        @Valid @DefaultValue Plugins plugins,
        @Valid @DefaultValue Community community,
        @Valid @DefaultValue Web web,
        @Valid @DefaultValue Bots bots) {

    private static final String MONTH_DAY = "^(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01])$";
    private static final String SCHEMA = "[a-z_][a-z0-9_]{0,62}";
    private static final String IPV4 = "^\\d{1,3}(\\.\\d{1,3}){3}$";

    /**
     * Les serveurs de jeu qui se servent des bases que ce processus met à jour. Celui qui tient tout ne met à jour que
     * les siennes.
     */
    List<GameAddress> gameServersToStop() {
        return role == ServerRole.MIGRATION ? login.gameAddresses() : List.of();
    }

    /**
     * @param bindAddress   adresse d'écoute des serveurs (127.0.0.1 = ce PC uniquement)
     * @param publicAddress adresse IPv4 annoncée au client pour rejoindre le serveur de jeu
     * @param loginTokenTimeToLive durée de validité du jeton qui connecte le jeu navigateur avec la session du site
     *                             (le client charge le jeu avant de l'envoyer)
     * @param linkSecret mot de passe entre le serveur de connexion et un serveur de jeu d'un autre processus
     * @param trustedRelays adresses ou réseaux (10.0.1.0/24) des clients web : eux seuls peuvent annoncer l'adresse du
     *                      joueur pour qui ils se connectent
     */
    public record Network(
            @NotBlank @DefaultValue("127.0.0.1") String bindAddress,
            @Pattern(regexp = IPV4) @DefaultValue("127.0.0.1") String publicAddress,
            @Min(256) @DefaultValue("8192") int maxFrameLength,
            @NotNull @DefaultValue("30m") Duration idleTimeout,
            @NotNull @DefaultValue("1m") Duration ticketTimeToLive,
            @NotNull @DefaultValue("5m") Duration loginTokenTimeToLive,
            @NotNull @DefaultValue("") String linkSecret,
            @NotNull @DefaultValue List<String> trustedRelays) {

        public TcpServerSettings listener(String name, int port) {
            return new TcpServerSettings(name, bindAddress, port, maxFrameLength, idleTimeout,
                    TrustedRelays.of(trustedRelays));
        }
    }

    /**
     * @param requiredClientVersion plus ancienne version d'Alaxar admise (1.2.0) ; vide : tous les clients. À relever
     *                      seulement quand les clients plus anciens ne marchent plus
     * @param gameAddresses serveurs de jeu des autres processus ou conteneurs, dans l'ordre où ils sont annoncés ;
     *                      aucun : le jeu est dans ce processus
     * @param database      base des comptes, quand elle n'est pas la sauvegarde de ce serveur de jeu
     */
    public record Login(
            @Min(0) @Max(65535) @DefaultValue("450") int port,
            @NotBlank @DefaultValue("1.29.1") String clientVersion,
            @NotNull @DefaultValue("") String requiredClientVersion,
            @Min(1) @DefaultValue("4007") int serverId,
            @Min(0) @DefaultValue("31536000000") long subscriptionMillis,
            @DefaultValue("true") boolean encryptedAddress,
            @NotNull @DefaultValue List<GameAddress> gameAddresses,
            @Valid @DefaultValue LoginDatabase database) {
    }

    /**
     * Base commune à tous les serveurs de jeu : comptes, connexions mémorisées, écran de connexion.
     *
     * @param url    vide : la base de la sauvegarde (spring.datasource)
     * @param schema leur schéma, sur PostgreSQL
     */
    public record LoginDatabase(
            @NotNull @DefaultValue("") String url,
            @NotNull @DefaultValue("") String username,
            @NotNull @DefaultValue("") String password,
            @Pattern(regexp = SCHEMA) @DefaultValue("common") String schema) {
    }

    /**
     * @param linkPort       port ouvert à un serveur de connexion d'un autre processus ; 0 : aucun
     * @param linkAddress    interface où ce port écoute : la locale, sauf quand la connexion est dans un autre conteneur
     * @param welcomeMessage message affiché à chaque entrée en jeu ; vide pour aucun
     * @param welcomeColor   couleur du message, RGB hexadécimal sans #
     */
    public record Game(
            @Min(0) @Max(65535) @DefaultValue("5555") int port,
            @Min(0) @Max(65535) @DefaultValue("0") int linkPort,
            @NotBlank @DefaultValue("127.0.0.1") String linkAddress,
            @NotNull @DefaultValue("") String welcomeMessage,
            @Pattern(regexp = "^[0-9a-fA-F]{6}$") @DefaultValue("000000") String welcomeColor) {
    }

    /**
     * Position, niveau et kamas de départ des nouveaux personnages.
     *
     * @param spellPointsPerLevel points de sorts gagnés à chaque niveau (1 : comme en 1.29, 0 : aucun)
     * @param startMapId  carte de départ commune à toutes les classes ; 0 : chacune à sa statue d'Incarnam
     * @param startCellId cellule de départ sur cette carte
     * @param incarnamMapId  carte où les statues de classe envoient ; 0 : à la statue de leur classe
     * @param incarnamCellId cellule d'arrivée sur cette carte
     */
    public record Characters(
            @Min(1) @Max(20) @DefaultValue("5") int maxPerAccount,
            @Min(0) @DefaultValue("0") int startMapId,
            @Min(0) @DefaultValue("0") int startCellId,
            @Min(1) @Max(200) @DefaultValue("1") int startLevel,
            @Min(0) @DefaultValue("0") long startKamas,
            @Min(0) @DefaultValue("1") int spellPointsPerLevel,
            @Min(0) @DefaultValue("0") int incarnamMapId,
            @Min(0) @DefaultValue("0") int incarnamCellId) {
    }

    /** Compte créé au premier lancement, quand la base ne contient encore aucun compte. */
    public record DefaultAccount(
            @NotBlank @DefaultValue("admin") String username,
            @NotBlank @DefaultValue("admin") String password,
            @NotBlank @DefaultValue("Admin") String nickname,
            @DefaultValue("What is the answer?") String secretQuestion,
            @DefaultValue("admin") String secretAnswer,
            @Min(0) @DefaultValue("1") int gameMasterLevel) {
    }

    /** Dossier qui contient lang/versions_fr.txt, servi au client sous http://.../dofus/. */
    public record Lang(@NotBlank @DefaultValue("../lang") String directory) {
    }

    /**
     * Ce que le client affiche du serveur dans la liste des serveurs.
     *
     * @param name        nom affiché à la place de celui d'Ankama
     * @param description texte affiché au survol
     * @param image       illustration : numéro d'une illustration du client (clips/artworks/servers/&lt;n&gt;.swf)
     *                    ou chemin d'un fichier .swf ; vide pour garder celle du client
     * @param newsFeed    adresse d'un flux RSS (celui du site, par exemple https://dofus.rawz06.fr/news.xml) dont
     *                    les news remplacent celles de la table login_news sur l'écran de connexion ; vide pour
     *                    garder la base
     * @param website     adresse du site du serveur, sans « / » final : les liens du client (compte, aide,
     *                    téléchargement…) y mènent
     */
    public record Server(
            @NotBlank @DefaultValue("Emu 1.29") String name,
            @NotNull @DefaultValue("Serveur local.") String description,
            @NotNull @DefaultValue("") String image,
            @NotNull @Pattern(regexp = "^(https?://\\S+)?$") @DefaultValue("") String newsFeed,
            @NotNull @Pattern(regexp = "^https?://[^\\s\"'<>\\\\]*[^\\s\"'<>\\\\/]$")
            @DefaultValue("https://dofus.rawz06.fr") String website) {
    }

    /**
     * @param directory dossier du client Dofus (celui qui contient Dofus.exe) ; vide si inconnu
     */
    public record Client(@NotNull @DefaultValue("") String directory) {
    }

    /**
     * Base monde (contenu du jeu, rempli par ses migrations), séparée de la sauvegarde des joueurs.
     *
     * @param clientMaps dossier data/maps du client : la base est alignée sur ses cartes à chaque
     *                   lancement (vide pour ne rien vérifier)
     * @param database   connexion à la base monde
     */
    public record World(
            @NotNull @DefaultValue("") String clientMaps,
            @Valid @DefaultValue Database database) {
    }

    public record Database(
            @NotBlank @DefaultValue("jdbc:sqlite:./data/world.db") String url,
            @NotNull @DefaultValue("") String username,
            @NotNull @DefaultValue("") String password) {
    }

    /**
     * Métiers.
     *
     * @param experienceRate multiplicateur de l'expérience de métier gagnée (1 : celle de la 1.29, 2 : double…)
     * @param forgemagicRate multiplicateur des chances de réussite des runes de forgemagie (1 : celles d'iCore)
     * @param crushingRate multiplicateur des runes rendues par le concasseur (1 : un serveur classique)
     * @param protectorChance chances sur cent qu'une récolte réveille un protecteur de ressources (0 : jamais)
     */
    public record Jobs(@DecimalMin("0") @DefaultValue("1") double experienceRate,
                       @DecimalMin("0.01") @DefaultValue("1") double forgemagicRate,
                       @DecimalMin("0") @DefaultValue("1") double crushingRate,
                       @DecimalMin("0") @DecimalMax("100") @DefaultValue("1") double protectorChance) {
    }

    /**
     * Combats gagnés contre des monstres (1 : comme en 1.29, 2 : double…).
     *
     * @param experienceRate multiplicateur de l'expérience
     * @param kamasRate      multiplicateur des kamas
     * @param dropRate       multiplicateur de la chance de chaque objet
     */
    public record Fights(@DecimalMin("0") @DefaultValue("1") double experienceRate,
                         @DecimalMin("0") @DefaultValue("1") double kamasRate,
                         @DecimalMin("0") @DefaultValue("1") double dropRate) {
    }

    /**
     * Butin des monstres.
     *
     * @param allItems vrai pour ajouter tous les équipements au butin des monstres de leur niveau, comme sur Temporis
     *                 (combats et encyclopédies) ; faux pour le butin de la 1.29
     */
    public record Drops(@DefaultValue("false") boolean allItems) {
    }

    /**
     * Guildes.
     *
     * @param minMembers membres qu'il faut pour que le client affiche toute la guilde et qu'elle ait des percepteurs
     *                   (10 en 1.29 ; 1 pour n'en demander aucun de plus que son meneur)
     */
    public record Guilds(@Min(1) @Max(40) @DefaultValue("10") int minMembers) {
    }

    /**
     * Archimonstres. Leurs vraies valeurs n'ont jamais été publiées.
     *
     * @param chance       chance en pour cent, pour chaque groupe qui apparaît hors donjon, d'en compter un
     * @param respawnDelay temps avant qu'un archimonstre vaincu puisse revenir dans sa sous-zone
     */
    public record Archmonsters(@DecimalMin("0") @DecimalMax("100") @DefaultValue("2") double chance,
                               @NotNull @DefaultValue("2h") Duration respawnDelay) {
    }

    /** Événements de l'année, chacun à ses dates. */
    public record Events(@Valid @DefaultValue Halloween halloween, @Valid @DefaultValue Christmas christmas,
                         @Valid @DefaultValue Grozilla grozilla, @Valid @DefaultValue Valentine valentine) {
    }

    /**
     * L'Halouine. Le jeu officiel change un peu ses dates chaque année.
     *
     * @param mode auto : à ses dates ; on : tout le temps ; off : jamais
     * @param from premier jour (mois-jour)
     * @param to   dernier jour (mois-jour)
     */
    public record Halloween(@NotNull @DefaultValue("auto") EventSchedule.Mode mode,
                            @NotNull @Pattern(regexp = MONTH_DAY) @DefaultValue("10-20") String from,
                            @NotNull @Pattern(regexp = MONTH_DAY) @DefaultValue("11-03") String to) {
    }

    /**
     * Nowel : l'île d'Hector, les missions de Félix et le Minotoboule. La saison passe le nouvel an.
     *
     * @param mode auto : à ses dates ; on : tout le temps ; off : jamais
     * @param from premier jour (mois-jour)
     * @param to   dernier jour (mois-jour)
     */
    public record Christmas(@NotNull @DefaultValue("auto") EventSchedule.Mode mode,
                            @NotNull @Pattern(regexp = MONTH_DAY) @DefaultValue("12-01") String from,
                            @NotNull @Pattern(regexp = MONTH_DAY) @DefaultValue("01-06") String to) {
    }

    /**
     * Grozilla et Grasmera : les Krokilles de la presqu'île des Dragoeufs et le réveil des deux dragons.
     *
     * @param mode auto : à ses dates ; on : tout le temps ; off : jamais
     * @param from premier jour (mois-jour)
     * @param to   dernier jour (mois-jour)
     */
    public record Grozilla(@NotNull @DefaultValue("auto") EventSchedule.Mode mode,
                           @NotNull @Pattern(regexp = MONTH_DAY) @DefaultValue("08-01") String from,
                           @NotNull @Pattern(regexp = MONTH_DAY) @DefaultValue("08-31") String to) {
    }

    /**
     * La Sain Ballotin : Ballotin le Bouftou et sa rosissure. Ses dates sont celles du jeu officiel en 2025.
     *
     * @param mode auto : à ses dates ; on : tout le temps ; off : jamais
     * @param from premier jour (mois-jour)
     * @param to   dernier jour (mois-jour)
     */
    public record Valentine(@NotNull @DefaultValue("auto") EventSchedule.Mode mode,
                            @NotNull @Pattern(regexp = MONTH_DAY) @DefaultValue("02-14") String from,
                            @NotNull @Pattern(regexp = MONTH_DAY) @DefaultValue("02-21") String to) {
    }

    /**
     * Zaaps.
     *
     * @param kamasPerMap    prix du trajet pour chaque carte de distance à vol d'oiseau (0 : gratuit)
     * @param knownFromStart vrai pour que chacun connaisse tous les zaaps sans les avoir découverts
     */
    public record Zaaps(@Min(0) @DefaultValue("10") int kamasPerMap,
                        @DefaultValue("false") boolean knownFromStart) {
    }

    /**
     * Ce que les VIP ouvrent depuis n'importe où.
     *
     * @param bankAnywhere leur banque, au même prix que chez le banquier
     * @param zaapAnywhere la liste des zaaps, au même prix que devant un zaap
     */
    public record Vip(@DefaultValue("true") boolean bankAnywhere, @DefaultValue("true") boolean zaapAnywhere) {
    }

    /**
     * Les ogrines, monnaie des comptes.
     *
     * @param vip   prix de chaque durée d'abonnement VIP
     * @param wheel lots de la roue du site ; le serveur refuse de démarrer si leurs chances ne font pas 100
     * @param services prix des services sur un personnage
     * @param cosmetics vendeurs d'objets d'apparat payés en ogrines
     */
    public record Ogrines(@Valid @DefaultValue VipPrices vip, OgrineWheel wheel,
                          @Valid @DefaultValue ServicePrices services,
                          @Valid @DefaultValue Cosmetics cosmetics) {

        private static final OgrineWheel DEFAULT_WHEEL = new OgrineWheel(List.of(new OgrineWheel.Prize(10, 40),
                new OgrineWheel.Prize(20, 30), new OgrineWheel.Prize(50, 17), new OgrineWheel.Prize(100, 9),
                new OgrineWheel.Prize(300, 3), new OgrineWheel.Prize(1000, 1)));

        public Ogrines {
            wheel = wheel == null ? DEFAULT_WHEEL : wheel;
        }
    }

    /**
     * @param sellers modèles des PNJ qui vendent en ogrines ; les autres vendent en kamas
     * @param simple  prix d'un objet simple
     * @param sought  prix d'un objet recherché
     * @param rarest  prix des plus rares
     * @param perItem prix propre à un objet, par numéro de modèle
     */
    public record Cosmetics(@NotNull @DefaultValue({"2012", "2013", "2014", "2015", "2016", "2017"}) Set<Integer> sellers,
                            @Min(1) @DefaultValue("200") int simple, @Min(1) @DefaultValue("500") int sought,
                            @Min(1) @DefaultValue("1500") int rarest,
                            @NotNull @DefaultValue Map<Integer, Integer> perItem) {

        public CosmeticSales.Prices prices() {
            return new CosmeticSales.Prices(simple, sought, rarest, perItem);
        }
    }

    /**
     * Prix en ogrines ; 0 retire le service de la boutique.
     *
     * @param slot      un emplacement de personnage en plus
     * @param mostSlots emplacements qu'un compte peut acheter sur ce serveur
     * @param guildName un nouveau nom de guilde
     * @param breed     une autre classe
     * @param restore   le retour d'un personnage supprimé
     * @param restorableDays temps pendant lequel un personnage supprimé peut revenir
     * @param transfer  le don d'un personnage à un autre compte, payé par celui qui le donne
     */
    public record ServicePrices(@Min(0) @DefaultValue("500") long name, @Min(0) @DefaultValue("500") long gender,
                                @Min(0) @DefaultValue("300") long colors,
                                @Min(0) @DefaultValue("1000") long newLife,
                                @Min(0) @DefaultValue("1000") long slot,
                                @Min(0) @Max(15) @DefaultValue("5") int mostSlots,
                                @Min(0) @DefaultValue("1000") long guildName,
                                @Min(0) @DefaultValue("2000") long breed,
                                @Min(0) @DefaultValue("500") long restore,
                                @Min(1) @Max(365) @DefaultValue("30") int restorableDays,
                                @Min(0) @DefaultValue("1500") long transfer) {

        public Map<CharacterService, Long> byService() {
            return Map.of(CharacterService.NAME, name, CharacterService.GENDER, gender,
                    CharacterService.COLORS, colors, CharacterService.NEW_LIFE, newLife, CharacterService.BREED, breed);
        }
    }

    /** Prix en ogrines ; 0 retire la durée de la boutique. */
    public record VipPrices(@Min(0) @DefaultValue("300") long week, @Min(0) @DefaultValue("1000") long month,
                            @Min(0) @DefaultValue("2700") long quarter, @Min(0) @DefaultValue("5000") long halfYear,
                            @Min(0) @DefaultValue("9000") long year) {

        public Map<VipPlan, Long> byPlan() {
            return Map.of(VipPlan.WEEK, week, VipPlan.MONTH, month, VipPlan.QUARTER, quarter,
                    VipPlan.HALF_YEAR, halfYear, VipPlan.YEAR, year);
        }
    }

    /**
     * Le Duty Free, la zone des vendeurs où mène « !shop ».
     *
     * @param enabled faux pour le fermer : « !shop » n'y mène plus, et qui s'y trouvait revient à son point de sauvegarde
     */
    public record DutyFree(@DefaultValue("true") boolean enabled) {
    }

    /** Plugins à installer, et leurs réglages : settings.&lt;id&gt;.&lt;clé&gt;. */
    public record Plugins(
            @NotNull @DefaultValue List<String> enabled,
            @NotNull @DefaultValue Map<String, Map<String, String>> settings) {
    }

    /**
     * Les joueurs vus par le site : classements, pages des personnages et des guildes.
     *
     * @param showGameMasters faux pour que les personnages des maîtres du jeu n'y soient nulle part
     */
    public record Community(@DefaultValue("true") boolean showGameMasters) {
    }

    /** Les bots se règlent sur le site ; ici, seulement ce qu'il faut garder secret. */
    public record Bots(@Valid @DefaultValue Jira jira) {
    }

    /**
     * Où les bots ouvrent un ticket quand ils trouvent un bug. Sans jeton, ils n'en ouvrent pas.
     *
     * @param url     site Jira, sans / final : https://exemple.atlassian.net
     * @param email   compte Atlassian qui ouvre les tickets
     * @param token   jeton d'API de ce compte (id.atlassian.com, Sécurité, Jetons d'API)
     * @param project clé du projet
     */
    public record Jira(
            @NotNull @Pattern(regexp = "^(https?://\\S*[^/\\s])?$") @DefaultValue("") String url,
            @NotNull @DefaultValue("") String email,
            @NotNull @DefaultValue("") String token,
            @NotNull @Pattern(regexp = "^[A-Z][A-Z0-9_]*$") @DefaultValue("EMU129") String project) {

        @Override
        public String toString() {
            return "Jira[url=" + url + ", project=" + project + ", token=***]";
        }
    }

    /** Le site : connexion par un fournisseur d'identité (Authelia) en plus des identifiants du jeu. */
    public record Web(@Valid @DefaultValue Oidc oidc) {
    }

    /**
     * Connexion au site en OpenID Connect (Authelia, Keycloak…), désactivée par défaut. Le joueur connecté ainsi a
     * une session du site comme les autres : la page /play le fait entrer en jeu sans mot de passe.
     *
     * @param enabled        vrai pour proposer le bouton sur la page Mon compte
     * @param issuer         adresse du fournisseur, par exemple https://auth.exemple.fr (sa découverte est lue sur
     *                       /.well-known/openid-configuration)
     * @param clientId       identifiant du client déclaré chez le fournisseur
     * @param clientSecret   secret de ce client (envoyé en client_secret_basic)
     * @param redirectUri    adresse de retour déclarée chez le fournisseur : https://&lt;site&gt;/api/oidc/callback
     * @param scopes         portées demandées
     * @param usernameClaim  information qui donne le nom du compte du jeu (preferred_username pour Authelia)
     * @param allowedGroup   si non vide, seuls les membres de ce groupe (information groups) peuvent se connecter
     * @param createAccounts vrai pour créer le compte du jeu s'il n'existe pas encore (pseudo = nom du compte)
     * @param buttonLabel    texte du bouton sur le site
     */
    public record Oidc(
            @DefaultValue("false") boolean enabled,
            @NotNull @Pattern(regexp = "^(https?://\\S+)?$") @DefaultValue("") String issuer,
            @NotNull @DefaultValue("") String clientId,
            @NotNull @DefaultValue("") String clientSecret,
            @NotNull @Pattern(regexp = "^(https?://\\S+)?$") @DefaultValue("") String redirectUri,
            @NotBlank @DefaultValue("openid profile email groups") String scopes,
            @NotBlank @DefaultValue("preferred_username") String usernameClaim,
            @NotNull @DefaultValue("") String allowedGroup,
            @DefaultValue("false") boolean createAccounts,
            @NotBlank @DefaultValue("Se connecter avec Authelia") String buttonLabel) {

        @Override
        public String toString() {
            return "Oidc[enabled=" + enabled + ", issuer=" + issuer + ", clientId=" + clientId + ", clientSecret=***]";
        }
    }
}
