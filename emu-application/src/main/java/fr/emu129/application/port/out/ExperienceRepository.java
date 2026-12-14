package fr.emu129.application.port.out;

import fr.emu129.domain.character.ExperienceTable;

/** Table d'expérience des personnages, stockée dans la base monde. */
public interface ExperienceRepository {

    /** Table vide si la base monde n'en contient pas. */
    ExperienceTable load();

}
