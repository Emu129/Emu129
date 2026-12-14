package fr.emu129.domain.character;

import java.util.List;
import java.util.Objects;

/**
 * Un sort de classe tel que la progression le voit.
 *
 * @param requiredLevels niveau de personnage requis pour chaque niveau du sort, du premier au dernier
 */
public record SpellTemplate(int id, String name, List<Integer> requiredLevels) {

    public SpellTemplate {
        Objects.requireNonNull(name, "name");
        requiredLevels = List.copyOf(requiredLevels);
        if (id < 1 || requiredLevels.isEmpty()) {
            throw new IllegalArgumentException("Invalid spell " + id);
        }
    }

    public int maxLevel() {
        return requiredLevels.size();
    }

    /** Niveau de personnage auquel la classe apprend le sort. */
    public int learnedAt() {
        return requiredLevels.getFirst();
    }

    /** Niveau de personnage requis pour ce niveau du sort. */
    public int requiredLevel(int spellLevel) {
        if (spellLevel < 1 || spellLevel > maxLevel()) {
            throw new IllegalArgumentException("Spell " + id + " has no level " + spellLevel);
        }
        return requiredLevels.get(spellLevel - 1);
    }
}
