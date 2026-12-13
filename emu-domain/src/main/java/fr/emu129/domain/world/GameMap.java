package fr.emu129.domain.world;

import java.util.Objects;

/**
 * Une carte du monde. Le client possède le dessin (data/maps/&lt;id&gt;_&lt;version&gt;X.swf) ;
 * le serveur lui transmet l'identifiant, la version et la clé qui permet de l'ouvrir.
 *
 * @param version  date de la carte, qui fait partie du nom du fichier côté client
 * @param key      clé de déchiffrement du fichier, en hexadécimal (vide si la carte n'est pas chiffrée)
 * @param cellData cellules encodées (10 caractères chacune), utilisées à partir des déplacements
 */
public record GameMap(int id, String version, String key, int width, int height, MapCoordinates coordinates,
                      String cellData) {

    /** Taille d'une cellule dans {@code cellData}. */
    public static final int ENCODED_CELL_LENGTH = 10;

    public GameMap {
        if (id < 0) {
            throw new IllegalArgumentException("Invalid map id: " + id);
        }
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(coordinates, "coordinates");
        Objects.requireNonNull(cellData, "cellData");
    }

    public int cellCount() {
        return cellData.length() / ENCODED_CELL_LENGTH;
    }

    public boolean hasCell(int cellId) {
        return cellId >= 0 && cellId < cellCount();
    }

    @Override
    public String toString() {
        return "GameMap[" + id + " " + version + " " + coordinates + ", " + cellCount() + " cells]";
    }
}
