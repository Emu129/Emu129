package fr.emu129.domain.world;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.item.Inventory;

/**
 * Cellule qui envoie ailleurs le joueur qui s'y arrête : bord de carte, porte, escalier…
 *
 * @param tolls objets à avoir sur soi pour passer ; vide pour un passage libre
 */
public record Teleporter(MapPosition location, MapPosition destination, List<Toll> tolls) {

    public Teleporter {
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(destination, "destination");
        tolls = List.copyOf(tolls);
    }

    public Teleporter(MapPosition location, MapPosition destination) {
        this(location, destination, List.of());
    }

    public boolean opensTo(Inventory inventory) {
        return tolls.stream().allMatch(toll -> inventory.carried(toll.itemTemplateId()) >= toll.quantity());
    }

    /** Ce qu'il faut pour passer, en clair : « 2 Noix de Kokoko ». */
    public String describeTolls() {
        return tolls.stream().map(toll -> toll.quantity() + " " + toll.itemName()).collect(Collectors.joining(", "));
    }

    /** @param consumed faux s'il suffit d'avoir l'objet sur soi */
    public record Toll(int itemTemplateId, String itemName, int quantity, boolean consumed) {

        public Toll {
            Objects.requireNonNull(itemName, "itemName");
            if (quantity <= 0) {
                throw new IllegalArgumentException("Quantity must be positive: " + quantity);
            }
        }
    }
}
