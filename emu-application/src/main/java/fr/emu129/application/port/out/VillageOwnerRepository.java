package fr.emu129.application.port.out;

import java.util.Map;

import fr.emu129.domain.alignment.Alignment;

/** La cité qui a pris chaque village de conquête, dans la sauvegarde. */
public interface VillageOwnerRepository {

    /** Par sous-zone ; un village que personne n'a encore pris n'y est pas. */
    Map<Integer, Alignment> findAll();

    void save(int subAreaId, Alignment city);
}
