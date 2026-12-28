package fr.emu129.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryGuildRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.guild.AdministerGuildsUseCase.GuildFile;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.guild.GuildAdministration;
import fr.emu129.application.service.guild.GuildService;
import fr.emu129.application.service.item.Inventories;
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
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildRights;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

/** Les commandes de la console sur les guildes : consulter, fonder, faire entrer et sortir, rang, droits, niveau. */
class GuildCommandsTest {

    private static final int MAP = 7411;
    private static final String USAGE = "ERROR Usage : " + GuildCommands.SYNTAX;

    private final TestClock clock = new TestClock();
    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, clock));
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds()), inventories);
    private final InMemoryGuildRepository repository = new InMemoryGuildRepository();
    private final GuildService guilds = new GuildService(presence, repository, characters, inventories, maps,
            new FixedExperience(), id -> 0, Runnable::run, clock);
    private final GuildAdministration administration = new GuildAdministration(guilds, repository, characters,
            Runnable::run);
    private final GuildCommands commands = new GuildCommands(guilds, administration, progressions);
    private final PlayerCharacter master = character("Gardien", 1);
    private final PlayerCharacter friend = character("Compagnon", 2);
    private final PlayerCharacter absent = character("Absent", 3);
    private final OnlinePlayer admin;

    GuildCommandsTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
        EnterGameService enterGame = new EnterGameService(maps, inventories, presence, new RecordingEventPublisher(),
                characters, new MapPosition(MAP, 311), id -> Optional.empty(), guilds::identityOf);
        enterGame.enterGame(master, new RecordingConnection());
        enterGame.enterGame(friend, new RecordingConnection());
        admin = presence.find(master.id()).orElseThrow();
    }

    private PlayerCharacter character(String name, long account) {
        return characters.add(new CharacterDraft(new AccountId(account), new CharacterName(name), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(MAP, 100)));
    }

    private String run(String... arguments) {
        ConsoleReply reply = commands.guild(admin, List.of(arguments));
        assertThat(reply.lines()).hasSize(1);
        return reply.lines().getFirst().level() + " " + reply.lines().getFirst().text();
    }

    private List<String> lines(String... arguments) {
        return commands.guild(admin, List.of(arguments)).lines().stream()
                .map(line -> line.level() + " " + line.text()).toList();
    }

    private GuildMember member(PlayerCharacter character) {
        return guilds.guildOf(character.id()).orElseThrow().member();
    }

    private GuildFile file() {
        return administration.guildOf(master.id()).orElseThrow();
    }

    @Test
    void aCommandWithoutActionOrWithTooManyWordsShowsTheSyntax() {
        assertThat(run()).isEqualTo(USAGE);
        assertThat(run("DANCE")).isEqualTo(USAGE);
        assertThat(run("LIST", "Gardien")).isEqualTo(USAGE);
        assertThat(run("INFO", "Gardien", "Compagnon")).isEqualTo(USAGE);
        assertThat(run("NEW")).isEqualTo(USAGE);
        assertThat(run("RANK", "2", "Gardien", "Compagnon")).isEqualTo(USAGE);
        assertThat(run("ADD")).isEqualTo(USAGE);
    }

    @Test
    void anUnknownCharacterIsReported() {
        assertThat(run("INFO", "Personne")).isEqualTo("ERROR Aucun personnage nommé Personne.");
        assertThat(run("RANK", "2", "Personne")).isEqualTo("ERROR Aucun personnage nommé Personne.");
    }

    @Test
    void theListIsEmptyThenCountsTheGuilds() {
        assertThat(run("LIST")).isEqualTo("INFO Aucune guilde.");

        run("NEW", "Les_Bouftous");
        assertThat(lines("list")).hasSize(2).first().isEqualTo("SUCCESS 1 guilde :");
        assertThat(lines("LIST").get(1)).isEqualTo("INFO   Les Bouftous : niveau 1, 1 membre sur " + file().maxMembers());

        run("NEW", "Les_Tofus", "Compagnon");
        assertThat(lines("LIST")).hasSize(3).first().isEqualTo("SUCCESS 2 guildes :");
    }

    @Test
    void aGuildIsFoundedByNameWithUnderscoresForSpaces() {
        assertThat(run("NEW", "Les_Bouftous"))
                .isEqualTo("SUCCESS La guilde Les Bouftous est fondée, Gardien en est le meneur.");
        assertThat(member(master).isLeader()).isTrue();

        assertThat(run("NEW", "Les_Tofus")).isEqualTo("ERROR Gardien a déjà une guilde.");
        assertThat(run("NEW", "Les_Bouftous", "Compagnon")).isEqualTo("ERROR Une guilde porte déjà ce nom.");
        assertThat(run("NEW", "x", "Compagnon")).startsWith("ERROR Nom de guilde refusé : ");
    }

    @Test
    void theInfoDescribesTheGuildAndEachMember() {
        assertThat(run("INFO")).isEqualTo("ERROR Gardien n'a pas de guilde.");
        run("NEW", "Les_Bouftous");
        run("ADD", "Compagnon");
        run("ADD", "Absent");
        run("RIGHTS", "ALL", "Compagnon");

        assertThat(lines("INFO", "Compagnon")).containsExactlyInAnyOrder(
                "SUCCESS Les Bouftous : niveau 1, 3 membres sur " + file().maxMembers(),
                "INFO   Gardien, niveau 1, meneur, en jeu",
                "INFO   Compagnon, niveau 1, rang " + member(friend).rank() + ", tous les droits, en jeu",
                "INFO   Absent, niveau 1, rang " + member(absent).rank() + ", aucun droit");
    }

    @Test
    void aCharacterEntersTheGuildOfTheAdminOrANamedOne() {
        assertThat(run("ADD", "Compagnon")).isEqualTo("ERROR Tu n'as pas de guilde.");
        assertThat(run("JOIN", "Les_Bouftous")).isEqualTo("ERROR Aucune guilde nommée Les Bouftous.");
        run("NEW", "Les_Bouftous");

        assertThat(run("ADD", "Compagnon")).isEqualTo("SUCCESS Compagnon entre dans la guilde Les Bouftous.");
        assertThat(run("ADD", "Compagnon")).isEqualTo("ERROR Compagnon a déjà une guilde.");
        assertThat(run("JOIN", "Les_Bouftous", "Absent"))
                .isEqualTo("SUCCESS Absent entre dans la guilde Les Bouftous.");
        assertThat(file().members()).hasSize(3);
    }

    @Test
    void aMemberLeavesAndTheLeaderKeepsItsRank() {
        assertThat(run("KICK")).isEqualTo("ERROR Gardien n'a pas de guilde.");
        run("NEW", "Les_Bouftous");
        run("ADD", "Compagnon");

        assertThat(run("RANK", "2")).isEqualTo("ERROR Gardien est le meneur : nomme d'abord un autre membre au rang 1.");
        assertThat(run("KICK", "Compagnon")).isEqualTo("SUCCESS Compagnon sort de la guilde Les Bouftous.");
        assertThat(guilds.guildOf(friend.id())).isEmpty();
    }

    @Test
    void theRankChangesAndRankOneMakesALeader() {
        run("NEW", "Les_Bouftous");
        run("ADD", "Compagnon");

        assertThat(run("RANK", "2", "Compagnon"))
                .isEqualTo("SUCCESS Compagnon a maintenant le rang 2 dans la guilde Les Bouftous.");
        assertThat(member(friend).rank()).isEqualTo(2);
        assertThat(run("RANK", "beaucoup", "Compagnon")).startsWith("ERROR Le rang va de 0 à " + GuildMember.MAX_RANK);
        assertThat(run("RANK", "1", "Compagnon"))
                .isEqualTo("SUCCESS Compagnon est maintenant le meneur de la guilde Les Bouftous.");
        assertThat(member(friend).isLeader()).isTrue();
        assertThat(member(master).isLeader()).isFalse();
        assertThat(run("RANK", "3", "Absent")).isEqualTo("ERROR Absent n'a pas de guilde.");
    }

    @Test
    void theRightsAreAllOrNone() {
        run("NEW", "Les_Bouftous");
        run("ADD", "Compagnon");

        assertThat(run("RIGHTS", "all", "Compagnon"))
                .isEqualTo("SUCCESS Compagnon a tous les droits dans la guilde Les Bouftous.");
        assertThat(member(friend).rights()).isEqualTo(GuildRights.EVERYTHING);
        assertThat(run("RIGHTS", "none", "Compagnon"))
                .isEqualTo("SUCCESS Compagnon n'a plus aucun droit dans la guilde Les Bouftous.");
        assertThat(member(friend).rights()).isEqualTo(GuildRights.NONE);
        assertThat(run("RIGHTS", "SOME", "Compagnon")).isEqualTo("ERROR Usage : GUILD RIGHTS <ALL|NONE> [personnage]");
    }

    @Test
    void theLevelOfAGuildIsSetWithinBounds() {
        assertThat(run("LEVEL", "10")).isEqualTo("ERROR Gardien n'a pas de guilde.");
        run("NEW", "Les_Bouftous");

        assertThat(run("LEVEL", "10")).startsWith("SUCCESS La guilde Les Bouftous passe au niveau 10 : ")
                .endsWith(" points à répartir.");
        assertThat(file().level()).isEqualTo(10);
        String bounds = "ERROR Le niveau d'une guilde va de " + Level.MIN + " à " + Level.MAX + ".";
        assertThat(run("LEVEL", "0")).isEqualTo(bounds);
        assertThat(run("LEVEL", String.valueOf(Level.MAX + 1))).isEqualTo(bounds);
        assertThat(run("LEVEL", "haut")).isEqualTo(bounds);
        assertThat(run("LEVEL", String.valueOf(Level.MAX))).startsWith("SUCCESS ");
        assertThat(run("LEVEL", String.valueOf(Level.MIN))).startsWith("SUCCESS ");
    }

    @Test
    void aGuildIsFreedFromTheMemberCountThenBoundAgain() {
        assertThat(run("FREE")).isEqualTo("ERROR Gardien n'a pas de guilde.");
        run("NEW", "Les_Bouftous");

        assertThat(run("FREE")).isEqualTo(
                "SUCCESS La guilde Les Bouftous peut poser des percepteurs quel que soit son nombre de membres.");
        assertThat(file().guild().sizeWaived()).isTrue();
        assertThat(lines("LIST").get(1)).endsWith(", dispensée du nombre de membres");
        assertThat(run("STRICT")).isEqualTo("SUCCESS La guilde Les Bouftous a de nouveau besoin de "
                + guilds.minMembers() + " membres pour ses percepteurs.");
        assertThat(file().guild().sizeWaived()).isFalse();
    }

    @Test
    void aGuildIsRenamedThenDisbanded() {
        assertThat(run("RENAME", "Les_Tofus")).isEqualTo("ERROR Gardien n'a pas de guilde.");
        assertThat(run("DISBAND")).isEqualTo("ERROR Gardien n'a pas de guilde.");
        run("NEW", "Les_Bouftous");

        assertThat(run("RENAME", "Les_Tofus"))
                .isEqualTo("SUCCESS La guilde Les Bouftous s'appelle maintenant Les Tofus.");
        assertThat(file().guild().name().value()).isEqualTo("Les Tofus");
        assertThat(run("RENAME", "x")).startsWith("ERROR Nom de guilde refusé : ");
        assertThat(run("DISBAND")).isEqualTo("SUCCESS La guilde Les Tofus est dissoute.");
        assertThat(administration.list()).isEmpty();
    }

    @Test
    void theCreationWindowOpensOnlyForSomeoneInGameWithoutGuild() {
        assertThat(run("CREATE")).isEqualTo("SUCCESS La fenêtre de création de guilde s'ouvre pour Gardien.");
        assertThat(run("CREATE", "Absent")).isEqualTo("ERROR Absent n'est pas en jeu, ou a déjà une guilde.");
    }
}
