package fr.emu129.application.port.in.bot;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

import fr.emu129.domain.bot.BotActivity;
import fr.emu129.domain.bot.BotZone;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.world.MapCoordinates;

/**
 * Les bots en jeu, à l'instant.
 *
 * @param target      combien les réglages en demandent à cette heure
 * @param realPlayers les vrais joueurs en jeu, maîtres du jeu compris
 * @param population  tous ceux que le serveur connaît, en jeu ou non : ils se relaient
 * @param levels      combien d'entre eux dans chaque dizaine de niveaux, par la première : 1, 11, 21…
 * @param economy     ce qu'ils possèdent et achètent
 * @param tower       le nom de la tour où ils peuvent se battre ; vide si ce serveur n'en a pas
 */
public record BotStatus(boolean enabled, int target, int realPlayers, int population, SortedMap<Integer, Long> levels,
                        Economy economy, List<OnlineBot> bots, Optional<String> tower) {

    /**
     * @param kamas          la somme de leurs bourses
     * @param purchasesToday leurs achats du jour à l'hôtel de vente
     */
    public record Economy(long kamas, int purchasesToday) {
    }

    public BotStatus {
        bots = List.copyOf(bots);
    }

    /** Sans ceux qui sont partis à la tour. */
    public Map<BotZone, Long> byZone() {
        return bots.stream().filter(bot -> !bot.climbing()).collect(Collectors.groupingBy(OnlineBot::zone,
                TreeMap::new, Collectors.counting()));
    }

    public long climbers() {
        return bots.stream().filter(OnlineBot::climbing).count();
    }

    public Map<BotActivity, Long> byActivity() {
        return bots.stream().collect(Collectors.groupingBy(OnlineBot::activity,
                TreeMap::new, Collectors.counting()));
    }

    /**
     * Un bot en jeu, et où il se trouve.
     *
     * @param climbing il est à la tour, loin de sa zone
     */
    public record OnlineBot(PlayerCharacter character, BotZone zone, BotActivity activity, MapCoordinates coordinates,
                            boolean fighting, boolean climbing) {

        public OnlineBot {
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(zone, "zone");
            Objects.requireNonNull(activity, "activity");
            Objects.requireNonNull(coordinates, "coordinates");
        }
    }
}
