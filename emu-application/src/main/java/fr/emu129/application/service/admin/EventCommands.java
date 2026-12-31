package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.success;

import java.time.Duration;
import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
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

    static final String SYNTAX = "EVENT LIST | <événement ou numéro> <secondes | ON | OFF | AUTO>";
    private static final String USAGE = "Usage : " + SYNTAX;
    private static final Pattern NUMBER = Pattern.compile("-?\\d+");
    private static final Duration LONGEST = Duration.ofDays(30);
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
                "Événements de l'année : LIST donne leurs numéros, dit lesquels ont lieu et où se tient leur monstre "
                        + "unique, leurs œufs ou leurs dragons ; un nombre de secondes en lance un pour ce temps ; ON et "
                        + "OFF en lancent ou en coupent un jusqu'au prochain démarrage, AUTO lui rend ses dates",
                this::event, "EVENEMENT"));
    }

    ConsoleReply event(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() == 1 && arguments.getFirst().equalsIgnoreCase("LIST")) {
            return success(events.schedules().entrySet().stream()
                    .sorted(Comparator.comparingInt(entry -> entry.getKey().number()))
                    .map(entry -> describe(entry.getKey(), entry.getValue())).collect(Collectors.joining("\n"))
                    + wandering());
        }
        if (arguments.size() < 2) {
            return error(USAGE);
        }
        String name = String.join(" ", arguments.subList(0, arguments.size() - 1));
        Optional<WorldEvent> event = WorldEvent.named(name);
        if (event.isEmpty()) {
            return error("Événement inconnu : " + name + ". EVENT LIST donne leurs numéros.");
        }
        if (NUMBER.matcher(arguments.getLast()).matches()) {
            return launch(event.get(), arguments.getLast());
        }
        EventSchedule.Mode mode = switch (arguments.getLast().toUpperCase(Locale.ROOT)) {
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

    private ConsoleReply launch(WorldEvent event, String wanted) {
        // Au-delà de dix chiffres, un nombre dépasse de toute façon la durée permise.
        long seconds = wanted.length() > 10 ? Long.MAX_VALUE : Long.parseLong(wanted);
        if (seconds <= 0 || seconds > LONGEST.toSeconds()) {
            return error("Durée invalide : " + wanted + ". Il faut de 1 à " + LONGEST.toSeconds() + " secondes.");
        }
        events.launch(event, Duration.ofSeconds(seconds));
        return success(describe(event, events.schedules().get(event)) + wandering());
    }

    private String describe(WorldEvent event, EventSchedule schedule) {
        String when = switch (schedule.mode()) {
            case ON -> "lancé à la main ou par les réglages";
            case OFF -> "coupé à la main ou par les réglages";
            case AUTO -> "du " + day(schedule.season().from()) + " au " + day(schedule.season().to());
        };
        String launched = events.remaining(event).map(left -> "lancé pour encore " + time(left) + ", sinon ").orElse("");
        return event.number() + ". " + event.title() + " (" + event.name() + ") : "
                + (events.isRunning(event) ? "en cours" : "arrêté") + ", " + launched + when + ".";
    }

    private String wandering() {
        return Stream.concat(wanderers.places().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(entry -> "\nMonstre " + entry.getKey() + " : carte " + entry.getValue()),
                hunts.progress().stream().map(line -> "\n" + line))
                .collect(Collectors.joining());
    }

    /** Un temps lisible : « 1 h 5 min 3 s », sans ce qui vaut zéro. */
    private static String time(Duration time) {
        Duration left = time.plusMillis(999);
        String text = part(left.toHours(), "h") + part(left.toMinutesPart(), "min") + part(left.toSecondsPart(), "s");
        return text.strip();
    }

    private static String part(long amount, String unit) {
        return amount == 0 ? "" : amount + " " + unit + " ";
    }

    private static String day(MonthDay day) {
        return DAY.format(day);
    }
}
