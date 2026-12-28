package fr.emu129.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryAuctionRepository;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryGuildRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryLaidObjectRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMountBagRepository;
import fr.emu129.application.fake.InMemoryMountCatalog;
import fr.emu129.application.fake.InMemoryMountRepository;
import fr.emu129.application.fake.InMemoryOwnedParks;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.mount.MountUseCase.MoveResult;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.mount.MountService;
import fr.emu129.application.service.mount.Paddocks;
import fr.emu129.application.service.mount.ParkAccess;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountAbility;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

/** Les commandes de la console sur la dragodinde équipée : niveau, jauges, mise bas, capacités. */
class MountCommandsTest {

    private static final int PARK_MAP = 8743;
    private static final ItemTemplate CERTIFICATE = new ItemTemplate(7808, "Dragodinde Ebène", 97,
            ItemSuperType.CONSUMABLE, 60, 1, 1, List.of(new ItemEffect(125, 1, 50)));
    private static final MountModel EBONY = new MountModel(3, "Dragodinde Ebène", 7808, CERTIFICATE.effects());
    private static final String NO_MOUNT = "ERROR Pieton n'a pas de dragodinde équipée.";

    private final TestClock clock = new TestClock();
    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryInventoryRepository inventoryRepository = new InMemoryInventoryRepository();
    private final InMemoryMountRepository mountRepository = new InMemoryMountRepository();
    private final InMemoryMountCatalog catalog = new InMemoryMountCatalog().with(EBONY)
            .with(new MountPark(PARK_MAP, 605, 5, 567, Map.of()));
    private final Inventories inventories = new Inventories(inventoryRepository, characters, presence,
            new FixedExperience(), new Lives(characters, presence, clock), mountRepository);
    private final MountService mounts = new MountService(presence, mountRepository, catalog,
            new InMemoryItemTemplates().save(CERTIFICATE), inventories, new InMemoryBankRepository(),
            new InMemoryAuctionRepository(), new InMemoryMountBagRepository(), new SplittableRandom(3),
            new Paddocks(presence, maps, characters, mountRepository, catalog, new InMemoryLaidObjectRepository(),
                    new SplittableRandom(4), clock),
            new ParkAccess(new InMemoryOwnedParks(),
                    new GuildDirectory(new InMemoryGuildRepository(), characters, new FixedExperience(), 1)), clock);
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds()), inventories);
    private final MountCommands commands = new MountCommands(mounts, progressions, clock);
    private final PlayerCharacter rider = character("Cavalier", 1);
    private final PlayerCharacter walker = character("Pieton", 2);
    private final OnlinePlayer admin;

    MountCommandsTest() {
        maps.saveAll(List.of(new GameMap(PARK_MAP, "v", "", 15, 17, MapCoordinates.UNKNOWN,
                "HhGaeaaaaa".repeat(479))));
        EnterGameService enterGame = new EnterGameService(maps, inventories, presence, new RecordingEventPublisher(),
                characters, new MapPosition(PARK_MAP, 311));
        enterGame.enterGame(rider, new RecordingConnection());
        enterGame.enterGame(walker, new RecordingConnection());
        admin = presence.find(rider.id()).orElseThrow();
        inventoryRepository.add(rider.id(), new ItemDraft(CERTIFICATE, 1, Optional.empty(), List.of()));
        mounts.openPark(rider.id());
        assertThat(mounts.move(rider.id(), MountPlace.CERTIFICATE, MountPlace.EQUIPPED,
                mountRepository.all().getLast().id())).isEqualTo(MoveResult.MOVED);
    }

    private PlayerCharacter character(String name, long account) {
        return characters.add(new CharacterDraft(new AccountId(account), new CharacterName(name), Breed.IOP,
                Gender.MALE, new Level(60), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(PARK_MAP, 100)));
    }

    private static String text(ConsoleReply reply) {
        assertThat(reply.lines()).hasSize(1);
        return reply.lines().getFirst().level() + " " + reply.lines().getFirst().text();
    }

    private Mount equipped() {
        return mountRepository.findEquipped(rider.id()).orElseThrow();
    }

    private String named() {
        return "SUCCESS La dragodinde " + equipped().name() + " de Cavalier";
    }

    @Test
    void theLevelOfTheEquippedMountChanges() {
        int max = mounts.maxLevel();
        String usage = "ERROR Usage : DDLEVEL <niveau 1 à " + max + "> [personnage]";

        assertThat(text(commands.level(admin, List.of("5")))).isEqualTo(named() + " passe du niveau 1 au niveau 5.");
        assertThat(equipped().level()).isEqualTo(5);
        assertThat(text(commands.level(admin, List.of("1", "cavalier"))))
                .isEqualTo(named() + " passe du niveau 5 au niveau 1.");
        assertThat(text(commands.level(admin, List.of(String.valueOf(max))))).startsWith("SUCCESS ");
        assertThat(text(commands.level(admin, List.of()))).isEqualTo(usage);
        assertThat(text(commands.level(admin, List.of("0")))).isEqualTo(usage);
        assertThat(text(commands.level(admin, List.of(String.valueOf(max + 1))))).isEqualTo(usage);
        assertThat(text(commands.level(admin, List.of("haut")))).isEqualTo(usage);
        assertThat(text(commands.level(admin, List.of("5", "Cavalier", "trop")))).isEqualTo(usage);
        assertThat(text(commands.level(admin, List.of("5", "Personne"))))
                .isEqualTo("ERROR Aucun personnage nommé Personne.");
        assertThat(text(commands.level(admin, List.of("5", "Pieton")))).isEqualTo(NO_MOUNT);
    }

    @Test
    void eachGaugeOfTheEquippedMountIsSet() {
        commands.gauge(admin, List.of("ENERGY", "10"));
        commands.gauge(admin, List.of("maturity", "5"));
        commands.gauge(admin, List.of("STAMINA", "500"));
        commands.gauge(admin, List.of("LOVE", "600"));
        commands.gauge(admin, List.of("SERENITY", "-200"));
        String last = text(commands.gauge(admin, List.of("TIREDNESS", "100", "Cavalier")));

        Mount mount = equipped();
        assertThat(mount.gauges().energy()).isEqualTo(10);
        assertThat(mount.gauges().maturity()).isEqualTo(5);
        assertThat(mount.gauges().stamina()).isEqualTo(500);
        assertThat(mount.gauges().love()).isEqualTo(600);
        assertThat(mount.gauges().serenity()).isEqualTo(-200);
        assertThat(mount.gauges().tiredness()).isEqualTo(100);
        assertThat(mount.gauges().tiredSince()).as("the clock of the server, not the one of the machine")
                .isEqualTo(clock.instant());
        assertThat(last).isEqualTo(named() + " : énergie 10/" + mount.maxEnergy() + ", maturité 5/"
                + mount.model().maxMaturity() + ", endurance 500, amour 600, sérénité -200, fatigue 100.");
    }

    @Test
    void aGaugeCommandNeedsAKnownGaugeAndANumber() {
        String usage = "ERROR Usage : DDGAUGE <ENERGY|MATURITY|STAMINA|LOVE|SERENITY|TIREDNESS> <valeur> [personnage]";

        assertThat(text(commands.gauge(admin, List.of("ENERGY")))).isEqualTo(usage);
        assertThat(text(commands.gauge(admin, List.of("ENERGY", "1", "Cavalier", "trop")))).isEqualTo(usage);
        assertThat(text(commands.gauge(admin, List.of("ENERGY", "beaucoup")))).isEqualTo(usage);
        assertThat(text(commands.gauge(admin, List.of("HUNGER", "3")))).isEqualTo(usage);
        assertThat(text(commands.gauge(admin, List.of("LOVE", "3", "Personne"))))
                .isEqualTo("ERROR Aucun personnage nommé Personne.");
        assertThat(text(commands.gauge(admin, List.of("LOVE", "3", "Pieton")))).isEqualTo(NO_MOUNT);
    }

    @Test
    void onlyAPregnantMountCanBeBroughtToTerm() {
        assertThat(text(commands.birth(admin, List.of())))
                .isEqualTo("ERROR Cavalier n'a pas de dragodinde équipée et pleine.");
        assertThat(text(commands.birth(admin, List.of("Pieton"))))
                .isEqualTo("ERROR Pieton n'a pas de dragodinde équipée et pleine.");
        assertThat(text(commands.birth(admin, List.of("Personne"))))
                .isEqualTo("ERROR Aucun personnage nommé Personne.");
        assertThat(text(commands.birth(admin, List.of("Cavalier", "trop")))).isEqualTo("ERROR Usage : DDBIRTH [personnage]");
    }

    @Test
    void anAbilityIsGivenThenTakenBack() {
        assertThat(text(commands.ability(admin, List.of("4")))).isEqualTo(named() + " a maintenant la capacité « Sage ».");
        assertThat(equipped().abilities()).contains(MountAbility.WISE);
        assertThat(text(commands.ability(admin, List.of("2", "on", "Cavalier"))))
                .isEqualTo(named() + " a maintenant la capacité « Porteuse ».");
        assertThat(text(commands.ability(admin, List.of("4", "OFF"))))
                .isEqualTo(named() + " n'a plus la capacité « Sage ».");
        assertThat(equipped().abilities()).contains(MountAbility.CARRIER).doesNotContain(MountAbility.WISE);
        assertThat(text(commands.ability(admin, List.of("9", "Pieton")))).isEqualTo(NO_MOUNT);
        assertThat(text(commands.ability(admin, List.of("9", "ON", "Personne"))))
                .isEqualTo("ERROR Aucun personnage nommé Personne.");
    }

    @Test
    void anAbilityCommandListsTheKnownAbilities() {
        String usage = "ERROR Usage : DDABILITY <1 à 9> [ON|OFF] [personnage] (1 Infatigable, 2 Porteuse, "
                + "3 Reproductrice, 4 Sage, 5 Endurante, 6 Amoureuse, 7 Précoce, 8 Prédisposée génétique, 9 Caméléone)";

        assertThat(text(commands.ability(admin, List.of()))).isEqualTo(usage);
        assertThat(text(commands.ability(admin, List.of("10")))).isEqualTo(usage);
        assertThat(text(commands.ability(admin, List.of("Sage")))).isEqualTo(usage);
        assertThat(text(commands.ability(admin, List.of("4", "ON", "Cavalier", "trop")))).isEqualTo(usage);
    }

    @Test
    void aMountBecomesAChameleonThenTakesItsColoursBack() {
        assertThat(text(commands.chameleon(admin, List.of()))).isEqualTo(named()
                + " est maintenant caméléone : chevauchée, elle prend les couleurs de son cavalier.");
        assertThat(equipped().abilities()).contains(MountAbility.CHAMELEON);
        assertThat(text(commands.chameleon(admin, List.of("off", "Cavalier"))))
                .isEqualTo(named() + " reprend ses propres couleurs.");
        assertThat(equipped().abilities()).doesNotContain(MountAbility.CHAMELEON);
        assertThat(text(commands.chameleon(admin, List.of("ON")))).startsWith(named() + " est maintenant caméléone");
        assertThat(text(commands.chameleon(admin, List.of("Pieton")))).isEqualTo(NO_MOUNT);
        assertThat(text(commands.chameleon(admin, List.of("Personne"))))
                .isEqualTo("ERROR Aucun personnage nommé Personne.");
        assertThat(text(commands.chameleon(admin, List.of("ON", "Cavalier", "trop"))))
                .isEqualTo("ERROR Usage : DDCHAMELEON [ON|OFF] [personnage]");
    }
}
