package fr.emu129.application.service.community;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.InMemoryJobCatalog;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.community.BrowseLadderUseCase.CharacterEntry;
import fr.emu129.application.port.in.community.BrowseLadderUseCase.JobView;
import fr.emu129.application.port.in.community.CharacterView.GuildLink;
import fr.emu129.application.port.out.CommunitySource.AchievementRow;
import fr.emu129.application.port.out.CommunitySource.CharacterRow;
import fr.emu129.application.port.out.CommunitySource.GuildRow;
import fr.emu129.application.port.out.CommunitySource.JobRow;
import fr.emu129.application.port.out.CommunitySource.MemberRow;
import fr.emu129.application.port.out.CommunitySource.Snapshot;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.achievement.Achievement;
import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.CharacterJobs;
import fr.emu129.domain.world.MapPosition;

class LadderServiceTest {

    private static final int IOP = 8;
    private static final int CRA = 9;
    private static final GuildEmblem EMBLEM = new GuildEmblem(1, 0xFF0000, 2, 0x00FF00);

    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final TestClock clock = new TestClock();
    private final List<CharacterRow> characters = new ArrayList<>();
    private final List<JobRow> jobs = new ArrayList<>();
    private final List<AchievementRow> achievements = new ArrayList<>();
    private final List<MemberRow> members = new ArrayList<>();
    private final List<BotProfile> bots = new ArrayList<>();
    private final FakeCommunitySource source = new FakeCommunitySource(() -> new Snapshot(characters, jobs, achievements,
            List.of(new GuildRow(new GuildId(1), "Les Petits", EMBLEM, 10),
                    new GuildRow(new GuildId(2), "Les Grands", EMBLEM, FixedExperience.floorOf(3)),
                    new GuildRow(new GuildId(3), "Les Maîtres", EMBLEM, 1_000_000)), members, List.of()));
    private final Community community = new Community(source, accounts, () -> bots, clock, false);
    private final LadderService ladder = new LadderService(community, new FixedExperience(), new InMemoryJobCatalog(),
            () -> List.of(achievement(1, 10), achievement(2, 25)));

    private AccountId player;
    private AccountId gameMaster;
    private AccountId banned;

    @BeforeEach
    void players() {
        player = account("player", 0);
        gameMaster = account("master", 1);
        banned = account("banned", 0);
        accounts.updateBanned(banned, true);
        character(1, player, "Petit", IOP, 10, 1_000);
        character(2, player, "Grand", CRA, 90, 9_000);
        character(3, player, "Moyen", IOP, 90, 8_000);
        character(4, gameMaster, "Maitre", IOP, 200, 99_999);
        character(5, banned, "Tricheur", CRA, 199, 88_888);
        character(6, new AccountId(777), "Orphelin", CRA, 198, 77_777);
    }

    @Test
    void ranksCharactersByLevelThenExperience() {
        assertThat(ladder.characters(0, false, 1).results()).extracting(CharacterEntry::rank,
                        entry -> entry.character().name(), CharacterEntry::experience)
                .containsExactly(tuple(1, "Grand", 9_000L),
                        tuple(2, "Moyen", 8_000L),
                        tuple(3, "Petit", 1_000L));
        assertThat(ladder.characters(IOP, false, 1).results()).as("le rang dans la classe")
                .extracting(entry -> entry.rank() + entry.character().name()).containsExactly("1Moyen", "2Petit");
    }

    @Test
    void hidesGameMastersWhenAskedAndAlwaysBannedOrBannedOrUnknownAccounts() {
        for (CharacterRow row : List.copyOf(characters)) {
            jobs.add(new JobRow(row.id(), InMemoryJobCatalog.MINER, 50, row.experience()));
            achievements.add(new AchievementRow(row.id(), 1, Instant.EPOCH));
        }
        members.add(new MemberRow(new CharacterId(2), new GuildId(2), 1));
        members.add(new MemberRow(new CharacterId(4), new GuildId(2), 2));
        members.add(new MemberRow(new CharacterId(4), new GuildId(3), 1));

        String everything = ladder.characters(0, false, 1) + "" + ladder.guilds(1) + ladder.achievements(1)
                + ladder.job(InMemoryJobCatalog.MINER, false, 1);

        assertThat(everything).contains("Grand", "Moyen", "Petit")
                .doesNotContain("Maitre", "Tricheur", "Orphelin", "Les Maîtres", "player");
        assertThat(ladder.guilds(1).results()).singleElement()
                .satisfies(guild -> assertThat(guild.members()).isEqualTo(1));
    }

    @Test
    void ranksGameMastersWhenTheServerShowsThem() {
        members.add(new MemberRow(new CharacterId(4), new GuildId(3), 1));
        LadderService everyone = new LadderService(new Community(source, accounts, () -> bots, clock, true),
                new FixedExperience(), new InMemoryJobCatalog(), List::of);

        assertThat(everyone.characters(0, false, 1).results()).extracting(entry -> entry.character().name())
                .containsExactly("Maitre", "Grand", "Moyen", "Petit");
        assertThat(everyone.guilds(1).results()).extracting(guild -> guild.name()).containsExactly("Les Maîtres");
    }

    @Test
    void ranksGuildsThatHaveSomeoneToShow() {
        members.add(new MemberRow(new CharacterId(1), new GuildId(1), 1));
        members.add(new MemberRow(new CharacterId(2), new GuildId(2), 1));
        assertThat(ladder.guilds(1).results()).extracting(guild -> guild.rank() + guild.name() + guild.level())
                .containsExactly("1Les Grands3", "2Les Petits1");
        assertThat(ladder.characters(CRA, false, 1).results().getFirst().character().guild())
                .isEqualTo(new GuildLink(2, "Les Grands"));
        assertThat(ladder.characters(IOP, false, 1).results().getFirst().character().guild()).isNull();
    }

    @Test
    void ranksThePractitionersOfAJob() {
        jobs.add(new JobRow(new CharacterId(1), InMemoryJobCatalog.MINER, 60, 5_000));
        jobs.add(new JobRow(new CharacterId(2), InMemoryJobCatalog.MINER, 20, 700));
        jobs.add(new JobRow(new CharacterId(2), InMemoryJobCatalog.FARMER, 100, 9_999));

        assertThat(ladder.job(InMemoryJobCatalog.MINER, false, 1).results())
                .extracting(entry -> entry.rank() + entry.character().name() + entry.level())
                .containsExactly("1Petit60", "2Grand20");
        assertThat(ladder.job(12_345, false, 1).results()).isEmpty();
        assertThat(ladder.jobs(false)).filteredOn(job -> job.practitioners() > 0).extracting(JobView::id)
                .containsExactlyInAnyOrder(InMemoryJobCatalog.MINER, InMemoryJobCatalog.FARMER);
        assertThat(ladder.jobs(false)).extracting(JobView::name).isSorted();
    }

    @Test
    void ranksBotsAmongThePlayersOnlyWhenAsked() {
        bot(1, "Automate", Breed.IOP, 90, 8_500, CharacterJob.learned(InMemoryJobCatalog.MINER).at(40, 3_000));
        bot(2, "Machine", Breed.CRA, 5, 10);
        jobs.add(new JobRow(new CharacterId(1), InMemoryJobCatalog.MINER, 60, 5_000));
        jobs.add(new JobRow(new CharacterId(2), InMemoryJobCatalog.MINER, 20, 700));

        assertThat(ladder.characters(0, true, 1).results())
                .extracting(entry -> entry.rank() + entry.character().name() + entry.character().profile())
                .containsExactly("1Grandtrue", "2Automatefalse", "3Moyentrue", "4Petittrue", "5Machinefalse");
        assertThat(ladder.characters(IOP, true, 1).results()).as("le rang dans la classe")
                .extracting(entry -> entry.rank() + entry.character().name())
                .containsExactly("1Automate", "2Moyen", "3Petit");
        assertThat(ladder.job(InMemoryJobCatalog.MINER, true, 1).results())
                .extracting(entry -> entry.rank() + entry.character().name() + entry.level())
                .containsExactly("1Petit60", "2Automate40", "3Grand20");
        assertThat(miners(true)).isEqualTo(3);

        assertThat(ladder.characters(0, false, 1).results()).extracting(entry -> entry.character().name())
                .containsExactly("Grand", "Moyen", "Petit");
        assertThat(ladder.job(InMemoryJobCatalog.MINER, false, 1).total()).isEqualTo(2);
        assertThat(miners(false)).isEqualTo(2);
    }

    @Test
    void tellsWhichRankingsHaveBots() {
        assertThat(ladder.characters(0, true, 1).hasBots()).isFalse();
        clock.advance(Community.FRESHNESS);
        bot(1, "Automate", Breed.IOP, 90, 8_500);
        assertThat(ladder.characters(0, false, 1).hasBots()).as("même masqués").isTrue();
        assertThat(ladder.job(InMemoryJobCatalog.MINER, false, 1).hasBots()).isTrue();
        assertThat(ladder.guilds(1).hasBots()).isFalse();
        assertThat(ladder.achievements(1).hasBots()).isFalse();
    }

    @Test
    void ranksAchievementPoints() {
        achievements.add(new AchievementRow(new CharacterId(1), 1, Instant.EPOCH));
        achievements.add(new AchievementRow(new CharacterId(1), 2, Instant.EPOCH));
        achievements.add(new AchievementRow(new CharacterId(2), 2, Instant.EPOCH));
        achievements.add(new AchievementRow(new CharacterId(2), 999, Instant.EPOCH));
        assertThat(ladder.achievements(1).results())
                .extracting(entry -> entry.character().name() + " " + entry.points() + " " + entry.achievements())
                .containsExactly("Petit 35 2", "Grand 25 1");
    }

    @Test
    void readsTheSaveAgainOnlyAfterAWhile() {
        assertThat(ladder.characters(0, false, 1).total()).isEqualTo(3);
        character(7, player, "Nouveau", CRA, 1, 0);
        clock.advance(Community.FRESHNESS.minusSeconds(1));
        assertThat(ladder.characters(0, false, 1).total()).isEqualTo(3);
        clock.advance(Duration.ofSeconds(1));
        assertThat(ladder.characters(0, false, 1).total()).isEqualTo(4);
    }

    @Test
    void cutsTheLadderIntoPages() {
        for (int id = 100; id < 160; id++) {
            character(id, player, "Joueur" + id, CRA, 5, id);
        }
        assertThat(ladder.characters(0, false, 2).results()).hasSize(13).first()
                .satisfies(entry -> assertThat(entry.rank()).isEqualTo(51));
        assertThat(ladder.characters(0, false, 99).page()).isEqualTo(2);
        assertThat(ladder.characters(0, false, -3).page()).isEqualTo(1);
        assertThat(ladder.characters(4, false, 1).pageCount()).as("une classe sans personne").isEqualTo(1);
    }

    private int miners(boolean withBots) {
        return ladder.jobs(withBots).stream().filter(job -> job.id() == InMemoryJobCatalog.MINER)
                .mapToInt(JobView::practitioners).sum();
    }

    private void bot(int number, String name, Breed breed, int level, long experience, CharacterJob... practised) {
        long id = CharacterId.FIRST_BOT + number;
        bots.add(new BotProfile(new PlayerCharacter(new CharacterId(id), new AccountId(id), new CharacterName(name), breed,
                Gender.MALE, new Level(level), new Progress(experience, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(1, 1)), Inventory.EMPTY, Spellbook.EMPTY, new CharacterJobs(List.of(practised))));
    }

    private void character(long id, AccountId account, String name, int breed, int level, long experience) {
        characters.add(new CharacterRow(new CharacterId(id), account, name, breed, 0, level, experience,
                List.of(-1, -1, -1), false));
    }

    private AccountId account(String name, int gameMasterLevel) {
        return accounts.add(new AccountDraft(new Username(name), new PasswordHash("hash"), name,
                new SecretChallenge("", ""), gameMasterLevel)).id();
    }

    private static Achievement achievement(int id, int score) {
        return new Achievement(id, score, List.of(), 0, Map.of(), OptionalInt.empty());
    }
}
