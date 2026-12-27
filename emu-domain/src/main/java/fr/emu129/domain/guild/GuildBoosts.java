package fr.emu129.domain.guild;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Ce que la guilde a amélioré pour ses percepteurs.
 *
 * @param characteristics valeur de chaque caractéristique ; une absente vaut sa valeur de départ
 * @param spells          niveau de chaque sort de percepteur ; un absent est au niveau 0
 */
public record GuildBoosts(Map<GuildCharacteristic, Integer> characteristics, Map<Integer, Integer> spells) {

    /** Les douze sorts des percepteurs. */
    public static final List<Integer> SPELLS = List.of(451, 452, 453, 454, 455, 456, 457, 458, 459, 460, 461, 462);
    public static final int MAX_SPELL_LEVEL = 5;
    public static final int SPELL_COST = 5;
    public static final GuildBoosts NONE = new GuildBoosts(Map.of(), Map.of());

    public GuildBoosts {
        characteristics = Map.copyOf(characteristics);
        spells = Map.copyOf(spells);
    }

    public int valueOf(GuildCharacteristic characteristic) {
        return characteristics.getOrDefault(characteristic, characteristic.initial());
    }

    public int levelOf(int spellId) {
        return spells.getOrDefault(spellId, 0);
    }

    /** Les points déjà dépensés. */
    public int spent() {
        int spent = 0;
        for (GuildCharacteristic characteristic : GuildCharacteristic.values()) {
            spent += (valueOf(characteristic) - characteristic.initial()) / characteristic.step()
                    * characteristic.cost();
        }
        return spent + spells.values().stream().mapToInt(level -> level * SPELL_COST).sum();
    }

    /** @return vide si elle est au plafond ou trop chère */
    public Optional<GuildBoosts> improve(GuildCharacteristic characteristic, int points) {
        int next = valueOf(characteristic) + characteristic.step();
        if (points < characteristic.cost() || next > characteristic.maximum()) {
            return Optional.empty();
        }
        Map<GuildCharacteristic, Integer> improved = new EnumMap<>(GuildCharacteristic.class);
        improved.putAll(characteristics);
        improved.put(characteristic, next);
        return Optional.of(new GuildBoosts(improved, spells));
    }

    /** @return vide si ce n'est pas un sort de percepteur, s'il est au maximum ou trop cher */
    public Optional<GuildBoosts> improveSpell(int spellId, int points) {
        int next = levelOf(spellId) + 1;
        if (!SPELLS.contains(spellId) || points < SPELL_COST || next > MAX_SPELL_LEVEL) {
            return Optional.empty();
        }
        Map<Integer, Integer> improved = new TreeMap<>(spells);
        improved.put(spellId, next);
        return Optional.of(new GuildBoosts(characteristics, improved));
    }
}
