package fr.emu129.bootstrap.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;

/** La remise à zéro demandée en jeu par {@code NEWSEASON}, faite au démarrage suivant : la sauvegarde est archivée. */
final class SeasonReset {

    private static final Logger LOGGER = LoggerFactory.getLogger(SeasonReset.class);

    private SeasonReset() {
    }

    /**
     * @param create crée la sauvegarde vide ; faite avant d'oublier la demande, sinon un arrêt entre les deux ferait
     *               recopier l'ancienne saison
     */
    static void apply(int serverId, SaveLocation save, SaveLocation common, Runnable create) {
        JdbcTemplate shared = new SaveSchemas(common).jdbc();
        if (save.schema().isEmpty() || shared.queryForObject("SELECT COUNT(*) FROM season_resets WHERE server_id = ?",
                Integer.class, serverId) == 0) {
            return;
        }
        SaveSchemas schemas = new SaveSchemas(save);
        // Absent : l'archive était faite, mais le serveur s'est arrêté avant la suite.
        if (schemas.exists(save.schema())) {
            LOGGER.warn("New season: the save of server {} is kept as {}", serverId, schemas.archive(save.schema()));
        }
        create.run();
        shared.update("DELETE FROM character_counts WHERE server_id = ?", serverId);
        shared.update("DELETE FROM season_resets WHERE server_id = ?", serverId);
    }
}
