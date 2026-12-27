package fr.emu129.domain.guild;

import java.util.Objects;

import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.Level;

/** Niveaux des guildes : chacun demande dix fois l'expérience du même niveau d'un personnage. */
public final class GuildLevels {

    private static final int FACTOR = 10;

    private final ExperienceTable characters;

    public GuildLevels(ExperienceTable characters) {
        this.characters = Objects.requireNonNull(characters, "characters");
    }

    public int levelFor(long experience) {
        return characters.levelFor(experience / FACTOR).value();
    }

    /** Expérience à laquelle commence ce niveau. */
    public long floorOf(int level) {
        return characters.floorOf(new Level(level)) * FACTOR;
    }

    /** Expérience du niveau suivant, ou -1 au dernier. */
    public long ceilingOf(int level) {
        long ceiling = characters.ceilingOf(new Level(level));
        return ceiling < 0 ? ceiling : ceiling * FACTOR;
    }
}
