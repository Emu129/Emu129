package fr.emu129.application.service.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.world.ClientMapsSynchronization;
import fr.emu129.application.port.in.world.SynchronizeClientMapsUseCase;
import fr.emu129.application.port.out.ClientMapLibrary;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.domain.world.CellAlphabet;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.cipher.CellStatistics;
import fr.emu129.domain.world.cipher.MapCipher;
import fr.emu129.domain.world.cipher.MapKeyRecovery;

/**
 * Le client ne charge une carte que si le serveur lui donne exactement la version de son fichier
 * et la clé qui l'ouvre. L'archive du monde peut venir d'un autre client (cartes plus récentes,
 * ou absentes) : on corrige la base à partir des fichiers du client du joueur.
 *
 * <p>Une carte sans cellules dans l'archive et dans une autre version chez le client est retirée :
 * l'archive n'a pas pu la lire et la version du client est en général un brouillon (ex. 7395).
 *
 * <p>Sans effet une fois la base alignée : les lancements suivants ne font que comparer les versions.
 */
public final class SynchronizeClientMapsService implements SynchronizeClientMapsUseCase {

    /** Au-delà, le dossier configuré n'est sans doute pas celui du bon client : on ne touche à rien. */
    static final double MAX_MISSING_SHARE = 0.25;

    private final ClientMapLibrary client;
    private final MapRepository maps;

    public SynchronizeClientMapsService(ClientMapLibrary client, MapRepository maps) {
        this.client = Objects.requireNonNull(client, "client");
        this.maps = Objects.requireNonNull(maps, "maps");
    }

    @Override
    public ClientMapsSynchronization synchronize() {
        if (!client.isAvailable()) {
            return new ClientMapsSynchronization.Skipped(client.description());
        }
        Map<Integer, String> clientVersions = client.versions();
        List<GameMap> known = maps.findAll();
        List<GameMap> outdated = new ArrayList<>();
        List<GameMap> withoutCells = new ArrayList<>();
        List<Integer> removed = new ArrayList<>();
        for (GameMap map : known) {
            String clientVersion = clientVersions.get(map.id());
            if (clientVersion == null) {
                removed.add(map.id());
            } else if (!clientVersion.equals(map.version()) && map.cellData().isEmpty()) {
                // Ni l'archive ni le client n'ont une version jouable : souvent un brouillon côté client.
                removed.add(map.id());
            } else if (!clientVersion.equals(map.version())) {
                outdated.add(map);
            } else if (map.cellData().isEmpty() && !map.key().isEmpty()) {
                withoutCells.add(map);
            }
        }
        if (removed.size() > MAX_MISSING_SHARE * known.size()) {
            return new ClientMapsSynchronization.Mismatched(client.description(), removed.size(), known.size());
        }
        List<GameMap> updated = new ArrayList<>();
        List<Integer> completed = new ArrayList<>();
        for (GameMap map : withoutCells) {
            cellsOf(map.id(), MapCipher.decodeKey(map.key())).ifPresent(cells -> {
                updated.add(withCells(map, map.version(), map.key(), cells));
                completed.add(map.id());
            });
        }
        List<Integer> reversioned = new ArrayList<>();
        if (!outdated.isEmpty()) {
            MapKeyRecovery recovery = new MapKeyRecovery(statisticsOf(known));
            for (GameMap map : outdated) {
                Optional<GameMap> fixed = client.encryptedCells(map.id()).flatMap(encrypted -> recovery
                        .recover(encrypted)
                        .map(key -> withCells(map, clientVersions.get(map.id()), MapCipher.encodeKey(key),
                                MapCipher.decrypt(encrypted, key))));
                fixed.ifPresentOrElse(fixedMap -> {
                    updated.add(fixedMap);
                    reversioned.add(fixedMap.id());
                }, () -> removed.add(map.id()));
            }
        }
        maps.saveAll(updated);
        maps.deleteAll(removed);
        int upToDate = known.size() - updated.size() - removed.size();
        return new ClientMapsSynchronization.Synchronized(client.description(), upToDate, reversioned, completed,
                removed);
    }

    private Optional<String> cellsOf(int mapId, String key) {
        return client.encryptedCells(mapId)
                .map(encrypted -> MapCipher.decrypt(encrypted, key))
                .filter(CellAlphabet::isCellData);
    }

    private static CellStatistics statisticsOf(List<GameMap> known) {
        CellStatistics.Builder statistics = CellStatistics.builder();
        known.forEach(map -> statistics.add(map.cellData()));
        return statistics.build();
    }

    private static GameMap withCells(GameMap map, String version, String key, String cells) {
        return new GameMap(map.id(), version, key, map.width(), map.height(), map.coordinates(), cells);
    }
}
