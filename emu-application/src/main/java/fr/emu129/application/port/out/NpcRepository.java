package fr.emu129.application.port.out;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.npc.DialogPassage;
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

    /** Question que ce PNJ pose sur cette carte au lieu de son accueil habituel. */
    OptionalInt findGreetingOn(int mapId, int templateId);

    /** Passages (entrées et sorties de donjon) que cette question propose sur cette carte, dans l'ordre. */
    List<DialogPassage> findPassages(int mapId, int questionId);

    /** Objet qui sert de monnaie à ce PNJ, pour les réponses qui se paient dans la sienne. */
    OptionalInt findCurrency(int templateId);

    /** Pose un PNJ sur une cellule libre de PNJ (console des maîtres du jeu). */
    void placeNpc(NpcSpawn spawn);

    /** Retire le PNJ posé sur cette cellule ; faux s'il n'y en avait pas. */
    boolean removeNpc(MapPosition position);
}
