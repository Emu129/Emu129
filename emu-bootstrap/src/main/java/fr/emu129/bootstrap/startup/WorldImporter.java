package fr.emu129.bootstrap.startup;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import fr.emu129.application.port.in.world.ClientMapsSynchronization;
import fr.emu129.application.port.in.world.ImportWorldResult;
import fr.emu129.application.port.in.world.ImportWorldUseCase;
import fr.emu129.application.port.in.world.SynchronizeClientMapsUseCase;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.bootstrap.config.EmuProperties;

/**
 * Remplit la base monde au premier lancement, puis l'aligne sur les cartes du client, avant
 * l'ouverture des serveurs. Pour réimporter : arrêter le serveur et supprimer data/world.db.
 */
@Component
class WorldImporter implements SmartInitializingSingleton {

    private static final Logger LOGGER = LoggerFactory.getLogger(WorldImporter.class);
    private static final Path WANTED_FILES = Path.of("logs", "cartes-manquantes.txt");

    private final ImportWorldUseCase importWorld;
    private final SynchronizeClientMapsUseCase synchronizeClientMaps;
    private final MapRepository maps;
    private final EmuProperties.Characters characters;

    WorldImporter(ImportWorldUseCase importWorld, SynchronizeClientMapsUseCase synchronizeClientMaps,
                  MapRepository maps, EmuProperties properties) {
        this.importWorld = importWorld;
        this.synchronizeClientMaps = synchronizeClientMaps;
        this.maps = maps;
        this.characters = properties.characters();
    }

    @Override
    public void afterSingletonsInstantiated() {
        long start = System.nanoTime();
        switch (importWorld.importIfEmpty()) {
            case ImportWorldResult.AlreadyImported already -> LOGGER.info("World database: {} maps", already.maps());
            case ImportWorldResult.Imported imported -> LOGGER.info(
                    "World imported from {}: {} maps, {} experience levels, {} teleporters, {} NPCs, {} monsters, "
                            + "{} zaaps in {} ms",
                    imported.source(), imported.maps(), imported.experienceLevels(), imported.teleporters(),
                    imported.npcs(), imported.monsters(), imported.zaaps(),
                    (System.nanoTime() - start) / 1_000_000);
            case ImportWorldResult.SourceUnavailable unavailable -> LOGGER.warn(
                    "World database is empty and {} was not found: characters cannot enter the game. "
                            + "Set emu.world.archive to the path of Database.sql.", unavailable.source());
        }
        synchronizeWithClient();
        if (maps.findById(characters.startMapId()).isEmpty()) {
            LOGGER.warn("Start map {} (emu.characters.start-map-id) is not in the world database",
                    characters.startMapId());
        }
    }

    private void synchronizeWithClient() {
        long start = System.nanoTime();
        switch (synchronizeClientMaps.synchronize()) {
            case ClientMapsSynchronization.Skipped skipped -> LOGGER.warn(
                    "Maps not checked against the client ({}): set emu.world.client-maps to its data/maps folder, "
                            + "or some maps may freeze the client", skipped.source());
            case ClientMapsSynchronization.Mismatched mismatched -> LOGGER.warn(
                    "{} of {} maps are missing from {}: is it the right client? Maps left unchanged.",
                    mismatched.missingMaps(), mismatched.knownMaps(), mismatched.source());
            case ClientMapsSynchronization.Synchronized done when !done.changedAnything() -> LOGGER.info(
                    "Maps match the client ({} maps)", done.upToDate());
            case ClientMapsSynchronization.Synchronized done -> {
                LOGGER.info("Maps aligned with the client in {} ms: {} versions changed, {} completed, {} removed",
                        (System.nanoTime() - start) / 1_000_000, done.reversioned().size(), done.completed().size(),
                        done.removed().size());
                if (!done.removed().isEmpty()) {
                    LOGGER.info("Maps removed (missing from the client, unreadable in the archive or without key): {}",
                            done.removed());
                }
                writeWantedFiles(done.wantedFiles());
            }
        }
    }

    /** La liste n'est écrite que lors d'une synchronisation qui change la base : elle reste ensuite. */
    private static void writeWantedFiles(List<String> wantedFiles) {
        if (wantedFiles.isEmpty()) {
            return;
        }
        List<String> lines = new ArrayList<>();
        lines.add("# Cartes dont ton client n'a pas la version de la base monde (" + wantedFiles.size() + ").");
        lines.add("# Copie ces fichiers dans data/maps du client, arrête le serveur, supprime data/world.db");
        lines.add("# et relance : ces cartes reprendront la version et la clé de l'archive.");
        lines.addAll(wantedFiles);
        try {
            Files.createDirectories(WANTED_FILES.getParent());
            Files.write(WANTED_FILES, lines, StandardCharsets.UTF_8);
            LOGGER.info("List of client map files to add written to {}", WANTED_FILES);
        } catch (IOException exception) {
            LOGGER.warn("Cannot write {}", WANTED_FILES, exception);
        }
    }
}
