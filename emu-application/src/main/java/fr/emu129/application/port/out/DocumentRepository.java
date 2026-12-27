package fr.emu129.application.port.out;

import java.util.Map;

import fr.emu129.domain.world.ReadableDocument;

/** Les documents posés dans le décor. Ceux du sac sont des actions d'objets ({@link ItemTemplateRepository}). */
public interface DocumentRepository {

    /** Les documents d'une carte, par cellule. */
    Map<Integer, ReadableDocument> findOnMap(int mapId);
}
