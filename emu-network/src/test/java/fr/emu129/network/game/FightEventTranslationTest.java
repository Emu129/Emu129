package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.FightNotification;
import fr.emu129.domain.fight.Buff;
import fr.emu129.domain.fight.Element;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.Statistic;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.FightResponse;
import fr.emu129.protocol.outgoing.ServerMessage;

/** Ce que le client reçoit pour chaque effet de sort, chaque effet posé et chaque effet qui s'en va. */
class FightEventTranslationTest {

    private static final long SOURCE = 1;
    private static final long TARGET = 2;
    private static final int SPELL = 77;
    private static final int TURNS = 3;
    private static final int EFFECT_ID = 950;

    private final RecordingSink sink = new RecordingSink();
    private final SessionPlayerConnection connection = new SessionPlayerConnection(sink, () -> { }, Clock.systemUTC());

    private static Buff buff(Buff.Effect effect) {
        return new Buff(SOURCE, SPELL, new SpellEffect(EFFECT_ID, 11, 0, 13, TURNS, 0, "", AreaOfEffect.SINGLE_CELL),
                TURNS, effect);
    }

    private static List<String> encoded(ServerMessage... messages) {
        return List.of(messages).stream().map(ServerMessage::encode).toList();
    }

    private static ServerMessage shown(String param1, String param2, String param3) {
        return new FightResponse.BuffShown(EFFECT_ID, TARGET, param1, param2, param3, TURNS, SPELL);
    }

    private List<String> after(SpellCasting.Event event) {
        int before = sink.sent().size();
        connection.notify(new FightNotification.LastingEffectsTriggered(SOURCE, List.of(event)));
        return List.copyOf(sink.sent().subList(before, sink.sent().size()));
    }

    private List<String> afterAdding(Buff.Effect effect) {
        return after(new SpellCasting.Event.BuffAdded(TARGET, buff(effect)));
    }

    private List<String> afterEnding(Buff.Effect effect, boolean casterFell) {
        int before = sink.sent().size();
        connection.notify(new FightNotification.BuffsEnded(List.of(new Fight.EndedBuff(TARGET, buff(effect),
                casterFell))));
        return List.copyOf(sink.sent().subList(before, sink.sent().size()));
    }

    @Test
    void eachSpellEventHasItsPacket() {
        assertThat(after(new SpellCasting.Event.LifeChanged(TARGET, -12, Optional.of(Element.FIRE))))
                .isEqualTo(encoded(new FightResponse.LifeChanged(SOURCE, TARGET, -12, Optional.of(2))));
        assertThat(after(new SpellCasting.Event.LifeChanged(TARGET, 5, Optional.empty())))
                .isEqualTo(encoded(new FightResponse.LifeChanged(SOURCE, TARGET, 5, Optional.empty())));
        assertThat(after(new SpellCasting.Event.Died(TARGET)))
                .isEqualTo(encoded(new FightResponse.FighterDied(SOURCE, TARGET)));
        assertThat(after(new SpellCasting.Event.PointsDodged(TARGET, true, 2)))
                .isEqualTo(encoded(new FightResponse.PointsDodged(true, SOURCE, TARGET, 2)));
        assertThat(after(new SpellCasting.Event.PointsDodged(TARGET, false, 1)))
                .isEqualTo(encoded(new FightResponse.PointsDodged(false, SOURCE, TARGET, 1)));
        assertThat(after(new SpellCasting.Event.DamageReduced(TARGET, 8)))
                .isEqualTo(encoded(new FightResponse.DamageReduced(TARGET, 8)));
        assertThat(after(new SpellCasting.Event.StateRemoved(TARGET, 6)))
                .isEqualTo(encoded(new FightResponse.StateChanged(SOURCE, TARGET, 6, false)));
        assertThat(after(new SpellCasting.Event.BuffsRemoved(TARGET)))
                .isEqualTo(encoded(new FightResponse.BuffsRemoved(SOURCE, TARGET)));
        assertThat(after(new SpellCasting.Event.TurnSkipped(TARGET)))
                .isEqualTo(encoded(new FightResponse.TurnSkipped(SOURCE, TARGET)));
        assertThat(after(new SpellCasting.Event.Slid(TARGET, 210)))
                .isEqualTo(encoded(new FightResponse.FighterSlid(SOURCE, TARGET, 210)));
        assertThat(after(new SpellCasting.Event.Teleported(TARGET, 211)))
                .isEqualTo(encoded(new FightResponse.FighterTeleported(SOURCE, TARGET, 211)));
        assertThat(after(new SpellCasting.Event.Revealed(TARGET)))
                .isEqualTo(encoded(new FightResponse.Invisibility(SOURCE, TARGET, 0)));
        assertThat(after(new SpellCasting.Event.Carried(4, 5)))
                .isEqualTo(encoded(new FightResponse.FighterCarried(4, 5)));
        assertThat(after(new SpellCasting.Event.Thrown(4, 5, 212)))
                .isEqualTo(encoded(new FightResponse.FighterThrown(4, 212)));
        assertThat(after(new SpellCasting.Event.KamasStolen(SOURCE, TARGET, 50))).isEmpty();
    }

    @Test
    void theCardsOfAnEcaflipAreToldInTheChat() {
        assertThat(after(new SpellCasting.Event.CardDrawn("Rawz", List.of(1, 4, 1))))
                .isEqualTo(encoded(new ChatResponse.ServerNotice(
                        "Rawz pioche : Coeur. Main : Coeur, Trèfle, Coeur (paire).", "888888")));
        assertThat(after(new SpellCasting.Event.HandPlayed("Rawz", List.of(2, 3))))
                .isEqualTo(encoded(new ChatResponse.ServerNotice(
                        "Rawz joue ses cartes. Main : Pique, Carreau (aucune combinaison).", "888888")));
        assertThat(after(new SpellCasting.Event.HandPlayed("Rawz", List.of())))
                .isEqualTo(encoded(new ChatResponse.ServerNotice("Rawz joue ses cartes. Main vide.", "888888")));
    }

    @Test
    void aRefreshedListComesFromItsOwner() {
        assertThat(after(new SpellCasting.Event.BuffsRefreshed(TARGET, List.of())))
                .isEqualTo(encoded(new FightResponse.BuffsRemoved(TARGET, TARGET)));
    }

    @Test
    void aNewBonusIsAnnouncedThenListedWithItsAbsoluteValue() {
        assertThat(afterAdding(new Buff.Effect.Modifier(Statistic.ACTION_POINTS, -2))).isEqualTo(encoded(
                new FightResponse.StatChanged(EFFECT_ID, SOURCE, TARGET, -2, TURNS), shown("2", "", "13")));
    }

    @Test
    void aBonusShownAgainToAReturningPlayerIsOnlyListed() {
        connection.notify(new FightNotification.BuffsShown(Map.of(TARGET,
                List.of(buff(new Buff.Effect.Modifier(Statistic.ACTION_POINTS, 2))))));

        assertThat(sink.sent()).isEqualTo(encoded(shown("2", "", "13")));
    }

    @Test
    void statesInvisibilityAndAppearanceAreShownBeforeTheEffectIsListed() {
        assertThat(afterAdding(new Buff.Effect.State(6))).isEqualTo(encoded(
                new FightResponse.StateChanged(SOURCE, TARGET, 6, true), shown("11", "", "6")));
        assertThat(afterAdding(new Buff.Effect.Invisible())).isEqualTo(encoded(
                new FightResponse.Invisibility(SOURCE, TARGET, TURNS), shown("11", "", "13")));
        assertThat(afterAdding(new Buff.Effect.Appearance(8010, 90))).isEqualTo(encoded(
                new FightResponse.AppearanceChanged(SOURCE, TARGET, 90, 8010, TURNS), shown("11", "", "8010")));
    }

    @Test
    void eachLastingEffectListsItsOwnValues() {
        assertThat(afterAdding(new Buff.Effect.Armor(20, Set.of(Element.FIRE), FighterStats.NONE)))
                .isEqualTo(encoded(shown("20", "", "13")));
        assertThat(afterAdding(new Buff.Effect.Reflect(4))).isEqualTo(encoded(shown("4", "", "13")));
        assertThat(afterAdding(new Buff.Effect.Poison(Optional.of(Element.AIR), FighterStats.NONE)))
                .isEqualTo(encoded(shown("11", "", "13")));
        assertThat(afterAdding(new Buff.Effect.CasterLifePoison(Element.FIRE)))
                .isEqualTo(encoded(shown("11", "", "13")));
        assertThat(afterAdding(new Buff.Effect.DamageMultiplier(2))).isEqualTo(encoded(shown("2", "", "13")));
        assertThat(afterAdding(new Buff.Effect.Taming(30))).isEqualTo(encoded(shown("30", "", "13")));
        assertThat(afterAdding(new Buff.Effect.SoulCapture(31))).isEqualTo(encoded(shown("31", "", "13")));
        assertThat(afterAdding(new Buff.Effect.Erosion(32))).isEqualTo(encoded(shown("32", "", "13")));
        assertThat(afterAdding(new Buff.Effect.SpellBoost(141, 9))).isEqualTo(encoded(shown("141", "", "13")));
        assertThat(afterAdding(new Buff.Effect.Dodge(33, 1))).isEqualTo(encoded(shown("33", "", "13")));
        assertThat(afterAdding(new Buff.Effect.SpellReflection(5, 100))).isEqualTo(encoded(shown("11", "5", "13")));
        assertThat(afterAdding(new Buff.Effect.Sacrifice())).isEqualTo(encoded(shown("11", "", "13")));
        assertThat(afterAdding(new Buff.Effect.WeaponMastery(6, 25))).isEqualTo(encoded(shown("11", "", "13")));
        assertThat(afterAdding(new Buff.Effect.ActionPointPoison(1, 14, 50)))
                .isEqualTo(encoded(shown("1", "14", "13")));
        assertThat(afterAdding(new Buff.Effect.Gamble(34, 2, 3))).isEqualTo(encoded(shown("2", "3", "34")));
        assertThat(afterAdding(new Buff.Effect.FixedRolls(true))).isEqualTo(encoded(shown("11", "", "13")));
        assertThat(afterAdding(new Buff.Effect.HealOnAttack(35))).isEqualTo(encoded(shown("11", "", "35")));
        assertThat(afterAdding(new Buff.Effect.TriggeredSpell(142, 4))).isEqualTo(encoded(shown("142", "4", "13")));
        assertThat(afterAdding(new Buff.Effect.Punishment(118, 200, 2))).isEqualTo(encoded(shown("118", "200", "2")));
    }

    @Test
    void anEndingEffectTakesAwayWhatTheClientCannotRemoveAlone() {
        assertThat(afterEnding(new Buff.Effect.State(6), false))
                .isEqualTo(encoded(new FightResponse.StateChanged(TARGET, TARGET, 6, false)));
        assertThat(afterEnding(new Buff.Effect.Invisible(), false))
                .isEqualTo(encoded(new FightResponse.Invisibility(SOURCE, TARGET, 0)));
        assertThat(afterEnding(new Buff.Effect.Appearance(8010, 90), false))
                .isEqualTo(encoded(new FightResponse.AppearanceChanged(TARGET, TARGET, 90, 90, 0)));
        assertThat(afterEnding(new Buff.Effect.Reflect(4), true)).isEmpty();
    }

    @Test
    void pointsComeBackOnlyWhenTheCasterFellBeforeTheEnd() {
        assertThat(afterEnding(new Buff.Effect.Modifier(Statistic.ACTION_POINTS, 2), true))
                .isEqualTo(encoded(new FightResponse.PointsChanged(101, TARGET, TARGET, -2)));
        assertThat(afterEnding(new Buff.Effect.Modifier(Statistic.ACTION_POINTS, -2), true))
                .isEqualTo(encoded(new FightResponse.PointsChanged(111, TARGET, TARGET, 2)));
        assertThat(afterEnding(new Buff.Effect.Modifier(Statistic.MOVEMENT_POINTS, 1), true))
                .isEqualTo(encoded(new FightResponse.PointsChanged(127, TARGET, TARGET, -1)));
        assertThat(afterEnding(new Buff.Effect.Modifier(Statistic.MOVEMENT_POINTS, -1), true))
                .isEqualTo(encoded(new FightResponse.PointsChanged(128, TARGET, TARGET, 1)));

        assertThat(afterEnding(new Buff.Effect.Modifier(Statistic.ACTION_POINTS, 2), false)).isEmpty();
        assertThat(afterEnding(new Buff.Effect.Modifier(Statistic.ACTION_POINTS, 0), true)).isEmpty();
        assertThat(afterEnding(new Buff.Effect.Modifier(Statistic.STRENGTH, 20), true)).isEmpty();
    }
}
