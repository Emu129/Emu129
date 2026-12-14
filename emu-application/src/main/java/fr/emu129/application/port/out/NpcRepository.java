package fr.emu129.application.port.out;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;

/** Personnages non joueurs de la base monde : leurs apparences, leurs places et leurs dialogues. */
public interface NpcRepository {

    int countSpawns();

    List<NpcSpawn> findSpawnsOn(int mapId);

    Map<Integer, NpcTemplate> findTemplates(Collection<Integer> ids);

    Optional<NpcQuestion> findQuestion(int id);

    Optional<NpcAnswer> findAnswer(int id);

    /** Pose un PNJ sur une cellule libre de PNJ (console des maîtres du jeu). */
    void placeNpc(NpcSpawn spawn);

    /** Retire le PNJ posé sur cette cellule ; faux s'il n'y en avait pas. */
    boolean removeNpc(MapPosition position);
}
