package fr.emu129.application.fake;

import fr.emu129.domain.world.GameMap;

/** Pour poser des objets du décor sur les cartes d'un test. */
public final class SceneryMaps {

    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_";

    private SceneryMaps() {
    }

    /** Pose un objet interactif (numéro de dessin) sur une cellule, encodée comme dans les cartes du client. */
    public static void placeObject(StringBuilder cells, int cellId, int gfxId) {
        int offset = cellId * GameMap.ENCODED_CELL_LENGTH;
        int interactiveAndHighBit = 2 | (gfxId >> 12 & 1);
        cells.setCharAt(offset + 7, ALPHABET.charAt(interactiveAndHighBit));
        cells.setCharAt(offset + 8, ALPHABET.charAt(gfxId >> 6 & 63));
        cells.setCharAt(offset + 9, ALPHABET.charAt(gfxId & 63));
    }
}
