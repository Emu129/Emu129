package fr.emu129.application.port.out;

import java.util.Map;
import java.util.Optional;

/** Les fichiers de cartes du client (data/maps), seule référence de ce que le joueur peut afficher. */
public interface ClientMapLibrary {

    boolean isAvailable();

    /** Pour les journaux : où sont les fichiers. */
    String description();

    /** Version de chaque carte présente dans le client, par identifiant. */
    Map<Integer, String> versions();

    /** Les cellules chiffrées contenues dans le fichier de la carte. */
    Optional<byte[]> encryptedCells(int mapId);
}
