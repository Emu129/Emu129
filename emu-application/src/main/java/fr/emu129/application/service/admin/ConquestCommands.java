package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.conquest.ConquestService;
import fr.emu129.application.service.conquest.ConquestService.ZoneState;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;

/**
 * Commandes de la console sur la zone où l'on se trouve : à qui elle est, la donner à un camp sans combat, lever la
 * protection de son prisme, ouvrir la porte de son village.
 */
public final class ConquestCommands implements ConsoleCommands {

    static final String SYNTAX = "PRISM INFO | GIVE <BONTA|BRAKMAR|NEUTRAL> | UNPROTECT | GATES";
    private static final String USAGE = "Usage : " + SYNTAX;
    private static final String NOT_A_TERRITORY = "Cette zone ne se conquiert pas.";

    private final ConquestService conquest;

    public ConquestCommands(ConquestService conquest) {
        this.conquest = Objects.requireNonNull(conquest, "conquest");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("PRISM", SYNTAX,
                        "Conquête : INFO dit à qui est la zone où tu es, GIVE la donne à un camp sans combat (son prisme "
                        + "apparaît sous tes pieds), UNPROTECT permet d'attaquer son prisme tout de suite, GATES ouvre "
                        + "la porte du village", this::prism, "PRISME"));
    }

    ConsoleReply prism(OnlinePlayer admin, List<String> arguments) {
        String action = arguments.isEmpty() ? "" : arguments.getFirst().toUpperCase(Locale.ROOT);
        CharacterId id = admin.character().id();
        if (arguments.size() != (action.equals("GIVE") ? 2 : 1)) {
            return error(USAGE);
        }
        return switch (action) {
            case "INFO" -> conquest.stateOf(id).map(ConquestCommands::describe)
                    .orElseGet(() -> error(NOT_A_TERRITORY));
            case "GIVE" -> give(id, arguments.get(1).toUpperCase(Locale.ROOT));
            case "UNPROTECT" -> conquest.liftProtection(id) ? success("Le prisme de cette zone peut être attaqué.")
                    : error("Cette zone n'a pas de prisme.");
            case "GATES" -> conquest.openGates(id) ? success("La porte du village est ouverte.")
                    : error("Il n'y a pas de porte à ouvrir ici.");
            default -> error(USAGE);
        };
    }

    private ConsoleReply give(CharacterId id, String camp) {
        Optional<Alignment> side = switch (camp) {
            case "BONTA" -> Optional.of(Alignment.BONTA);
            case "BRAKMAR" -> Optional.of(Alignment.BRAKMAR);
            case "NEUTRAL" -> Optional.of(Alignment.NEUTRAL);
            default -> Optional.empty();
        };
        if (side.isEmpty()) {
            return error(USAGE);
        }
        return conquest.grant(id, side.get()) ? success("La zone est maintenant : " + nameOf(side.get()) + ".")
                : error(NOT_A_TERRITORY + " Ou son prisme est attaqué, ou c'est un village, toujours à une cité.");
    }

    private static ConsoleReply describe(ZoneState zone) {
        String prism = zone.prism().map(found -> "prisme de niveau " + found.level() + " sur la carte "
                + found.position().mapId() + (zone.protectedNow() ? ", encore protégé" : ""))
                .orElse(zone.village() ? "sans prisme : son cœur le défend" : "aucun prisme");
        return new ConsoleReply(List.of(ConsoleLine.success("Zone " + zone.subAreaId()
                + (zone.village() ? " (village)" : "") + " : " + nameOf(zone.owner()) + ", " + prism + ".")),
                Optional.empty());
    }

    private static String nameOf(Alignment side) {
        return switch (side) {
            case BONTA -> "Bonta";
            case BRAKMAR -> "Brâkmar";
            case NEUTRAL, MERCENARY -> "neutre";
        };
    }
}
