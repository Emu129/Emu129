package fr.emu129.bootstrap.config;

import java.util.List;
import java.util.Optional;

import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Crée ou met à jour les sauvegardes : le serveur de connexion s'occupe des tables communes, chaque serveur de jeu des
 * siennes. Une base d'avant EMU129-408, qui mélange les deux, est reprise sur place ou recopiée dans un schéma neuf.
 */
final class SaveUpdate {

    private static final Logger LOGGER = LoggerFactory.getLogger(SaveUpdate.class);

    private final Flyway template;

    /** @param template réglages de Flyway communs à toutes les sauvegardes */
    SaveUpdate(Flyway template) {
        this.template = template;
    }

    /**
     * @param former      base d'avant EMU129-408, d'où viennent les comptes
     * @param gameServers ceux qui s'en servent : ils s'arrêtent avant tout changement
     */
    void updateCommon(SaveLocation common, SaveLocation former, List<GameAddress> gameServers) {
        update(SaveTables.COMMON, common, Optional.of(former), gameServers);
    }

    /** Pour ceux qui se servent des tables communes sans s'en charger. */
    void awaitCommon(SaveLocation common) {
        SchemaUpdate.await("the login server to update the accounts in " + common,
                () -> new SaveSchemas(common).hasTable(SaveTables.COMMON.history())
                        && SchemaUpdate.isUpToDate(SaveTables.COMMON.migrations(template, common).load()));
    }

    /**
     * @param serverId identifiant du serveur de jeu
     * @param former   d'où viennent ses personnages si sa sauvegarde n'existe pas encore
     */
    void updateServer(int serverId, SaveLocation save, Optional<SaveLocation> former, SaveLocation common) {
        SeasonReset.apply(serverId, save, common,
                () -> SchemaUpdate.apply(SaveTables.SERVER.migrations(template, save).load(), List.of()));
        if (isNew(save, former)) {
            refuseToForget(serverId, save, common);
        }
        update(SaveTables.SERVER, save, former, List.of());
    }

    private void update(SaveTables tables, SaveLocation save, Optional<SaveLocation> former,
                        List<GameAddress> gameServers) {
        SaveSchemas schemas = new SaveSchemas(save);
        if (!schemas.hasTable(tables.history())) {
            Optional<SaveLocation> origin = former.filter(location -> !location.isSameAs(save))
                    .filter(location -> new SaveSchemas(location).hasTable(tables.mainTable()));
            if (origin.isPresent()) {
                SchemaUpdate.awaitStopped(gameServers);
                makeRoom(schemas, save.schema());
                new SaveCopy(template, tables, origin.get(), save).run();
            } else if (schemas.hasTable(SaveTables.FORMER_HISTORY)) {
                SchemaUpdate.awaitStopped(gameServers);
                adopt(tables, save);
            }
        }
        SchemaUpdate.apply(tables.migrations(template, save).load(), gameServers);
        LOGGER.info("{} tables ready in {}", tables, save);
    }

    /** Un schéma déjà pris par une ancienne sauvegarde est mis de côté, jamais effacé. */
    private static void makeRoom(SaveSchemas schemas, String schema) {
        if (!schemas.exists(schema)) {
            return;
        }
        if (schemas.isEmpty(schema)) {
            schemas.jdbc().execute("DROP SCHEMA " + SaveSchemas.quoted(schema));
        } else {
            LOGGER.warn("Schema {} held an older save, kept as {}", schema, schemas.archive(schema));
        }
    }

    /** Les tables sont déjà celles de la première migration : il ne reste qu'à le noter. */
    private void adopt(SaveTables tables, SaveLocation save) {
        SaveTables.formerMigrations(template, save).load().migrate();
        tables.migrations(template, save).baselineVersion(SaveTables.FIRST_VERSION).load().baseline();
    }

    private static boolean isNew(SaveLocation save, Optional<SaveLocation> former) {
        return !new SaveSchemas(save).hasTable(SaveTables.SERVER.mainTable()) && former
                .filter(location -> new SaveSchemas(location).hasTable(SaveTables.SERVER.mainTable())).isEmpty();
    }

    /** Un nom de schéma mal réglé ouvrirait un serveur vide à des joueurs qui y ont des personnages. */
    private static void refuseToForget(int serverId, SaveLocation save, SaveLocation common) {
        if (save.schema().isEmpty()) {
            return;
        }
        int owners = new SaveSchemas(common).jdbc().queryForObject(
                "SELECT COUNT(*) FROM character_counts WHERE server_id = ?", Integer.class, serverId);
        if (owners > 0) {
            throw new IllegalStateException("Server " + serverId + " would open empty in " + save + ", but " + owners
                    + " accounts have characters on it: check its schema (emu.saves, save.schema). "
                    + "To start a new season, use the NEWSEASON command in game");
        }
    }
}
