package fr.emu129.application.port.out;

import java.util.function.Consumer;

import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.Teleporter;
import fr.emu129.domain.world.Zaap;

/** Source externe des données du monde, lue une seule fois pour remplir la base monde. */
public interface WorldArchive {

    boolean isAvailable();

    /** Pour les journaux : d'où viennent les données. */
    String description();

    ExperienceTable readExperience();

    /** Lit les cartes une à une, sans tout garder en mémoire. */
    void readMaps(Consumer<GameMap> consumer);

    /** Lit les téléporteurs (bords de carte, portes…) un à un. */
    void readTeleporters(Consumer<Teleporter> consumer);

    void readNpcTemplates(Consumer<NpcTemplate> consumer);

    void readNpcSpawns(Consumer<NpcSpawn> consumer);

    void readNpcQuestions(Consumer<NpcQuestion> consumer);

    void readNpcAnswers(Consumer<NpcAnswer> consumer);

    void readZaaps(Consumer<Zaap> consumer);

    void readMonsters(Consumer<MonsterTemplate> consumer);

    /** Monstres que chaque carte peut faire apparaître ; les cartes sans monstres sont omises. */
    void readMonsterRules(Consumer<MapMonsterRules> consumer);

    void readFixedMonsterGroups(Consumer<FixedMonsterGroup> consumer);
}
