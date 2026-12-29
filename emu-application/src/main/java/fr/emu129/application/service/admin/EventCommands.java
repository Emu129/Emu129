package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.success;

import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.event.EggHunts;
import fr.emu129.application.service.event.EventWanderers;
import fr.emu129.application.service.event.WorldEvents;
import fr.emu129.domain.calendar.EventSchedule;
import fr.emu129.domain.calendar.WorldEvent;

/** Commandes de la console sur les événements de l'année : lesquels ont lieu, en lancer un ou en couper un. */
public final class EventCommands implements ConsoleCommands {

    static final String SYNTAX = "EVENT LIST | <événement> <ON | OFF | AUTO>";
    private static final String USAGE = "Usage : " + SYNTAX;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM");

    private final WorldEvents events;
    private final EventWanderers wanderers;
    private final EggHunts hunts;

    public EventCommands(WorldEvents events, EventWanderers wanderers, EggHunts hunts) {
        this.events = Objects.requireNonNull(events, "events");
        this.wanderers = Objects.requireNonNull(wanderers, "wanderers");
        this.hunts = Objects.requireNonNull(hunts, "hunts");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(ConsoleCommand.of("EVENT", SYNTAX,
                "Événements de l'année : LIST dit lesquels ont lieu et où se tient leur monstre unique, leurs œufs ou leurs "
                        + "dragons ; ON et OFF en lancent ou en coupent un jusqu'au prochain démarrage, AUTO lui rend "
                        + "ses dates", this::event, "EVENEMENT"));
    }

    ConsoleReply event(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() == 1 && arguments.getFirst().equalsIgnoreCase("LIST")) {
            return success(events.schedules().entrySet().stream().sorted(Map.Entry.comparingByKey())
                    .map(entry -> describe(entry.getKey(), entry.getValue())).collect(Collectors.joining("\n"))
                    + wandering());
        }
        if (arguments.size() != 2) {
            return error(USAGE);
        }
        Optional<WorldEvent> event = WorldEvent.named(arguments.getFirst());
        if (event.isEmpty()) {
            return error("Événement inconnu : " + arguments.getFirst());
        }
        EventSchedule.Mode mode = switch (arguments.get(1).toUpperCase(Locale.ROOT)) {
            case "ON" -> EventSchedule.Mode.ON;
            case "OFF" -> EventSchedule.Mode.OFF;
            case "AUTO" -> EventSchedule.Mode.AUTO;
            default -> null;
        };
        if (mode == null) {
            return error(USAGE);
        }
        events.choose(event.get(), mode);
        return success(describe(event.get(), events.schedules().get(event.get())) + wandering());
    }

    private String describe(WorldEvent event, EventSchedule schedule) {
        String when = switch (schedule.mode()) {
            case ON -> "lancé à la main ou par les réglages";
            case OFF -> "coupé à la main ou par les réglages";
            case AUTO -> "du " + day(schedule.season().from()) + " au " + day(schedule.season().to());
        };
        return event.title() + " (" + event.name() + ") : " + (events.isRunning(event) ? "en cours" : "arrêté") + ", "
                + when + ".";
    }

    private String wandering() {
        return Stream.concat(wanderers.places().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(entry -> "\nMonstre " + entry.getKey() + " : carte " + entry.getValue()),
                hunts.progress().stream().map(line -> "\n" + line))
                .collect(Collectors.joining());
    }

    private static String day(MonthDay day) {
        return DAY.format(day);
    }
}
