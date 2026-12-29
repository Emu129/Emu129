package fr.emu129.bootstrap.startup.game;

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
import fr.emu129.application.port.in.world.SynchronizeClientMapsUseCase;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.service.rules.ServerRules;
import fr.emu129.domain.world.MapPosition;

/**
 * Avant l'ouverture des serveurs : la base monde est déjà remplie par ses migrations ; on l'aligne sur
 * les cartes du client du joueur et on vérifie que la carte de départ existe.
 */
@Component
class WorldCheck implements SmartInitializingSingleton {

    private static final Logger LOGGER = LoggerFactory.getLogger(WorldCheck.class);
    private static final Path WANTED_FILES = Path.of("logs", "cartes-manquantes.txt");

    private final SynchronizeClientMapsUseCase synchronizeClientMaps;
    private final MapRepository maps;
    private final ServerRules rules;

    WorldCheck(SynchronizeClientMapsUseCase synchronizeClientMaps, MapRepository maps, ServerRules rules) {
        this.synchronizeClientMaps = synchronizeClientMaps;
        this.maps = maps;
        this.rules = rules;
    }

    @Override
    public void afterSingletonsInstantiated() {
        LOGGER.info("World database: {} maps", maps.count());
        synchronizeWithClient();
        rules.characters().sameStart().map(MapPosition::mapId).filter(map -> maps.findById(map).isEmpty())
                .ifPresent(map -> LOGGER.warn(
                        "Start map {} (emu.characters.start-map-id) is not in the world database", map));
        rules.sameIncarnam().map(MapPosition::mapId).filter(map -> maps.findById(map).isEmpty())
                .ifPresent(map -> LOGGER.warn(
                        "Incarnam map {} (emu.characters.incarnam-map-id) is not in the world database", map));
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
            case ClientMapsSynchronization.Synchronized done -> {
                if (done.changedAnything()) {
                    LOGGER.info("Maps aligned with the client in {} ms: {} versions changed, {} completed",
                            (System.nanoTime() - start) / 1_000_000, done.reversioned().size(),
                            done.completed().size());
                } else {
                    LOGGER.info("Maps match the client ({} maps)", done.upToDate());
                }
                if (!done.unusable().isEmpty()) {
                    LOGGER.warn("Maps the client cannot display (missing from its files, or key not found): {}",
                            done.unusable());
                    writeWantedFiles(done.wantedFiles());
                }
            }
        }
    }

    private static void writeWantedFiles(List<String> wantedFiles) {
        if (wantedFiles.isEmpty()) {
            return;
        }
        List<String> lines = new ArrayList<>();
        lines.add("# Cartes de la base monde que ton client n'a pas dans cette version (" + wantedFiles.size() + ").");
        lines.add("# Copie ces fichiers dans data/maps du client pour pouvoir y aller.");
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
