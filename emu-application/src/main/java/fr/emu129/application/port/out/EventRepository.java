package fr.emu129.application.port.out;

import java.util.List;
import java.util.Map;

import fr.emu129.domain.calendar.LuckyMask;
import fr.emu129.domain.calendar.MonsterReplacement;
import fr.emu129.domain.calendar.WorldEvent;

/** Ce que les événements de l'année changent dans la base monde. */
public interface EventRepository {

    List<MonsterReplacement> findReplacements(WorldEvent event);

    /** L'objet de transformation que donne chaque monstre maudit, par espèce. */
    Map<Integer, Integer> findCurses();

    List<LuckyMask> findMasks();

    /** Les cartes à monstres où peut se tenir chaque monstre unique de cet événement, par espèce. */
    Map<Integer, List<Integer>> findWanderers(WorldEvent event);
}
