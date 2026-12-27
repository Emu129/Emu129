package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.number;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.List;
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
 * faire rejoindre, fixer son honneur, son déshonneur, son niveau d'alignement et sa spécialisation.
 */
public final class AllegianceCommands {

    static final String ALIGN_USAGE = "Usage : ALIGN <0 neutre|1 Bonta|2 Brâkmar|3 mercenaire> [personnage]";
    private static final int LAST_SPECIALIZATION = 40;

    private final Allegiances allegiances;
    private final Progressions progressions;

    public AllegianceCommands(Allegiances allegiances, Progressions progressions) {
        this.allegiances = Objects.requireNonNull(allegiances, "allegiances");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
    }

    /** ALIGN &lt;camp&gt; [personnage] : rejoindre ce camp, comme chez son recruteur. */
    ConsoleReply align(OnlinePlayer admin, List<String> arguments) {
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
            return error(target.get().name().value() + " est neutre : donne-lui d'abord un camp avec ALIGN.");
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

    private static ConsoleReply notFound(String name) {
        return error("Aucun personnage nommé " + name + ".");
    }
}
