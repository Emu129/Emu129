package fr.emu129.application.service.admin;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.admin.AdminConsoleUseCase;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;

/**
 * Console des maîtres du jeu (touche ² ou ° du client, ou « !admin » dans le tchat). Elle vérifie les droits et cherche
 * la commande tapée ; ce que font les commandes est dans leurs groupes ({@link ConsoleCommands}). Les messages sont en
 * français, ils s'affichent tels quels dans le client.
 */
public final class AdminConsoleService implements AdminConsoleUseCase {

    private final PresenceRegistry presence;
    private final TravelCommands travel;
    private final ConsoleCommandRegistry commands;

    /**
     * @param travel   aussi appelé par un clic sur la carte du monde
     * @param commands où chercher les commandes
     */
    public AdminConsoleService(PresenceRegistry presence, TravelCommands travel, ConsoleCommandRegistry commands) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.travel = Objects.requireNonNull(travel, "travel");
        this.commands = Objects.requireNonNull(commands, "commands");
    }

    @Override
    public ConsoleReply execute(CharacterId gameMaster, String commandLine) {
        Optional<OnlinePlayer> admin = presence.find(gameMaster);
        if (admin.isEmpty()) {
            return Replies.error("Entre en jeu avant d'utiliser la console.");
        }
        if (!admin.get().gameMaster()) {
            return Replies.error("Commande réservée aux maîtres du jeu.");
        }
        String[] words = commandLine.trim().split("\\s+");
        return commands.find(words[0].isEmpty() ? ConsoleCommandRegistry.HELP : words[0])
                .map(command -> command.action().run(admin.get(), Arrays.asList(words).subList(1, words.length)))
                .orElseGet(() -> Replies.error("Commande inconnue : " + words[0] + ". Tape HELP."));
    }

    @Override
    public ConsoleReply teleportOnWorldMap(CharacterId gameMaster, int x, int y) {
        return presence.find(gameMaster).filter(OnlinePlayer::gameMaster)
                .map(admin -> travel.teleportOnWorldMap(admin, x, y))
                .orElseGet(() -> Replies.error("Commande réservée aux maîtres du jeu."));
    }
}
