package fr.emu129.application.port.out;

import java.util.function.Consumer;

import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.Teleporter;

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
}
