package fr.emu129.domain.bot;

import java.time.Instant;
import java.util.Objects;

import fr.emu129.domain.world.MapPosition;

/**
 * Une ligne du journal d'un bot.
 *
 * @param place  où il était
 * @param target ce qu'il visait ; vide si l'action n'a pas de cible
 * @param result ce qui s'est passé
 */
public record BotAction(Instant at, MapPosition place, Kind kind, String target, String result) {

    public enum Kind {
        ARRIVAL("Arrivée"),
        DEPARTURE("Départ"),
        WALK("Marche"),
        MAP_CHANGE("Changement de carte"),
        INSPECTION("Vérification"),
        FIGHT("Combat"),
        TURN("Tour"),
        SPELL("Sort"),
        HARVEST("Récolte"),
        MARKET("Hôtel de vente"),
        ERROR("Erreur");

        private final String label;

        Kind(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public BotAction {
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(place, "place");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(result, "result");
    }

    /** Sur une ligne, pour être relue par un humain. */
    public String describe() {
        return at + "  carte " + place.mapId() + " cellule " + place.cellId() + "  " + kind.label()
                + (target.isEmpty() ? "" : " " + target) + " : " + result;
    }
}
