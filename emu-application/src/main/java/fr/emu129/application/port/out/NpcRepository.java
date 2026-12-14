package fr.emu129.application.port.out;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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

    void saveTemplates(Collection<NpcTemplate> templates);

    void saveSpawns(Collection<NpcSpawn> spawns);

    void saveQuestions(Collection<NpcQuestion> questions);

    void saveAnswers(Collection<NpcAnswer> answers);
}
