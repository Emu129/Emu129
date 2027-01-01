package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.FightNotification;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Mark;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.spell.SpellAnimation;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.network.transport.RecordingSink;

/** Un piège ne se montre qu'au camp de son poseur, et à ceux d'en face qui l'ont découvert (EMU129-118). */
class TrapVisibilityTest {

    private static final SpellLevel SPELL = new SpellLevel(900, 1, 0, 0,
            new SpellLevel.CastRange(0, 0, false, false, false, false), 0, 0, false, SpellLevel.CastLimits.NONE,
            List.of(), List.of(), Set.of(), Set.of());
    private static final Mark CHALLENGER_TRAP = trap(FightTeam.CHALLENGERS, 100);
    private static final Mark DEFENDER_TRAP = trap(FightTeam.DEFENDERS, 200);
    private static final Mark GLYPH = new Mark(2, FightTeam.DEFENDERS, 300, Set.of(300), 0, 5, SPELL, false, 2);

    private final RecordingSink sink = new RecordingSink();
    private final SessionPlayerConnection connection = new SessionPlayerConnection(sink, () -> { }, Clock.systemUTC());

    private static Mark trap(FightTeam team, int cell) {
        return new Mark(team == FightTeam.CHALLENGERS ? 1 : 2, team, cell, Set.of(cell), 0, 7, SPELL, true, 1);
    }

    private List<String> zonesAfter(FightTeam team, Runnable actions) {
        connection.notify(new FightNotification.FightJoined(team, new FightPlaces(List.of(1), List.of(2)), 0,
                FightType.CHALLENGE));
        int before = sink.sent().size();
        actions.run();
        return sink.sent().subList(before, sink.sent().size()).stream()
                .filter(message -> message.contains("GDZ") || message.contains("GDC")).toList();
    }

    private void cast(SpellCasting.Event... events) {
        connection.notify(new FightNotification.SpellCast(1, 65, 1, 100, SpellCasting.Kind.NORMAL, 3,
                List.of(events), SpellAnimation.NONE));
    }

    @Test
    void eachTeamSeesItsOwnTrapsAndEveryGlyph() {
        Runnable placed = () -> cast(new SpellCasting.Event.MarkPlaced(CHALLENGER_TRAP),
                new SpellCasting.Event.MarkPlaced(DEFENDER_TRAP), new SpellCasting.Event.MarkPlaced(GLYPH));

        assertThat(zonesAfter(FightTeam.CHALLENGERS, placed)).containsExactly(
                "GA;999;1;GDZ|+100;0;7", "GA;999;1;GDC100;Haaaaaaaaz3005;", "GA;999;1;GDZ|+300;0;5");
        assertThat(zonesAfter(FightTeam.DEFENDERS, placed)).containsExactly(
                "GA;999;1;GDZ|+200;0;7", "GA;999;1;GDC200;Haaaaaaaaz3005;", "GA;999;1;GDZ|+300;0;5");
    }

    @Test
    void aDiscoveredTrapShowsToTheOtherTeamOnceAndLeavesTheirScreenWhenItGoesOff() {
        assertThat(zonesAfter(FightTeam.CHALLENGERS, () -> {
            cast(new SpellCasting.Event.MarkPlaced(DEFENDER_TRAP));
            cast(new SpellCasting.Event.MarkRevealed(DEFENDER_TRAP), new SpellCasting.Event.MarkRevealed(DEFENDER_TRAP));
            connection.notify(new FightNotification.MarksRemoved(List.of(DEFENDER_TRAP)));
            connection.notify(new FightNotification.MarksRemoved(List.of(DEFENDER_TRAP)));
        })).containsExactly("GA;999;1;GDZ|+200;0;7", "GA;999;1;GDC200;Haaaaaaaaz3005;", "GDZ|-200;0;7", "GDC200");
    }

    @Test
    void anUnseenTrapThatGoesOffRemovesNothing() {
        assertThat(zonesAfter(FightTeam.CHALLENGERS, () -> {
            cast(new SpellCasting.Event.MarkPlaced(DEFENDER_TRAP));
            connection.notify(new FightNotification.MarksRemoved(List.of(DEFENDER_TRAP)));
        })).isEmpty();
    }

    @Test
    void comingBackIntoAFightShowsTheMarksOfOnesTeam() {
        assertThat(zonesAfter(FightTeam.DEFENDERS, () -> connection.notify(
                new FightNotification.MarksShown(List.of(CHALLENGER_TRAP, DEFENDER_TRAP, GLYPH)))))
                .containsExactly("GDZ|+200;0;7", "GDC200;Haaaaaaaaz3005;", "GDZ|+300;0;5");
    }

    /** EMU129-457 : la mine saute après la marche, et rien n'en reste si le client a abandonné ce qu'il montrait. */
    @Test
    void aTrapThatGoesOffLeavesTheScreenAfterTheWalkThatLedToIt() {
        assertThat(zonesAfter(FightTeam.CHALLENGERS, () -> {
            cast(new SpellCasting.Event.MarkPlaced(CHALLENGER_TRAP));
            connection.notify(new FightNotification.TrapTriggered(
                    new SpellCasting.TrapTriggered(-1, CHALLENGER_TRAP, List.of())));
            connection.notify(new FightNotification.TurnEnded(-1, List.of()));
            connection.notify(new FightNotification.TurnEnded(1, List.of()));
        })).containsExactly("GA;999;1;GDZ|+100;0;7", "GA;999;1;GDC100;Haaaaaaaaz3005;",
                "GA;999;-1;GDZ|-100;0;7", "GA;999;-1;GDC100", "GDZ|-100;0;7", "GDC100");
    }

    @Test
    void aNewTrapOnTheSameCellStaysWhenTheTurnEnds() {
        assertThat(zonesAfter(FightTeam.CHALLENGERS, () -> {
            cast(new SpellCasting.Event.MarkPlaced(CHALLENGER_TRAP));
            connection.notify(new FightNotification.TrapTriggered(
                    new SpellCasting.TrapTriggered(-1, CHALLENGER_TRAP, List.of())));
            cast(new SpellCasting.Event.MarkPlaced(CHALLENGER_TRAP));
            connection.notify(new FightNotification.TurnEnded(1, List.of()));
        })).last().isEqualTo("GA;999;1;GDC100;Haaaaaaaaz3005;");
    }
}
