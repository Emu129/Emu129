package fr.emu129.domain.fight;

import java.util.List;
import java.util.random.RandomGenerator;

/** Ce que fait un monstre d'un module à chacun de ses tours, à la place de l'intelligence des monstres ou avant elle. */
@FunctionalInterface
public interface MonsterScript {

    /**
     * Joue le tour du monstre sur {@code fight}.
     *
     * @return ce qui s'est passé, dans l'ordre, pour le montrer aux joueurs
     */
    List<SpellCasting.Event> play(Fight fight, FightGrid grid, long monsterId, RandomGenerator random);

    /** Vrai s'il se bat ensuite comme les autres monstres, avec ses sorts et ce qui lui reste de PA. */
    default boolean thenFights() {
        return false;
    }
}
