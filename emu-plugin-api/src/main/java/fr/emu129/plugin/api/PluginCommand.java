package fr.emu129.plugin.api;

import java.util.List;
import java.util.Objects;

import fr.emu129.domain.character.PlayerCharacter;

/**
 * Une commande que le plugin ajoute à la console des maîtres du jeu ; le serveur vérifie les droits avant.
 *
 * @param name        nom tapé, différent de ceux du serveur, sans tenir compte des majuscules
 * @param usage       syntaxe montrée par HELP, par exemple {@code BOT ADD <nom>}
 * @param description ce qu'elle fait, en français
 */
public record PluginCommand(String name, String usage, String description, Action action) {

    public PluginCommand {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(usage, "usage");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(action, "action");
    }

    @FunctionalInterface
    public interface Action {

        /**
         * @param gameMaster qui a tapé la commande
         * @param arguments  mots tapés après le nom
         * @return lignes affichées dans la console
         */
        List<String> run(PlayerCharacter gameMaster, List<String> arguments);
    }
}
