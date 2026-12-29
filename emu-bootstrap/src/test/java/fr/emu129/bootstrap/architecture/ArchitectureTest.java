package fr.emu129.bootstrap.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import java.time.Clock;
import java.time.Instant;
import java.time.ZonedDateTime;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Règles d'architecture vérifiées à chaque build : les dépendances vont vers le centre
 * (domaine), et seuls le bootstrap et les adaptateurs connaissent leurs frameworks.
 */
@AnalyzeClasses(packages = "fr.emu129", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String DOMAIN = "fr.emu129.domain..";
    private static final String APPLICATION = "fr.emu129.application..";
    private static final String PROTOCOL = "fr.emu129.protocol..";
    private static final String NETWORK = "fr.emu129.network..";
    private static final String INFRASTRUCTURE = "fr.emu129.infrastructure..";
    private static final String PLUGIN_API = "fr.emu129.plugin.api..";
    private static final String PLUGINS = "fr.emu129.plugins..";
    private static final String TEMPORIS = "fr.emu129.temporis..";
    private static final String TEMPORIS_COMMON = "fr.emu129.temporis.common..";
    private static final String BOOTSTRAP = "fr.emu129.bootstrap..";

    @ArchTest
    static final ArchRule DOMAIN_IS_PURE = noClasses().that().resideInAPackage(DOMAIN)
            .should().dependOnClassesThat().resideInAnyPackage(APPLICATION, PROTOCOL, NETWORK, INFRASTRUCTURE,
                    PLUGIN_API, PLUGINS, BOOTSTRAP, "org..", "io..", "com..", "jakarta..");

    @ArchTest
    static final ArchRule APPLICATION_ONLY_KNOWS_DOMAIN = noClasses().that().resideInAPackage(APPLICATION)
            .should().dependOnClassesThat().resideInAnyPackage(PROTOCOL, NETWORK, INFRASTRUCTURE, PLUGIN_API,
                    PLUGINS, BOOTSTRAP, "org..", "io..", "com..", "jakarta..");

    @ArchTest
    static final ArchRule PROTOCOL_IS_STANDALONE = noClasses().that().resideInAPackage(PROTOCOL)
            .should().dependOnClassesThat().resideInAnyPackage(DOMAIN, APPLICATION, NETWORK, INFRASTRUCTURE,
                    PLUGIN_API, PLUGINS, BOOTSTRAP, "org..", "io..", "com..", "jakarta..");

    @ArchTest
    static final ArchRule NETWORK_DOES_NOT_KNOW_INFRASTRUCTURE = noClasses().that().resideInAPackage(NETWORK)
            .should().dependOnClassesThat().resideInAnyPackage(INFRASTRUCTURE, PLUGIN_API, PLUGINS, BOOTSTRAP,
                    "org.springframework..");

    @ArchTest
    static final ArchRule INFRASTRUCTURE_DOES_NOT_KNOW_NETWORK = noClasses().that().resideInAPackage(INFRASTRUCTURE)
            .should().dependOnClassesThat().resideInAnyPackage(NETWORK, PROTOCOL, PLUGINS, BOOTSTRAP,
                    "org.springframework.boot..");

    @ArchTest
    static final ArchRule PLUGINS_ONLY_SEE_THE_PLUGIN_API = noClasses().that().resideInAnyPackage(PLUGIN_API, PLUGINS, TEMPORIS)
            .should().dependOnClassesThat().resideInAnyPackage(APPLICATION, PROTOCOL, NETWORK, INFRASTRUCTURE,
                    BOOTSTRAP, "org..", "io..", "com..", "jakarta..");

    /** IA des monstres : chaque couche ne connaît que celles du dessous (core < action < behavior < selection). */
    @ArchTest
    static final ArchRule AI_CORE_KNOWS_NO_UPPER_LAYER = noClasses().that().resideInAPackage("fr.emu129.domain.ai.core..")
            .should().dependOnClassesThat().resideInAnyPackage("fr.emu129.domain.ai.action..",
                    "fr.emu129.domain.ai.behavior..", "fr.emu129.domain.ai.selection..");

    @ArchTest
    static final ArchRule AI_ACTIONS_DO_NOT_KNOW_BEHAVIORS = noClasses().that()
            .resideInAPackage("fr.emu129.domain.ai.action..")
            .should().dependOnClassesThat().resideInAnyPackage("fr.emu129.domain.ai.behavior..",
                    "fr.emu129.domain.ai.selection..");

    @ArchTest
    static final ArchRule AI_BEHAVIORS_DO_NOT_KNOW_SELECTION = noClasses().that()
            .resideInAPackage("fr.emu129.domain.ai.behavior..")
            .should().dependOnClassesThat().resideInAPackage("fr.emu129.domain.ai.selection..");

    /** Aucun paquet du domaine n'en connaît un autre en rond : chacun se lit, se teste et s'extrait seul. */
    @ArchTest
    static final ArchRule DOMAIN_HAS_NO_PACKAGE_CYCLE = slices().matching("fr.emu129.domain.(*)..")
            .should().beFreeOfCycles();

    @ArchTest
    static final ArchRule SERVICES_HAVE_NO_PACKAGE_CYCLE = slices().matching("fr.emu129.application.service.(*)..")
            .should().beFreeOfCycles();

    @ArchTest
    static final ArchRule USE_CASES_HAVE_NO_PACKAGE_CYCLE = slices().matching("fr.emu129.application.port.in.(*)..")
            .should().beFreeOfCycles();

    /** Le réseau reçoit l'heure du serveur, il ne la lit pas sur la machine. */
    @ArchTest
    static final ArchRule NETWORK_DOES_NOT_READ_THE_CLOCK = noClasses().that().resideInAPackage(NETWORK)
            .should().callMethod(Clock.class, "systemUTC")
            .orShould().callMethod(Instant.class, "now")
            .orShould().callMethod(ZonedDateTime.class, "now");

    /** Un plugin (bots, Temporis...) se retire sans toucher au serveur : personne ne dépend de son code. */
    @ArchTest
    static final ArchRule NOTHING_DEPENDS_ON_A_PLUGIN = noClasses().that()
            .resideOutsideOfPackages(PLUGINS, TEMPORIS)
            .should().dependOnClassesThat().resideInAnyPackage(PLUGINS, TEMPORIS);

    /**
     * Une saison se lance ou se retire sans toucher aux autres : elles ne partagent que le socle commun. Le serveur se
     * construit aussi sans aucune saison.
     */
    @ArchTest
    static final ArchRule SEASONS_IGNORE_EACH_OTHER = slices().matching("fr.emu129.temporis.(*)..")
            .should().notDependOnEachOther()
            .ignoreDependency(resideInAPackage(TEMPORIS), resideInAPackage(TEMPORIS_COMMON))
            .allowEmptyShould(true);

    /**
     * Serveur de connexion et serveur de jeu : chacun ignore l'autre, pour pouvoir tourner dans deux
     * processus. Ils ne partagent que le transport TCP et la classe du registre des connexions.
     */
    @ArchTest
    static final ArchRule LOGIN_SERVER_DOES_NOT_KNOW_THE_GAME_SERVER = noClasses().that()
            .resideInAPackage("fr.emu129.network.login..")
            .should().dependOnClassesThat().resideInAPackage("fr.emu129.network.game..");

    @ArchTest
    static final ArchRule GAME_SERVER_DOES_NOT_KNOW_THE_LOGIN_SERVER = noClasses().that()
            .resideInAPackage("fr.emu129.network.game..")
            .should().dependOnClassesThat().resideInAPackage("fr.emu129.network.login..");

    /** Le serveur de connexion ne connaît que les comptes ; le reste passe par le port GameServerLink. */
    @ArchTest
    static final ArchRule LOGIN_SERVER_ONLY_KNOWS_ACCOUNTS = noClasses().that()
            .resideInAPackage("fr.emu129.network.login..")
            .should().dependOnClassesThat(resideInAnyPackage(DOMAIN, "fr.emu129.application.port.in..")
                    .and(not(resideInAnyPackage("fr.emu129.domain.account..",
                            "fr.emu129.application.port.in.account.."))));

    /** L'API du site : les pages des comptes et celles d'un serveur de jeu ne partagent que les droits. */
    @ArchTest
    static final ArchRule ACCOUNT_PAGES_DO_NOT_USE_THE_GAME = noClasses().that()
            .resideInAPackage("fr.emu129.bootstrap.web.login..")
            .should().dependOnClassesThat(resideInAnyPackage("fr.emu129.bootstrap.web.game..", DOMAIN,
                    "fr.emu129.application.port.in..", "fr.emu129.application.service..")
                    .and(not(resideInAnyPackage("fr.emu129.domain.account..",
                            "fr.emu129.application.port.in.account.."))));

    @ArchTest
    static final ArchRule GAME_PAGES_DO_NOT_USE_THE_ACCOUNTS = noClasses().that()
            .resideInAPackage("fr.emu129.bootstrap.web.game..")
            .should().dependOnClassesThat().resideInAnyPackage("fr.emu129.bootstrap.web.login..",
                    "fr.emu129.application.port.in.account..", "fr.emu129.application.service.account..");

    /** Le transport TCP ne transporte que des messages : aucune règle de jeu, aucun cas d'usage. */
    @ArchTest
    static final ArchRule TRANSPORT_KNOWS_NO_GAME_RULE = noClasses().that()
            .resideInAPackage("fr.emu129.network.transport..")
            .should().dependOnClassesThat().resideInAnyPackage(DOMAIN, APPLICATION, "fr.emu129.network.login..",
                    "fr.emu129.network.game..", "fr.emu129.network.account..");

    /** Les ports ne dépendent d'aucun cas d'usage : c'est le service qui implémente le port, pas l'inverse. */
    @ArchTest
    static final ArchRule PORTS_DO_NOT_KNOW_SERVICES = noClasses().that()
            .resideInAPackage("fr.emu129.application.port..")
            .should().dependOnClassesThat().resideInAPackage("fr.emu129.application.service..");

    /** Le câblage du serveur de connexion et celui du serveur de jeu s'ignorent : chaque processus prendra le sien. */
    @ArchTest
    static final ArchRule LOGIN_WIRING_DOES_NOT_KNOW_GAME_SERVICES = noClasses().that()
            .resideInAPackage("fr.emu129.bootstrap.config.login..")
            .should().dependOnClassesThat(resideInAnyPackage("fr.emu129.application.service..",
                    "fr.emu129.bootstrap.config.game..")
                    .and(not(resideInAnyPackage("fr.emu129.application.service.account.."))));

    @ArchTest
    static final ArchRule GAME_WIRING_DOES_NOT_KNOW_THE_LOGIN_WIRING = noClasses().that()
            .resideInAPackage("fr.emu129.bootstrap.config.game..")
            .should().dependOnClassesThat().resideInAPackage("fr.emu129.bootstrap.config.login..");

    /** Les règles d'un serveur de jeu ne sortent de la configuration qu'à un endroit : ailleurs, on les reçoit. */
    @ArchTest
    static final ArchRule SERVER_RULES_ARE_INJECTED = noClasses().that()
            .resideInAnyPackage("fr.emu129.bootstrap.config.game..", "fr.emu129.bootstrap.startup.game..",
                    "fr.emu129.bootstrap.web.game..")
            .and().doNotHaveSimpleName("ServerRulesConfiguration")
            .should().dependOnClassesThat()
            .haveNameMatching(".*EmuProperties\\$(Characters|Fights|Drops|Jobs|Guilds|Archmonsters|Zaaps"
                    + "|Events|Halloween|Christmas|Grozilla)");

    /** Le lanceur ne fait qu'attendre : sans Spring ni serveur, son processus reste petit. */
    @ArchTest
    static final ArchRule LAUNCHER_ONLY_STARTS_PROCESSES = noClasses().that()
            .resideInAPackage("fr.emu129.bootstrap.launcher..")
            .should().dependOnClassesThat().resideInAnyPackage(DOMAIN, APPLICATION, PROTOCOL, NETWORK, INFRASTRUCTURE,
                    "org..", "io..", "com..", "jakarta..");

    /** Une seule horloge, injectée : les tests et chaque serveur peuvent la remplacer d'un coup. */
    @ArchTest
    static final ArchRule BOOTSTRAP_HAS_A_SINGLE_CLOCK = noClasses().that().resideInAPackage(BOOTSTRAP)
            .and().doNotHaveSimpleName("ClockConfiguration")
            .should().callMethod(Clock.class, "systemUTC");

    @ArchTest
    static final ArchRule NOTHING_DEPENDS_ON_BOOTSTRAP = noClasses().that().resideOutsideOfPackage(BOOTSTRAP)
            .should().dependOnClassesThat().resideInAPackage(BOOTSTRAP);
}
