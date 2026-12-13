package fr.emu129.application.port.out;

import fr.emu129.domain.character.ExperienceTable;

/** Table d'expérience des personnages, stockée dans la base monde. */
public interface ExperienceRepository {

    /** Table vide tant que le monde n'est pas importé. */
    ExperienceTable load();

    void save(ExperienceTable table);
}
