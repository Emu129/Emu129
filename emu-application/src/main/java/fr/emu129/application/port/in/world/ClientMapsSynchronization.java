package fr.emu129.application.port.in.world;

import java.util.List;

public sealed interface ClientMapsSynchronization {

    /** Dossier du client non configuré ou introuvable : la base reste telle quelle. */
    record Skipped(String source) implements ClientMapsSynchronization {
    }

    /** Le dossier ne correspond visiblement pas à la base (trop de cartes absentes) : rien n'est modifié. */
    record Mismatched(String source, int missingMaps, int knownMaps) implements ClientMapsSynchronization {
    }

    /**
     * @param upToDate     cartes déjà identiques au client
     * @param reversioned  cartes passées à la version du client, clé retrouvée à partir de son fichier
     * @param completed    cartes dont les cellules manquaient et ont été lues dans le fichier du client
     * @param removed      cartes retirées : absentes du client, douteuses (sans cellules dans l'archive
     *                     et d'une autre version chez le client) ou dont la clé reste introuvable
     */
    record Synchronized(String source, int upToDate, List<Integer> reversioned, List<Integer> completed,
                        List<Integer> removed) implements ClientMapsSynchronization {

        public Synchronized {
            reversioned = List.copyOf(reversioned);
            completed = List.copyOf(completed);
            removed = List.copyOf(removed);
        }

        public boolean changedAnything() {
            return !reversioned.isEmpty() || !completed.isEmpty() || !removed.isEmpty();
        }
    }
}
