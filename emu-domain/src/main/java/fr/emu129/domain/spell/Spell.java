package fr.emu129.domain.spell;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Un sort du client 1.29.1, de classe ou de monstre, avec ses niveaux du premier au dernier.
 *
 * @param animation ce que le client joue quand il part
 * @param passive   il ne se lance pas : ses effets sont donnés à celui qui le connaît dès le début du combat
 */
public record Spell(int id, String name, List<SpellLevel> levels, SpellAnimation animation, boolean passive) {

    public static final int MAX_LEVEL = 6;

    public Spell {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(animation, "animation");
        levels = List.copyOf(levels);
        for (int index = 0; index < levels.size(); index++) {
            if (levels.get(index).grade() != index + 1 || levels.get(index).spellId() != id) {
                throw new IllegalArgumentException("Levels of spell " + id + " are not in order");
            }
        }
    }

    /** Un sort qui se lance. */
    public Spell(int id, String name, List<SpellLevel> levels, SpellAnimation animation) {
        this(id, name, levels, animation, false);
    }

    /** Sans animation connue. */
    public Spell(int id, String name, List<SpellLevel> levels) {
        this(id, name, levels, SpellAnimation.NONE);
    }

    public Optional<SpellLevel> level(int grade) {
        return grade >= 1 && grade <= levels.size() ? Optional.of(levels.get(grade - 1)) : Optional.empty();
    }

    public int maxLevel() {
        return levels.size();
    }
}
