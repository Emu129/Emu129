package fr.emu129.application.service.community;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryJobCatalog;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.community.CharacterProfileUseCase.Earned;
import fr.emu129.application.port.in.community.CharacterProfileUseCase.Equipped;
import fr.emu129.application.port.in.community.CharacterProfileUseCase.JobLevel;
import fr.emu129.application.port.in.community.CharacterProfileUseCase.OwnProfile;
import fr.emu129.application.port.in.community.CharacterProfileUseCase.Profile;
import fr.emu129.application.port.in.community.CharacterView;
import fr.emu129.application.port.out.AchievementCatalog;
import fr.emu129.application.port.out.CommunitySource.AchievementRow;
import fr.emu129.application.port.out.CommunitySource.CharacterRow;
import fr.emu129.application.port.out.CommunitySource.EquipmentRow;
import fr.emu129.application.port.out.CommunitySource.GuildRow;
import fr.emu129.application.port.out.CommunitySource.JobRow;
import fr.emu129.application.port.out.CommunitySource.MemberRow;
import fr.emu129.application.port.out.CommunitySource.Snapshot;
import fr.emu129.application.port.out.EncyclopediaTexts;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.achievement.Achievement;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;

class CharacterProfileServiceTest {

    private static final CharacterId SHOWN = new CharacterId(1);
    private static final int CAP = 100;
    private static final int RING = 200;

    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final List<CharacterRow> characters = new ArrayList<>();
    private final List<JobRow> jobs = new ArrayList<>();
    private final List<AchievementRow> achievements = new ArrayList<>();
    private final List<EquipmentRow> equipment = new ArrayList<>();
    private final FakeCommunitySource source = new FakeCommunitySource(() -> new Snapshot(characters, jobs,
            achievements, List.of(new GuildRow(new GuildId(7), "Les Forts", new GuildEmblem(1, 2, 3, 4), 0)),
            List.of(new MemberRow(SHOWN, new GuildId(7), 1)), equipment));
    private final Community community = new Community(source, accounts, List::of, new TestClock(), false);
    private final CharacterProfileService profiles = new CharacterProfileService(community,
            new InMemoryItemTemplates().save(item(CAP, "Coiffe"), item(RING, "Anneau")), new Images(),
            new InMemoryJobCatalog(), new Achievements(), ZoneId.of("Europe/Paris"));

    private AccountId player;
    private AccountId other;

    @BeforeEach
    void players() {
        player = account("player", 0);
        other = account("other", 0);
        character(SHOWN, player, "Montree", false);
        character(new CharacterId(2), player, "Cachee", true);
        character(new CharacterId(3), account("master", 1), "Maitre", false);
    }

    @Test
    void showsWhatThePlayerWearsAndKnows() {
        equipment.add(new EquipmentRow(SHOWN, 6, CAP));
        equipment.add(new EquipmentRow(SHOWN, 2, RING));
        equipment.add(new EquipmentRow(SHOWN, 7, 12_345));
        jobs.add(new JobRow(SHOWN, InMemoryJobCatalog.MINER, 20, 0));
        jobs.add(new JobRow(SHOWN, InMemoryJobCatalog.FARMER, 60, 0));
        achievements.add(new AchievementRow(SHOWN, 1, Instant.parse("2026-12-24T23:30:00Z")));
        achievements.add(new AchievementRow(SHOWN, 2, Instant.parse("2026-12-26T12:00:00Z")));
        achievements.add(new AchievementRow(SHOWN, 999, Instant.parse("2026-12-27T12:00:00Z")));

        Profile profile = profiles.profile("montree").orElseThrow();

        assertThat(profile.character()).isEqualTo(new CharacterView("Montree", 8, 1, 50,
                new CharacterView.GuildLink(7, "Les Forts"), true));
        assertThat(profile.colors()).containsExactly(255, -1, 0);
        assertThat(profile.equipment()).containsExactly(new Equipped(2, RING, "Anneau", 5, ""),
                new Equipped(6, CAP, "Coiffe", 5, "items/16/1"));
        assertThat(profile.jobs()).containsExactly(new JobLevel(InMemoryJobCatalog.FARMER, "Paysan", 60),
                new JobLevel(InMemoryJobCatalog.MINER, "Mineur", 20));
        assertThat(profile.points()).isEqualTo(35);
        assertThat(profile.achievements()).isEqualTo(2);
        assertThat(profile.achievementCount()).isEqualTo(2);
        assertThat(profile.lastAchievements()).containsExactly(
                new Earned("Deuxième", 25, LocalDate.of(2026, 12, 26)),
                new Earned("Premier", 10, LocalDate.of(2026, 12, 25)));
    }

    @Test
    void aHiddenOrUnknownProfileSaysNothing() {
        assertThat(profiles.profile("Cachee")).isEmpty();
        assertThat(profiles.profile("Maitre")).isEmpty();
        assertThat(profiles.profile("Personne")).isEmpty();
    }

    @Test
    void thePlayerHidesAndShowsTheirProfileAtOnce() {
        assertThat(profiles.own(player)).containsExactlyInAnyOrder(new OwnProfile("Montree", false),
                new OwnProfile("Cachee", true));

        assertThat(profiles.hide(player, "Montree", true)).isTrue();
        assertThat(profiles.profile("Montree")).isEmpty();
        assertThat(source.hidden).containsExactly(SHOWN);

        assertThat(profiles.hide(player, "Montree", false)).isTrue();
        assertThat(profiles.profile("Montree")).isPresent();
        assertThat(source.hidden).isEmpty();
    }

    @Test
    void nobodyElseChangesIt() {
        assertThat(profiles.hide(other, "Montree", true)).isFalse();
        assertThat(profiles.profile("Montree")).isPresent();
        assertThat(source.hidden).isEmpty();
        assertThat(profiles.own(other)).isEmpty();
    }

    @Test
    void theLadderKeepsAHiddenCharacterWithoutALink() {
        LadderService ladder = new LadderService(community, new FixedExperience(), new InMemoryJobCatalog(),
                List::of);
        assertThat(ladder.characters(0, false, 1).results()).extracting(entry -> entry.character().name()
                + entry.character().profile()).containsExactly("Montreetrue", "Cacheefalse");
    }

    private void character(CharacterId id, AccountId account, String name, boolean hidden) {
        characters.add(new CharacterRow(id, account, name, 8, 1, 50, 1_000, List.of(255, -1, 0), hidden));
    }

    private AccountId account(String name, int gameMasterLevel) {
        return accounts.add(new AccountDraft(new Username(name), new PasswordHash("hash"), name,
                new SecretChallenge("", ""), gameMasterLevel)).id();
    }

    private static ItemTemplate item(int id, String name) {
        return new ItemTemplate(id, name, 16, ItemSuperType.HAT, 5, 1, 1, List.of(), ItemConditions.NONE,
                Optional.empty(), Optional.empty(), false);
    }

    private static final class Achievements implements AchievementCatalog {

        @Override
        public List<Achievement> all() {
            return List.of(new Achievement(1, 10, List.of(), 0, Map.of(), OptionalInt.empty()),
                    new Achievement(2, 25, List.of(), 0, Map.of(), OptionalInt.empty()));
        }

        @Override
        public Map<Integer, String> names() {
            return Map.of(1, "Premier", 2, "Deuxième", 999, "Retiré");
        }
    }

    private static final class Images implements EncyclopediaTexts {

        @Override
        public Optional<String> effect(int effectId, int min, int max) {
            return Optional.empty();
        }

        @Override
        public Optional<String> itemDescription(int itemId) {
            return Optional.empty();
        }

        @Override
        public Optional<String> monsterFamily(int monsterId) {
            return Optional.empty();
        }

        @Override
        public Optional<String> itemImage(int itemId) {
            return itemId == CAP ? Optional.of("items/16/1") : Optional.empty();
        }
    }
}
