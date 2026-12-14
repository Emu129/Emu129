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
     * @param unusable     cartes que le client ne peut pas afficher : absentes de ses fichiers, ou clé
     *                     introuvable. Elles restent dans la base.
     * @param wantedFiles  fichiers que le client devrait avoir pour afficher ces cartes comme la base
     *                     les connaît (ex. 7395_0908261118X.swf)
     */
    record Synchronized(String source, int upToDate, List<Integer> reversioned, List<Integer> completed,
                        List<Integer> unusable, List<String> wantedFiles) implements ClientMapsSynchronization {

        public Synchronized {
            wantedFiles = List.copyOf(wantedFiles);
            reversioned = List.copyOf(reversioned);
            completed = List.copyOf(completed);
            unusable = List.copyOf(unusable);
        }

        public boolean changedAnything() {
            return !reversioned.isEmpty() || !completed.isEmpty();
        }
    }
}
