package fr.emu129.application.service.event;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase;
import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.Link;
import fr.emu129.application.port.in.event.BrowseEventsUseCase;
import fr.emu129.application.port.out.EventGuideSource;
import fr.emu129.domain.calendar.EventSchedule;
import fr.emu129.domain.calendar.WorldEvent;

/** Dit quand ont lieu les événements d'après leurs réglages du moment, et ce qu'on y trouve. */
public final class EventCalendarService implements BrowseEventsUseCase {

    private final WorldEvents events;
    private final EventGuideSource source;
    private final BrowseEncyclopediaUseCase encyclopedia;
    private final Map<WorldEvent, Content> contents = new ConcurrentHashMap<>();

    /** Ce qu'on trouve pendant un événement : cela ne change pas en cours de route. */
    private record Content(List<Link> monsters, List<Link> items, List<Visitor> visitors) {
    }

    public EventCalendarService(WorldEvents events, EventGuideSource source, BrowseEncyclopediaUseCase encyclopedia) {
        this.events = Objects.requireNonNull(events, "events");
        this.source = Objects.requireNonNull(source, "source");
        this.encyclopedia = Objects.requireNonNull(encyclopedia, "encyclopedia");
    }

    @Override
    public List<EventSheet> events() {
        LocalDate today = events.today();
        return events.schedules().entrySet().stream()
                .filter(entry -> entry.getValue().mode() != EventSchedule.Mode.OFF
                        || events.remaining(entry.getKey()).isPresent())
                .map(entry -> sheet(entry.getKey(), entry.getValue(), today))
                .sorted(Comparator.comparing(EventSheet::running).reversed()
                        .thenComparing(EventSheet::from, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(EventSheet::key))
                .toList();
    }

    private EventSheet sheet(WorldEvent event, EventSchedule schedule, LocalDate today) {
        boolean launched = events.remaining(event).isPresent();
        // Lancé hors de sa saison, il finit dans la journée ou presque : aucune date à annoncer.
        boolean seasonal = schedule.mode() == EventSchedule.Mode.AUTO && (!launched || schedule.runsOn(today));
        Content content = contents.computeIfAbsent(event, this::content);
        return new EventSheet(event.name().toLowerCase(Locale.ROOT), event.title(),
                launched || schedule.runsOn(today),
                seasonal ? schedule.season().start(today) : null, seasonal ? schedule.season().end(today) : null,
                content.monsters(), content.items(), content.visitors());
    }

    private Content content(WorldEvent event) {
        EventGuideSource.Guide guide = source.load(event);
        return new Content(
                guide.monsters().stream().flatMap(id -> encyclopedia.monster(id).stream())
                        .map(monster -> new Link(monster.id(), monster.name(), monster.image())).toList(),
                guide.items().stream().flatMap(id -> encyclopedia.item(id).stream())
                        .map(item -> new Link(item.id(), item.name(), item.image())).toList(),
                guide.visitors().stream()
                        .map(visitor -> new Visitor(visitor.name(), visitor.area(), visitor.x(), visitor.y())).toList());
    }
}
