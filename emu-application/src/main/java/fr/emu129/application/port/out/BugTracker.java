package fr.emu129.application.port.out;

import java.util.Optional;

/** L'outil où l'équipe suit les bugs. Chaque appel peut échouer ({@link java.io.UncheckedIOException}). */
public interface BugTracker {

    /** Faux tant que l'exploitant n'a pas dit au serveur comment s'y connecter. */
    boolean isReady();

    /** @return la clé du bug encore ouvert qui porte cette étiquette */
    Optional<String> findOpen(String label);

    /** @return sa clé */
    String open(String label, String title, String description);

    void comment(String key, String text);
}
