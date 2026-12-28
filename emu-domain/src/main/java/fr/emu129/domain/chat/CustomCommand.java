package fr.emu129.domain.chat;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.world.MapPosition;

/**
 * Commande du tchat réglée en base.
 *
 * @param name       nom tapé après « ! », sans tenir compte des majuscules
 * @param conditions à qui elle s'adresse, écrites comme celles des objets
 * @param price      kamas pris à chaque usage ; 0 pour une commande gratuite
 */
public record CustomCommand(String name, String description, List<CommandAction> actions, ItemConditions conditions,
                            int price) {

    public CustomCommand {
        if (name.isBlank() || name.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("A command name is a single word: '" + name + "'");
        }
        Objects.requireNonNull(description, "description");
        actions = List.copyOf(actions);
        Objects.requireNonNull(conditions, "conditions");
        if (actions.isEmpty()) {
            throw new IllegalArgumentException("Command " + name + " does nothing");
        }
        if (actions.stream().filter(CommandAction.Teleport.class::isInstance).count() > 1) {
            throw new IllegalArgumentException("Command " + name + " teleports more than once");
        }
        if (price < 0) {
            throw new IllegalArgumentException("Command " + name + " has a negative price");
        }
    }

    /** Où elle emmène le joueur ; vide si elle ne le déplace pas. */
    public Optional<MapPosition> destination() {
        return actions.stream()
                .filter(CommandAction.Teleport.class::isInstance)
                .map(action -> ((CommandAction.Teleport) action).destination())
                .findFirst();
    }

    /** Ce qu'elle dit au joueur, dans l'ordre. */
    public List<String> messages() {
        return actions.stream()
                .filter(CommandAction.Message.class::isInstance)
                .map(action -> ((CommandAction.Message) action).text())
                .toList();
    }
}
