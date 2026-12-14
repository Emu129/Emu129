package fr.emu129.domain.item;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Modèle d'objet, tel que décrit par le client 1.29.1 (même identifiant, qui donne le dessin et le texte).
 *
 * @param typeId    type précis (épée, coiffe, ressource…), qui appartient à la famille superType
 * @param level     niveau requis pour le porter
 * @param weight    pods d'un exemplaire
 * @param effects   fourchettes des effets, dans l'ordre du client
 */
public record ItemTemplate(int id, String name, int typeId, ItemSuperType superType, int level, int weight,
                           List<ItemEffect> effects) {

    public ItemTemplate {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(superType, "superType");
        effects = List.copyOf(effects);
        if (id <= 0 || level < 0 || weight < 0) {
            throw new IllegalArgumentException("Invalid item template " + id);
        }
    }

    /** Effets d'un nouvel exemplaire, tirés au hasard dans les fourchettes. */
    public List<ItemEffect> roll(RandomGenerator random) {
        return effects.stream().map(effect -> effect.roll(random)).toList();
    }

    /** Effets d'un exemplaire au jet parfait. */
    public List<ItemEffect> perfectRoll() {
        return effects.stream().map(ItemEffect::perfect).toList();
    }
}
