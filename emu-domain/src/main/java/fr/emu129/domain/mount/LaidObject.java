package fr.emu129.domain.mount;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;

/**
 * Un objet d'élevage posé dans un enclos.
 *
 * @param owner      le joueur qui l'a posé ; vide pour un objet de la cité, qui ne s'use pas
 * @param durability usages qu'il lui reste
 */
public record LaidObject(int cellId, BreedingItem item, Optional<CharacterId> owner, int durability) {

    public LaidObject {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(owner, "owner");
        if (cellId < 0 || durability < 0) {
            throw new IllegalArgumentException("Invalid laid object on cell " + cellId);
        }
    }

    /** Un objet de la cité. */
    public static LaidObject fixture(int cellId, BreedingItem item) {
        return new LaidObject(cellId, item, Optional.empty(), item.durability());
    }

    public boolean belongsTo(CharacterId characterId) {
        return owner.filter(characterId::equals).isPresent();
    }

    /** Après un usage : celui d'un joueur s'use, celui de la cité jamais. */
    public LaidObject used() {
        return owner.isEmpty() ? this : new LaidObject(cellId, item, owner, Math.max(0, durability - 1));
    }

    public boolean broken() {
        return durability == 0;
    }
}
