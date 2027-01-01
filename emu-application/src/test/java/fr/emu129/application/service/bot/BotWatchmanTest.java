package fr.emu129.application.service.bot;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryBotAnomalies;
import fr.emu129.application.fake.InMemoryCombatData;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bot.BotAction;
import fr.emu129.domain.bot.BotAnomaly;
import fr.emu129.domain.bot.BotWatch;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.SpellAnimation;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Un bot de niveau 20 sur la carte 7411, contre un bouftou de niveau 18. */
class BotWatchmanTest {

    private static final CharacterId BOT = new CharacterId(1_900_000_001L);
    private static final int MAP = 7411;
    private static final MapPosition PLACE = new MapPosition(MAP, 100);
    private static final MonsterTemplate GOBBALL = new MonsterTemplate(101, "Bouftou", 1, "-1,-1,-1", List.of(18));
    private static final BotWatch ON = new BotWatch(true, 20, false, 5);

    private final TestClock clock = new TestClock();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final BotAnomalies anomalies = new BotAnomalies(new InMemoryBotAnomalies());
    private final List<BotInspector.Finding> findings = new ArrayList<>();
    private final List<CharacterId> inspectors = new ArrayList<>();
    private final InMemoryCombatData combatData = new InMemoryCombatData();
    private final BotWatchman watchman = new BotWatchman(presence, bot -> {
        inspectors.add(bot);
        return findings;
    }, anomalies, combatData, clock);
    private final PlayerCharacter character = new CharacterDraft(new AccountId(BOT.value()), new CharacterName("Curieuse"),
            Breed.IOP, Gender.FEMALE, new Level(20), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(0), PLACE).withId(BOT);

    @BeforeEach
    void arrive() {
        presence.place(new OnlinePlayer(character, Orientation.DEFAULT, new RecordingConnection(), false));
        watchman.obey(ON);
        watchman.arrived(BOT, "Curieuse", "Combat");
    }

    private Fighter bot() {
        return new Fighter(BOT.value(), FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE), 20, 100, 90,
                90, 6, 3, 0, Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
    }

    private static Fighter gobball() {
        return new Fighter(-1, FightTeam.DEFENDERS, new Combatant.Monster(GOBBALL, 1), 18, 101, 50, 50, 6, 3, 0,
                Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
    }

    private void gobballIsWorth(int experience) {
        combatData.save(GOBBALL.id(), List.of(new MonsterGradeStats(GOBBALL.id(), 1, 18, 50, 6, 3, 0, experience,
                new MonsterGradeStats.MonsterCharacteristics(0, 0, 0, 0, 0), Resistances.NONE, List.of())));
    }

    private void startFight() {
        watchman.hear(BOT, new FightNotification.FightJoined(FightTeam.CHALLENGERS, new FightPlaces(List.of(1), List.of(2)),
                45_000, FightType.PVM));
        watchman.hear(BOT, new FightNotification.FightStarted(List.of(bot(), gobball()), List.of(BOT.value(), -1L)));
    }

    private void endFight(FightType type, boolean won, FightRewards.Reward reward) {
        endFight(type, won, reward, true);
    }

    private void endFight(FightType type, boolean won, FightRewards.Reward reward, boolean rewarded) {
        watchman.hear(BOT, new FightNotification.FightEnded(1_000, 0, 3, BOT.value(), type, List.of(
                new FightNotification.FightResult(bot(), won, 1_000, 1_500, 2_000, false, reward, Optional.empty()),
                new FightNotification.FightResult(gobball(), !won, 0, 0, 0, false, FightRewards.Reward.NONE,
                        Optional.empty())), Optional.empty(), rewarded));
    }

    private void cast(int spell, SpellCasting.Kind kind, boolean effective) {
        watchman.hear(BOT, new FightNotification.SpellCast(BOT.value(), spell, 3, 101, kind, 4,
                effective ? List.of(new SpellCasting.Event.Died(-1)) : List.of(), SpellAnimation.NONE));
    }

    private List<String> subjects(BotAnomaly.Kind kind) {
        return anomalies.all().stream().filter(anomaly -> anomaly.kind() == kind).map(BotAnomaly::subject).toList();
    }

    @Test
    void theJournalKeepsTheLastActionsOnly() {
        assertThat(watchman.journalOf("curieuse")).singleElement().satisfies(action -> {
            assertThat(action.kind()).isEqualTo(BotAction.Kind.ARRIVAL);
            assertThat(action.place()).isEqualTo(PLACE);
            assertThat(action.at()).isEqualTo(clock.instant());
        });
        for (int cell = 1; cell <= 30; cell++) {
            watchman.walked(BOT, "vers la cellule " + cell, true);
        }
        assertThat(watchman.journalOf("Curieuse")).hasSize(20).last().extracting(BotAction::target)
                .isEqualTo("vers la cellule 30");
        assertThat(watchman.journalOf("Inconnue")).isEmpty();
        watchman.left(BOT);
        assertThat(watchman.journalOf("Curieuse")).isEmpty();
    }

    @Test
    void switchedOffItKeepsNothing() {
        watchman.obey(BotWatch.DEFAULT);
        assertThat(watchman.journalOf("Curieuse")).isEmpty();
        for (int time = 0; time < 20; time++) {
            watchman.soughtExit(BOT, false, false);
        }
        startFight();
        watchman.lookAround(BOT, MAP, clock.instant());
        watchman.failed(BOT, "tour", new IllegalStateException("oops"));
        clock.advance(Duration.ofHours(1));
        watchman.checkFight(BOT, MAP, clock.instant());
        assertThat(anomalies.all()).isEmpty();
        assertThat(inspectors).isEmpty();
        assertThat(watchman.journalOf("Curieuse")).isEmpty();
    }

    @Test
    void aBotThatFindsNoWayOutIsStuck() {
        for (int time = 1; time < BotWatchman.STUCK_TRIES; time++) {
            watchman.soughtExit(BOT, false, false);
        }
        watchman.soughtExit(BOT, false, true);
        assertThat(anomalies.all()).as("only wheat growing back around it").isEmpty();
        for (int time = 0; time < BotWatchman.STUCK_TRIES; time++) {
            watchman.soughtExit(BOT, false, false);
        }
        assertThat(anomalies.all()).singleElement().satisfies(anomaly -> {
            assertThat(anomaly.kind()).isEqualTo(BotAnomaly.Kind.STUCK);
            assertThat(anomaly.subject()).isEqualTo("map:7411");
            assertThat(anomaly.extract()).contains("carte 7411 cellule 100", "Marche vers une autre carte : aucun chemin");
        });
    }

    @Test
    void aFightWithoutNewsIsFrozenAndReportedOnce() {
        startFight();
        clock.advance(BotFightWatch.LONGEST_SILENCE);
        watchman.checkFight(BOT, MAP, clock.instant());
        assertThat(anomalies.all()).isEmpty();
        clock.advance(Duration.ofSeconds(1));
        watchman.checkFight(BOT, MAP, clock.instant());
        watchman.checkFight(BOT, MAP, clock.instant());
        assertThat(anomalies.all()).singleElement().satisfies(anomaly -> {
            assertThat(anomaly.kind()).isEqualTo(BotAnomaly.Kind.FROZEN_FIGHT);
            assertThat(anomaly.summary()).contains("Bouftou (101)");
            assertThat(anomaly.occurrences()).isEqualTo(1);
        });
    }

    @Test
    void aFinishedFightIsNotFrozen() {
        startFight();
        endFight(FightType.PVM, true, new FightRewards.Reward(50, 10, Map.of(384, 2)));
        clock.advance(Duration.ofHours(1));
        watchman.checkFight(BOT, MAP, clock.instant());
        startFight();
        watchman.hear(BOT, new FightNotification.FightLeft());
        clock.advance(Duration.ofHours(1));
        watchman.checkFight(BOT, MAP, clock.instant());
        assertThat(anomalies.all()).isEmpty();
        assertThat(watchman.journalOf("Curieuse")).extracting(BotAction::result)
                .contains("victoire, 50 points d'expérience, 10 kamas, 2 objets", "abandon");
    }

    @Test
    void aFightThatNeverEndsIsReportedOnce() {
        startFight();
        for (int round = 1; round <= BotFightWatch.ENDLESS_ROUNDS + 1; round++) {
            if (round == BotFightWatch.ENDLESS_ROUNDS) {
                assertThat(anomalies.all()).isEmpty();
            }
            watchman.hear(BOT, new FightNotification.TurnStarted(BOT.value(), 30_000, round));
        }
        assertThat(anomalies.all()).singleElement().satisfies(anomaly -> {
            assertThat(anomaly.kind()).isEqualTo(BotAnomaly.Kind.ENDLESS_FIGHT);
            assertThat(anomaly.occurrences()).isEqualTo(1);
        });
    }

    @Test
    void aSpellThatNeverDoesAnythingIsSuspect() {
        startFight();
        cast(12, SpellCasting.Kind.NORMAL, true);
        for (int time = 0; time < BotWatchman.EMPTY_CASTS; time++) {
            cast(12, SpellCasting.Kind.NORMAL, false);
            cast(13, SpellCasting.Kind.CRITICAL_FAILURE, false);
            cast(14, SpellCasting.Kind.CRITICAL_HIT, false);
        }
        assertThat(subjects(BotAnomaly.Kind.SPELL_WITHOUT_EFFECT)).containsExactly("spell:14");
    }

    @Test
    void absurdGainsAreReported() {
        startFight();
        endFight(FightType.PVM, false, FightRewards.Reward.NONE);
        endFight(FightType.CHALLENGE, true, FightRewards.Reward.NONE);
        assertThat(anomalies.all()).isEmpty();
        List<FightRewards.Reward> absurd = List.of(new FightRewards.Reward(20_001, 0, Map.of()),
                new FightRewards.Reward(1, 18_001, Map.of()), new FightRewards.Reward(1, 0, Map.of(384, 101)));
        for (int count = 1; count <= absurd.size(); count++) {
            endFight(FightType.PVM, true, absurd.get(count - 1));
            assertThat(anomalies.all()).singleElement().extracting(BotAnomaly::occurrences).isEqualTo((long) count);
        }
        endFight(FightType.PVM, true, new FightRewards.Reward(20_000, 18_000, Map.of(384, 100)));
        assertThat(anomalies.all()).singleElement().extracting(BotAnomaly::occurrences).isEqualTo(3L);
        endFight(FightType.PVM, false, new FightRewards.Reward(1, 0, Map.of()));
        assertThat(anomalies.all()).singleElement().extracting(BotAnomaly::occurrences).isEqualTo(4L);
        assertThat(subjects(BotAnomaly.Kind.INCOHERENT_GAINS)).containsExactly("monsters:Bouftou (101)");
    }

    @Test
    void severalVictoriesInARowWithoutExperienceAreReported() {
        gobballIsWorth(50);
        startFight();
        FightRewards.Reward useful = new FightRewards.Reward(5, 0, Map.of());
        for (FightRewards.Reward reward : List.of(FightRewards.Reward.NONE, FightRewards.Reward.NONE, useful,
                FightRewards.Reward.NONE, FightRewards.Reward.NONE)) {
            endFight(FightType.PVM, true, reward);
        }
        assertThat(anomalies.all()).isEmpty();
        endFight(FightType.PVM, true, FightRewards.Reward.NONE);
        assertThat(subjects(BotAnomaly.Kind.INCOHERENT_GAINS)).containsExactly("experience:Bouftou (101)");
    }

    @Test
    void victoriesThatPromisedNothingAreNot() {
        gobballIsWorth(50);
        startFight();
        for (int time = 0; time < 5; time++) {
            endFight(FightType.PVM, true, FightRewards.Reward.NONE, false);
        }
        assertThat(anomalies.all()).as("a floor of the tower gives no experience").isEmpty();
    }

    @Test
    void monstersWorthNothingAreNotAnAnomaly() {
        gobballIsWorth(0);
        startFight();
        for (int time = 0; time < BotWatchman.FIGHTS_WITHOUT_EXPERIENCE; time++) {
            endFight(FightType.PVM, true, FightRewards.Reward.NONE);
        }
        assertThat(anomalies.all()).isEmpty();
    }

    @Test
    void theSameServerErrorIsCountedNotRepeated() {
        for (int time = 0; time < 3; time++) {
            watchman.failed(BOT, "tour", new IllegalStateException("essai " + time));
        }
        watchman.failed(BOT, "tour", new IllegalArgumentException("autre"));
        assertThat(anomalies.all()).hasSize(2).first().satisfies(anomaly -> {
            assertThat(anomaly.subject())
                    .isEqualTo("error:IllegalStateException@BotWatchmanTest.theSameServerErrorIsCountedNotRepeated");
            assertThat(anomaly.occurrences()).isEqualTo(3);
            assertThat(anomaly.summary()).contains("essai 0");
        });
    }

    @Test
    void aMapIsInspectedFromTimeToTimeByOneOfThem() {
        findings.add(new BotInspector.Finding("npc:12", "Kerub", true, "a répondu"));
        findings.add(new BotInspector.Finding("zaap:7411", "Zaap", false, "la liste ne s'ouvre pas"));
        watchman.lookAround(BOT, MAP, clock.instant());
        watchman.lookAround(BOT, MAP, clock.instant());
        assertThat(inspectors).hasSize(1);
        assertThat(subjects(BotAnomaly.Kind.NO_ANSWER)).containsExactly("zaap:7411");
        clock.advance(Duration.ofHours(6));
        watchman.lookAround(BOT, MAP, clock.instant());
        assertThat(inspectors).hasSize(2);
    }

    @Test
    void aPassageMustLeadSomewhere() {
        watchman.changedMap(BOT, PLACE, new MapPosition(7412, 5), true);
        assertThat(anomalies.all()).isEmpty();
        watchman.changedMap(BOT, PLACE, new MapPosition(7412, 6), false);
        assertThat(subjects(BotAnomaly.Kind.NO_ANSWER)).containsExactly("passage:7411>7412");
    }

    @Test
    void onlyTheLatestAnomaliesAreKept() {
        for (int number = 0; number <= BotAnomalies.MAX_KEPT; number++) {
            watchman.report(BOT, BotAnomaly.Kind.STUCK, "map:" + number, "");
            clock.advance(Duration.ofSeconds(1));
        }
        assertThat(subjects(BotAnomaly.Kind.STUCK)).hasSize(BotAnomalies.MAX_KEPT).doesNotContain("map:0")
                .contains("map:1", "map:" + BotAnomalies.MAX_KEPT);
    }
}
