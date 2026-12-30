package fr.emu129.bootstrap.config;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** Ce que le reste du serveur a besoin de savoir de sa sauvegarde. */
@Component
public class SaveSettings {

    private final boolean ownSchema;

    SaveSettings(Environment environment) {
        this.ownSchema = !SaveLocation.main(environment).schema().isEmpty();
    }

    /** Vrai si les personnages sont dans un schéma PostgreSQL à part, que l'on peut archiver. */
    public boolean hasOwnSchema() {
        return ownSchema;
    }
}
