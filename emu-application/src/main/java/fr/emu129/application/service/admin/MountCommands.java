package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.number;
import static fr.emu129.application.service.admin.Replies.success;

import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.mount.MountService;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.mount.MountAbility;
import fr.emu129.domain.mount.MountGauges;

/** Commandes de la console sur la dragodinde équipée d'un personnage (toi par défaut, sinon par son nom). */
public final class MountCommands implements ConsoleCommands {

    private final MountService mounts;
    private final Progressions progressions;
    private final Clock clock;

    public MountCommands(MountService mounts, Progressions progressions, Clock clock) {
        this.mounts = Objects.requireNonNull(mounts, "mounts");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("DDGAUGE",
                        "DDGAUGE <ENERGY|MATURITY|STAMINA|LOVE|SERENITY|TIREDNESS> <valeur> [personnage]",
                        "changer une jauge de la dragodinde équipée d'un personnage (toi par défaut)", this::gauge),
                ConsoleCommand.of("DDABILITY", "DDABILITY <1 à 9> [ON|OFF] [personnage]",
                        "donner une capacité à la dragodinde équipée d'un personnage (toi par défaut), ou la retirer",
                        this::ability),
                ConsoleCommand.of("DDBIRTH", "DDBIRTH [personnage]",
                        "mener à terme la gestation de la dragodinde équipée d'un personnage (toi par défaut)",
                        this::birth),
                ConsoleCommand.of("DDLEVEL", "DDLEVEL <niveau> [personnage]",
                        "changer le niveau de la dragodinde équipée d'un personnage (toi par défaut)", this::level,
                        "MOUNTLEVEL"),
                ConsoleCommand.of("DDCHAMELEON", "DDCHAMELEON [ON|OFF] [personnage]",
                        "rendre caméléone la dragodinde équipée d'un personnage (toi par défaut) : elle prend ses couleurs ; "
                        + "OFF lui rend les siennes", this::chameleon, "CAMELEONE", "DDCAMELEON"));
    }

    /** DDLEVEL &lt;niveau&gt; [personnage] : niveau de la dragodinde équipée. */
    ConsoleReply level(OnlinePlayer admin, List<String> arguments) {
        int max = mounts.maxLevel();
        Optional<Integer> level = arguments.isEmpty() || arguments.size() > 2 ? Optional.empty()
                : number(arguments.getFirst()).filter(value -> value >= 1 && value <= max);
        if (level.isEmpty()) {
            return error("Usage : DDLEVEL <niveau 1 à " + max + "> [personnage]");
        }
        Optional<PlayerCharacter> target = arguments.size() > 1
                ? progressions.findByName(arguments.get(1))
                : Optional.of(admin.character());
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + arguments.get(1) + ".");
        }
        String owner = target.get().name().value();
        return mounts.changeLevel(target.get().id(), level.get())
                .map(change -> success("La dragodinde " + change.after().name() + " de " + owner
                        + " passe du niveau " + change.before().level() + " au niveau " + change.after().level()
                        + "."))
                .orElseGet(() -> error(owner + " n'a pas de dragodinde équipée."));
    }

    /**
     * DDGAUGE &lt;jauge&gt; &lt;valeur&gt; [personnage] : place une jauge de la dragodinde équipée. Une valeur trop haute
     * est ramenée au maximum de la dragodinde.
     */
    ConsoleReply gauge(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> value = arguments.size() < 2 || arguments.size() > 3 ? Optional.empty()
                : number(arguments.get(1));
        Optional<UnaryOperator<MountGauges>> change = value.flatMap(wanted -> changeOf(arguments.getFirst(), wanted));
        if (change.isEmpty()) {
            return error("Usage : DDGAUGE <ENERGY|MATURITY|STAMINA|LOVE|SERENITY|TIREDNESS> <valeur> [personnage]");
        }
        Optional<PlayerCharacter> target = arguments.size() > 2
                ? progressions.findByName(arguments.get(2))
                : Optional.of(admin.character());
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + arguments.get(2) + ".");
        }
        String owner = target.get().name().value();
        return mounts.changeGauges(target.get().id(), change.get())
                .map(changed -> success("La dragodinde " + changed.name() + " de " + owner + " : énergie "
                        + changed.gauges().energy() + "/" + changed.maxEnergy() + ", maturité "
                        + changed.gauges().maturity() + "/" + changed.model().maxMaturity() + ", endurance "
                        + changed.gauges().stamina() + ", amour " + changed.gauges().love() + ", sérénité "
                        + changed.gauges().serenity() + ", fatigue " + changed.gauges().tiredness() + "."))
                .orElseGet(() -> error(owner + " n'a pas de dragodinde équipée."));
    }

    /** DDBIRTH [personnage] : la dragodinde équipée mettra bas dès que son propriétaire la mettra à l'étable. */
    ConsoleReply birth(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() > 1) {
            return error("Usage : DDBIRTH [personnage]");
        }
        Optional<PlayerCharacter> target = arguments.isEmpty() ? Optional.of(admin.character())
                : progressions.findByName(arguments.getFirst());
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + arguments.getFirst() + ".");
        }
        String owner = target.get().name().value();
        return mounts.endGestation(target.get().id())
                .map(ready -> success("La dragodinde " + ready.name() + " de " + owner
                        + " est à terme : mets-la à l'étable pour qu'elle mette bas."))
                .orElseGet(() -> error(owner + " n'a pas de dragodinde équipée et pleine."));
    }

    private Optional<UnaryOperator<MountGauges>> changeOf(String gauge, int value) {
        return switch (gauge.toUpperCase(Locale.ROOT)) {
            case "ENERGY" -> Optional.of(gauges -> gauges.withEnergy(value));
            case "MATURITY" -> Optional.of(gauges -> gauges.withMaturity(value));
            case "STAMINA" -> Optional.of(gauges -> gauges.withStamina(value));
            case "LOVE" -> Optional.of(gauges -> gauges.withLove(value));
            case "SERENITY" -> Optional.of(gauges -> gauges.withSerenity(value));
            case "TIREDNESS" -> Optional.of(gauges -> gauges.withTiredness(value, clock.instant()));
            default -> Optional.empty();
        };
    }

    /**
     * DDABILITY &lt;1 à 9&gt; [ON|OFF] [personnage] : donne une capacité à la dragodinde équipée, ou la retire.
     */
    ConsoleReply ability(OnlinePlayer admin, List<String> arguments) {
        Optional<MountAbility> ability = arguments.isEmpty() ? Optional.empty()
                : number(arguments.getFirst()).flatMap(MountAbility::fromId);
        List<String> rest = arguments.isEmpty() ? arguments : arguments.subList(1, arguments.size());
        boolean owned = true;
        if (!rest.isEmpty() && (rest.getFirst().equalsIgnoreCase("ON") || rest.getFirst().equalsIgnoreCase("OFF"))) {
            owned = rest.getFirst().equalsIgnoreCase("ON");
            rest = rest.subList(1, rest.size());
        }
        if (ability.isEmpty() || rest.size() > 1) {
            return error("Usage : DDABILITY <1 à 9> [ON|OFF] [personnage] (" + Arrays.stream(MountAbility.values())
                    .map(known -> known.id() + " " + known.label()).collect(Collectors.joining(", ")) + ")");
        }
        Optional<PlayerCharacter> target = rest.isEmpty() ? Optional.of(admin.character())
                : progressions.findByName(rest.getFirst());
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + rest.getFirst() + ".");
        }
        String owner = target.get().name().value();
        String state = (owned ? " a maintenant la capacité « " : " n'a plus la capacité « ")
                + ability.get().label() + " ».";
        return mounts.changeAbility(target.get().id(), ability.get(), owned)
                .map(changed -> success("La dragodinde " + changed.name() + " de " + owner + state))
                .orElseGet(() -> error(owner + " n'a pas de dragodinde équipée."));
    }

    /**
     * DDCHAMELEON [ON|OFF] [personnage] : rend caméléone la dragodinde équipée (elle prend les couleurs de son
     * cavalier), ou lui rend ses propres couleurs avec OFF.
     */
    ConsoleReply chameleon(OnlinePlayer admin, List<String> arguments) {
        List<String> rest = arguments;
        boolean chameleon = true;
        if (!rest.isEmpty() && (rest.getFirst().equalsIgnoreCase("ON") || rest.getFirst().equalsIgnoreCase("OFF"))) {
            chameleon = rest.getFirst().equalsIgnoreCase("ON");
            rest = rest.subList(1, rest.size());
        }
        if (rest.size() > 1) {
            return error("Usage : DDCHAMELEON [ON|OFF] [personnage]");
        }
        Optional<PlayerCharacter> target = rest.isEmpty()
                ? Optional.of(admin.character())
                : progressions.findByName(rest.getFirst());
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + rest.getFirst() + ".");
        }
        String owner = target.get().name().value();
        String state = chameleon ? " est maintenant caméléone : chevauchée, elle prend les couleurs de son cavalier."
                : " reprend ses propres couleurs.";
        return mounts.changeAbility(target.get().id(), MountAbility.CHAMELEON, chameleon)
                .map(changed -> success("La dragodinde " + changed.name() + " de " + owner + state))
                .orElseGet(() -> error(owner + " n'a pas de dragodinde équipée."));
    }
}
