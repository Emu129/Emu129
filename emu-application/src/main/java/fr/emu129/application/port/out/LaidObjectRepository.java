package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.mount.LaidObject;

/** Objets d'élevage que les joueurs ont posés dans les enclos, dans la sauvegarde. */
public interface LaidObjectRepository {

    List<LaidObject> findIn(int parkMapId);

    /** Pose l'objet, ou garde sa nouvelle usure. */
    void save(int parkMapId, LaidObject object);

    void delete(int parkMapId, int cellId);
}
