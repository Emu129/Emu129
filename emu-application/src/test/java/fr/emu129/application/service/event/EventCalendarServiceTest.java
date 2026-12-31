package fr.emu129.application.service.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.MonthDay;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.Link;
import fr.emu129.application.port.in.event.BrowseEventsUseCase.EventSheet;
import fr.emu129.application.port.in.event.BrowseEventsUseCase.Visitor;
import fr.emu129.application.port.out.EncyclopediaSource.GradeRow;
import fr.emu129.application.port.out.EncyclopediaSource.ItemRow;
import fr.emu129.application.port.out.EncyclopediaSource.ItemTypeRow;
import fr.emu129.application.port.out.EncyclopediaSource.MonsterRow;
import fr.emu129.application.port.out.EncyclopediaSource.Snapshot;
import fr.emu129.application.port.out.EncyclopediaTexts;
import fr.emu129.application.port.out.EventGuideSource;
import fr.emu129.application.service.encyclopedia.EncyclopediaService;
import fr.emu129.domain.calendar.EventSchedule;
import fr.emu129.domain.calendar.EventSchedule.Mode;
import fr.emu129.domain.calendar.EventSeason;
import fr.emu129.domain.calendar.WorldEvent;

class EventCalendarServiceTest {

    private static final int MINOTOBALL = 2819;
    private static final int GIFT = 6962;

    private final WorldEvents events = new WorldEvents(Map.of(
            WorldEvent.HALLOWEEN, season(MonthDay.of(10, 20), MonthDay.of(11, 3)),
            WorldEvent.CHRISTMAS, season(MonthDay.of(12, 1), MonthDay.of(1, 6))),
            Clock.fixed(Instant.parse("2026-12-29T12:00:00Z"), ZoneOffset.UTC), new ManualFightScheduler());
    private final EventCalendarService calendar = new EventCalendarService(events, this::guide,
            new EncyclopediaService(this::world, new NoTexts()));

    private static EventSchedule season(MonthDay from, MonthDay to) {
        return new EventSchedule(Mode.AUTO, new EventSeason(from, to));
    }

    private EventGuideSource.Guide guide(WorldEvent event) {
        return event == WorldEvent.CHRISTMAS
                ? new EventGuideSource.Guide(List.of(MINOTOBALL, 9999), List.of(GIFT, 9999),
                        List.of(new EventGuideSource.VisitorRow("Félix Nowel", "Astrub", 5, -18)))
                : new EventGuideSource.Guide(List.of(), List.of(), List.of());
    }

    private Snapshot world() {
        GradeRow grade = new GradeRow(1, 400, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1);
        return new Snapshot(List.of(new MonsterRow(MINOTOBALL, "Minotoboule de Nowel", 1254, 0, 0, List.of(grade))),
                List.of(new ItemTypeRow(89, 9, "Cadeau")),
                List.of(new ItemRow(GIFT, "Cadeau Dofusien", 89, 1, 1, 0, "", List.of())), List.of(), List.of(),
                List.of(), Map.of(), List.of(), List.of());
    }

    @Test
    void theEventUnderWayComesFirstThenTheNext() {
        assertThat(calendar.events())
                .extracting(EventSheet::key, EventSheet::running, EventSheet::from, EventSheet::until)
                .containsExactly(
                        tuple("christmas", true, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 6)),
                        tuple("halloween", false, LocalDate.of(2027, 10, 20), LocalDate.of(2027, 11, 3)));
    }

    @Test
    void anEventTellsWhatTheEncyclopediaKnowsOfIt() {
        EventSheet christmas = calendar.events().getFirst();
        assertThat(christmas.name()).isEqualTo("Nowel");
        assertThat(christmas.monsters()).extracting(Link::id, Link::name)
                .containsExactly(tuple(MINOTOBALL, "Minotoboule de Nowel"));
        assertThat(christmas.items()).extracting(Link::id, Link::name)
                .containsExactly(tuple(GIFT, "Cadeau Dofusien"));
        assertThat(christmas.visitors()).containsExactly(new Visitor("Félix Nowel", "Astrub", 5, -18));
    }

    @Test
    void anEventCutOrForcedByAGameMasterShowsAtOnce() {
        events.choose(WorldEvent.CHRISTMAS, Mode.OFF);
        events.choose(WorldEvent.HALLOWEEN, Mode.ON);
        assertThat(calendar.events())
                .extracting(EventSheet::key, EventSheet::running, EventSheet::from, EventSheet::until)
                .containsExactly(tuple("halloween", true, null, null));
    }

    @Test
    void anEventLaunchedForAWhileShowsWithoutDates() {
        events.choose(WorldEvent.HALLOWEEN, Mode.OFF);
        events.launch(WorldEvent.HALLOWEEN, Duration.ofHours(1));
        events.launch(WorldEvent.CHRISTMAS, Duration.ofHours(1));
        assertThat(calendar.events())
                .extracting(EventSheet::key, EventSheet::running, EventSheet::from, EventSheet::until)
                .containsExactly(tuple("halloween", true, null, null),
                        tuple("christmas", true, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 6)));
    }

    private static final class NoTexts implements EncyclopediaTexts {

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
            return Optional.empty();
        }
    }
}
