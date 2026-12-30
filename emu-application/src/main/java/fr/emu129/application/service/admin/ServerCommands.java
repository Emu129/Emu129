package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.number;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.maintenance.RestartCountdown;

/** Commandes de la console sur le serveur lui-même : le redémarrer, ou le vider pour une nouvelle saison. */
public final class ServerCommands implements ConsoleCommands {

    static final int MAX_DELAY = 86_400;
    private static final String SYNTAX = "REBOOT <secondes> | CANCEL";

    private final RestartCountdown countdown;
    private final SeasonResets seasons;

    public ServerCommands(RestartCountdown countdown, SeasonResets seasons) {
        this.seasons = Objects.requireNonNull(seasons, "seasons");
        this.countdown = Objects.requireNonNull(countdown, "countdown");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(ConsoleCommand.of("REBOOT", SYNTAX,
                "redémarrer ce serveur de jeu après un compte à rebours annoncé à tous (0 : tout de suite), ou l'annuler",
                this::reboot, "REDEMARRER"),
                ConsoleCommand.of("NEWSEASON", "NEWSEASON <nom du serveur> | CANCEL",
                "vider ce serveur de jeu à son prochain démarrage : personnages, banques, guildes… sont archivés, "
                        + "pas effacés, et les comptes restent", this::startNewSeason));
    }

    /** Le nom du serveur sert de confirmation : la commande tapée sur le mauvais serveur ne fait rien. */
    private ConsoleReply startNewSeason(OnlinePlayer admin, List<String> arguments) {
        if (!seasons.supported()) {
            return error("Ce serveur n'a pas de schéma PostgreSQL à lui : impossible de l'archiver.");
        }
        String name = String.join(" ", arguments);
        if (name.equalsIgnoreCase("CANCEL")) {
            seasons.cancel();
            return success("Ce serveur gardera ses personnages.");
        }
        if (!name.equalsIgnoreCase(seasons.serverName())) {
            return error("Pour confirmer, tape le nom de ce serveur : NEWSEASON " + seasons.serverName());
        }
        seasons.request();
        return success("Ce serveur repartira sans aucun personnage à son prochain démarrage. REBOOT <secondes> pour le "
                + "redémarrer, NEWSEASON CANCEL pour renoncer.");
    }

    private ConsoleReply reboot(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() == 1 && arguments.getFirst().equalsIgnoreCase("CANCEL")) {
            return countdown.cancel() ? success("Redémarrage annulé.") : error("Aucun redémarrage n'est prévu.");
        }
        Optional<Integer> seconds = arguments.size() == 1
                ? number(arguments.getFirst()).filter(value -> value >= 0 && value <= MAX_DELAY) : Optional.empty();
        if (seconds.isEmpty()) {
            return error("Usage : " + SYNTAX + ", au plus " + MAX_DELAY + " secondes");
        }
        countdown.start(seconds.get());
        return success(seconds.get() == 0 ? "Le serveur redémarre."
                : "Le serveur redémarrera dans " + RestartCountdown.describe(seconds.get())
                + ". REBOOT CANCEL pour annuler.");
    }
}
