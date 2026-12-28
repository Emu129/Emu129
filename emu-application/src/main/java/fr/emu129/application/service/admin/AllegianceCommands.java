package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.number;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.alignment.HonourGrades;
import fr.emu129.domain.alignment.Specialization;
import fr.emu129.domain.character.PlayerCharacter;

/**
 * Commandes de la console sur le camp d'un personnage (toi par défaut, sinon par son nom, en jeu ou non) : le lui
 * faire rejoindre, fixer son grade, son honneur, son déshonneur, son niveau d'alignement et sa spécialisation.
 */
public final class AllegianceCommands implements ConsoleCommands {

    static final String ALIGN_USAGE = "Usage : ALIGN <INFO|0 neutre|1 Bonta|2 Brâkmar|3 mercenaire> [personnage]";
    static final String GRADE_USAGE = "Usage : GRADE <1 à " + HonourGrades.MAX_GRADE + "|UP|DOWN> [personnage]";
    private static final int LAST_SPECIALIZATION = 40;

    private final Allegiances allegiances;
    private final Progressions progressions;

    public AllegianceCommands(Allegiances allegiances, Progressions progressions) {
        this.allegiances = Objects.requireNonNull(allegiances, "allegiances");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("ALIGN", "ALIGN <camp|INFO> [personnage]",
                        "faire rejoindre un camp (0 neutre, 1 Bonta, 2 Brâkmar, 3 mercenaire), où il repart de zéro ; INFO : "
                        + "voir son camp, son grade et son honneur", this::align, "ALIGNEMENT"),
                ConsoleCommand.of("GRADE", "GRADE <1 à 10|UP|DOWN> [personnage]",
                        "changer le grade d'un personnage aligné (UP : un de plus, DOWN : un de moins)", this::grade),
                ConsoleCommand.of("HONOUR", "HONOUR <points> [personnage]",
                        "fixer l'honneur d'un personnage aligné (0 à 18000), donc son grade", this::honour, "HONNEUR"),
                ConsoleCommand.of("DISGRACE", "DISGRACE <points> [personnage]",
                        "fixer le déshonneur d'un personnage aligné, pour essayer ses sanctions", this::disgrace,
                        "DESHONNEUR"),
                ConsoleCommand.of("ALIGNLEVEL", "ALIGNLEVEL <niveau> [personnage]",
                        "fixer le niveau d'alignement d'un personnage aligné (0 à 100)", this::level),
                ConsoleCommand.of("SPECIALIZATION", "SPECIALIZATION <numéro> [personnage]",
                        "fixer la spécialisation d'un personnage aligné, par son numéro du client (Bonta 1 à 17, "
                        + "Brâkmar 18 à 33)", this::specialization, "SPECIALISATION"));
    }

    /** ALIGN &lt;camp&gt; [personnage] : rejoindre ce camp, comme chez son recruteur ; ALIGN INFO : voir le sien. */
    ConsoleReply align(OnlinePlayer admin, List<String> arguments) {
        if (!arguments.isEmpty() && arguments.size() <= 2 && arguments.getFirst().equalsIgnoreCase("INFO")) {
            return target(admin, arguments.subList(1, arguments.size()))
                    .map(target -> success(describe(target))).orElseGet(() -> notFound(arguments.get(1)));
        }
        Optional<Alignment> alignment = arguments.isEmpty() || arguments.size() > 2 ? Optional.empty()
                : number(arguments.getFirst()).flatMap(Alignment::fromId);
        if (alignment.isEmpty()) {
            return error(ALIGN_USAGE);
        }
        Optional<PlayerCharacter> target = target(admin, arguments.subList(1, arguments.size()));
        if (target.isEmpty()) {
            return notFound(arguments.get(1));
        }
        return allegiances.join(target.get().id(), alignment.get())
                ? success(describe(target.get()))
                : error(target.get().name().value() + " est déjà de ce camp.");
    }

    /**
     * GRADE &lt;grade|UP|DOWN&gt; [personnage] : lui donner l'honneur auquel commence ce grade. En jeu, il voit
     * l'honneur gagné ou perdu et son nouveau grade, comme après un combat.
     */
    ConsoleReply grade(OnlinePlayer admin, List<String> arguments) {
        if (arguments.isEmpty() || arguments.size() > 2) {
            return error(GRADE_USAGE);
        }
        Optional<PlayerCharacter> target = target(admin, arguments.subList(1, arguments.size()));
        if (target.isEmpty()) {
            return notFound(arguments.get(1));
        }
        Allegiance current = allegiances.of(target.get().id());
        if (!current.alignment().hasGrades()) {
            return neutral(target.get());
        }
        Optional<Integer> grade = switch (arguments.getFirst().toUpperCase(Locale.ROOT)) {
            case "UP" -> Optional.of(Math.min(HonourGrades.MAX_GRADE, current.grade() + 1));
            case "DOWN" -> Optional.of(Math.max(1, current.grade() - 1));
            default -> number(arguments.getFirst()).filter(asked -> asked >= 1 && asked <= HonourGrades.MAX_GRADE);
        };
        if (grade.isEmpty()) {
            return error(GRADE_USAGE);
        }
        if (grade.get() == current.grade()) {
            return error(target.get().name().value() + " est déjà au grade " + grade.get() + ".");
        }
        allegiances.reachGrade(target.get().id(), grade.get());
        return success(describe(target.get()));
    }

    /** HONOUR &lt;points&gt; [personnage] : fixer son honneur, donc son grade. */
    ConsoleReply honour(OnlinePlayer admin, List<String> arguments) {
        return set(admin, arguments, "HONOUR", HonourGrades.MAX_HONOUR,
                (current, points) -> current.gainingHonour(points - current.honour()));
    }

    /** DISGRACE &lt;points&gt; [personnage] : fixer son déshonneur. */
    ConsoleReply disgrace(OnlinePlayer admin, List<String> arguments) {
        return set(admin, arguments, "DISGRACE", HonourGrades.MAX_DISGRACE,
                (current, points) -> current.gainingDisgrace(points - current.disgrace()));
    }

    /** ALIGNLEVEL &lt;niveau&gt; [personnage] : fixer son niveau d'alignement. */
    ConsoleReply level(OnlinePlayer admin, List<String> arguments) {
        return set(admin, arguments, "ALIGNLEVEL", Allegiance.MAX_LEVEL, (current, level) ->
                new Allegiance(current.alignment(), level, current.honour(), current.disgrace(),
                        current.wingsShown(), current.specialization()));
    }

    /** SPECIALIZATION &lt;numéro&gt; [personnage] : fixer sa place dans son camp, qui donne ses dons. */
    ConsoleReply specialization(OnlinePlayer admin, List<String> arguments) {
        return set(admin, arguments, "SPECIALIZATION", LAST_SPECIALIZATION, Allegiance::specializing);
    }

    private ConsoleReply set(OnlinePlayer admin, List<String> arguments, String command, int max,
                             BiFunction<Allegiance, Integer, Allegiance> change) {
        Optional<Integer> value = arguments.isEmpty() || arguments.size() > 2 ? Optional.empty()
                : number(arguments.getFirst()).filter(points -> points >= 0 && points <= max);
        if (value.isEmpty()) {
            return error("Usage : " + command + " <0 à " + max + "> [personnage]");
        }
        Optional<PlayerCharacter> target = target(admin, arguments.subList(1, arguments.size()));
        if (target.isEmpty()) {
            return notFound(arguments.get(1));
        }
        if (!allegiances.of(target.get().id()).alignment().hasGrades()) {
            return neutral(target.get());
        }
        allegiances.change(target.get().id(), current -> change.apply(current, value.get()));
        return success(describe(target.get()));
    }

    private String describe(PlayerCharacter target) {
        Allegiance allegiance = allegiances.of(target.id());
        String name = target.name().value();
        return switch (allegiance.alignment()) {
            case NEUTRAL -> name + " est neutre.";
            case BONTA -> name + " est Bontarien" + details(allegiance);
            case BRAKMAR -> name + " est Brâkmarien" + details(allegiance);
            case MERCENARY -> name + " est mercenaire" + details(allegiance);
        };
    }

    private static String details(Allegiance allegiance) {
        return " : grade " + allegiance.grade() + ", " + allegiance.honour() + " honneur, " + allegiance.disgrace()
                + " déshonneur, niveau d'alignement " + allegiance.level() + ", spécialisation "
                + allegiance.specialization()
                + (Specialization.of(allegiance.specialization()).order().isPresent() ? "" : " (recrue)") + ".";
    }

    private Optional<PlayerCharacter> target(OnlinePlayer admin, List<String> nameArgument) {
        return nameArgument.isEmpty() ? progressions.find(admin.character().id())
                : progressions.findByName(nameArgument.getFirst());
    }

    private static ConsoleReply neutral(PlayerCharacter target) {
        return error(target.name().value() + " est neutre : donne-lui d'abord un camp avec ALIGN.");
    }

    private static ConsoleReply notFound(String name) {
        return error("Aucun personnage nommé " + name + ".");
    }
}
