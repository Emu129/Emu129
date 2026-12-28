package fr.emu129.application.port.out;

import java.util.Set;

import fr.emu129.domain.character.CharacterId;

/** Zaaps que chaque personnage a découverts. */
public interface KnownZaapRepository {

    /** Marque d'un personnage qui connaît tous les zaaps : il existait avant qu'il faille les découvrir. */
    int EVERY_ZAAP = -1;

    /** Cartes des zaaps qu'il connaît, ou seulement {@link #EVERY_ZAAP}. */
    Set<Integer> findKnown(CharacterId id);

    void add(CharacterId id, int mapId);
}
