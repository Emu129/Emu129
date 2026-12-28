package fr.emu129.application.port.out;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.domain.calendar.EggHunt;
import fr.emu129.domain.calendar.GiftMission;
import fr.emu129.domain.calendar.LuckyMask;
import fr.emu129.domain.calendar.MonsterReplacement;
import fr.emu129.domain.calendar.WorldEvent;
import fr.emu129.domain.npc.NpcSpawn;

/** Ce que les événements de l'année changent dans la base monde. */
public interface EventRepository {

    List<MonsterReplacement> findReplacements(WorldEvent event);

    /** L'objet de transformation que donne chaque monstre maudit, par espèce. */
    Map<Integer, Integer> findCurses();

    List<LuckyMask> findMasks();

    /** Les personnages qui ne sont là que pendant cet événement. */
    List<NpcSpawn> findNpcs(WorldEvent event);

    /** Les missions de Félix Nowel. */
    List<GiftMission> findGiftMissions();

    /** Les cartes à monstres où peut se tenir chaque monstre unique de cet événement, par espèce. */
    Map<Integer, List<Integer>> findWanderers(WorldEvent event);

    /** Les œufs semés pendant cet événement et ce qu'ils éveillent ; vide s'il n'y en a pas. */
    Optional<EggHunt> findEggHunt(WorldEvent event);
}
