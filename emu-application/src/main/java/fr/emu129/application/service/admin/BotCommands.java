package fr.emu129.application.service.admin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.bot.BotStatus;
import fr.emu129.application.port.in.bot.ManageBotsUseCase;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.bot.BotSettings;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.success;

/** Commande de la console sur les bots : les allumer, les couper, et voir où ils sont. */
public final class BotCommands implements ConsoleCommands {

    private static final String USAGE = "BOTS ON|OFF|STATUS";

    private final ManageBotsUseCase bots;

    public BotCommands(ManageBotsUseCase bots) {
        this.bots = Objects.requireNonNull(bots, "bots");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(ConsoleCommand.of("BOTS", USAGE,
                "allumer ou couper tous les bots de ce serveur, ou voir où ils sont ; le reste se règle sur le site",
                this::bots));
    }

    ConsoleReply bots(OnlinePlayer admin, List<String> arguments) {
        return switch (arguments.size() == 1 ? arguments.getFirst().toUpperCase(Locale.ROOT) : "") {
            case "ON" -> switchTo(true);
            case "OFF" -> switchTo(false);
            case "STATUS" -> status();
            default -> error("Usage : " + USAGE);
        };
    }

    private ConsoleReply switchTo(boolean enabled) {
        Set<BotSettings.Problem> problems = bots.switchTo(enabled);
        if (!problems.isEmpty()) {
            return error("Les réglages des bots sont incomplets : corrige-les sur le site, dans Administration > Bots.");
        }
        return success(enabled ? "Les bots sont allumés : ils arrivent peu à peu." : "Les bots sont coupés : tous sont partis.");
    }

    private ConsoleReply status() {
        BotStatus status = bots.status();
        List<ConsoleLine> lines = new ArrayList<>();
        lines.add(ConsoleLine.success("Bots " + (status.enabled() ? "allumés" : "coupés") + " : " + status.bots().size()
                + " en jeu sur " + status.target() + " demandés, " + status.realPlayers()
                + (status.realPlayers() > 1 ? " vrais joueurs." : " vrai joueur.")));
        if (!status.bots().isEmpty()) {
            lines.add(ConsoleLine.info("Zones : " + status.byZone().entrySet().stream()
                    .map(zone -> zone.getKey().label() + " " + zone.getValue()).collect(Collectors.joining(", "))));
            lines.add(ConsoleLine.info("Activités : " + status.byActivity().entrySet().stream()
                    .map(activity -> activity.getKey().label() + " " + activity.getValue())
                    .collect(Collectors.joining(", "))));
        }
        return new ConsoleReply(lines, Optional.empty());
    }
}
