package fr.emu129.application.service.world;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.port.in.world.ClientMapsSynchronization;
import fr.emu129.application.port.in.world.ClientMapsSynchronization.Synchronized;
import fr.emu129.application.port.out.ClientMapLibrary;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.cipher.MapCipher;

class SynchronizeClientMapsServiceTest {

    private static final String OLD = "0706131721";
    private static final String NEW = "0908261118";
    private static final String[] CELLS = {"Hhaaeaaaaa", "HhGaeaaaaa", "GhaaeaaaaW", "Hhbaeaaaaa", "HhWaeaaaaa"};

    private final SplittableRandom random = new SplittableRandom(7);
    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final FakeClient client = new FakeClient();
    private final SynchronizeClientMapsService service = new SynchronizeClientMapsService(client, maps);

    /** Vingt cartes identiques des deux côtés, qui servent aussi d'exemples pour retrouver les clés. */
    SynchronizeClientMapsServiceTest() {
        for (int id = 1; id <= 20; id++) {
            String key = key(150);
            String cells = cellData();
            maps.saveAll(List.of(map(id, OLD, MapCipher.encodeKey(key), cells)));
            client.add(id, OLD, encrypt(cells, key));
        }
    }

    @Test
    void leavesAnAlignedDatabaseUntouched() {
        ClientMapsSynchronization result = service.synchronize();

        assertThat(result).isInstanceOfSatisfying(Synchronized.class, done -> {
            assertThat(done.upToDate()).isEqualTo(20);
            assertThat(done.changedAnything()).isFalse();
        });
    }

    @Test
    void switchesAMapToTheClientVersionWithTheKeyFoundInItsFile() {
        String clientKey = key(140);
        String clientCells = cellData();
        maps.saveAll(List.of(map(30, NEW, MapCipher.encodeKey(key(150)), cellData())));
        client.add(30, OLD, encrypt(clientCells, clientKey));

        ClientMapsSynchronization result = service.synchronize();

        assertThat(result).isInstanceOfSatisfying(Synchronized.class,
                done -> {
                    assertThat(done.reversioned()).containsExactly(30);
                    assertThat(done.wantedFiles()).containsExactly("30_" + NEW + "X.swf");
                });
        GameMap fixed = maps.findById(30).orElseThrow();
        assertThat(fixed.version()).isEqualTo(OLD);
        assertThat(MapCipher.decodeKey(fixed.key())).isEqualTo(clientKey);
        assertThat(fixed.cellData()).isEqualTo(clientCells);
    }

    @Test
    void readsMissingCellsFromTheClientFileWithTheKnownKey() {
        String key = key(150);
        String cells = cellData();
        maps.saveAll(List.of(map(31, OLD, MapCipher.encodeKey(key), "")));
        client.add(31, OLD, encrypt(cells, key));

        ClientMapsSynchronization result = service.synchronize();

        assertThat(result).isInstanceOfSatisfying(Synchronized.class,
                done -> assertThat(done.completed()).containsExactly(31));
        assertThat(maps.findById(31).orElseThrow().cellData()).isEqualTo(cells);
    }

    @Test
    void switchesAMapWithUnreadableCellsToTheClientVersion() {
        String clientKey = key(140);
        String clientCells = cellData();
        maps.saveAll(List.of(map(33, NEW, MapCipher.encodeKey(key(150)), "")));
        client.add(33, OLD, encrypt(clientCells, clientKey));

        service.synchronize();

        assertThat(maps.findById(33).orElseThrow().cellData()).isEqualTo(clientCells);
    }

    @Test
    void reportsMapsTheClientCannotShowAndKeepsThem() {
        maps.saveAll(List.of(map(32, OLD, "", "")));

        ClientMapsSynchronization result = service.synchronize();

        assertThat(result).isInstanceOfSatisfying(Synchronized.class,
                done -> assertThat(done.unusable()).containsExactly(32));
        assertThat(maps.findById(32)).isPresent();
    }

    @Test
    void touchesNothingWhenTheFolderLooksLikeAnotherClient() {
        for (int id = 100; id < 110; id++) {
            maps.saveAll(List.of(map(id, OLD, "", "")));
        }

        ClientMapsSynchronization result = service.synchronize();

        assertThat(result).isInstanceOf(ClientMapsSynchronization.Mismatched.class);
        assertThat(maps.count()).isEqualTo(30);
    }

    @Test
    void isSkippedWithoutClientFolder() {
        client.available = false;

        assertThat(service.synchronize()).isInstanceOf(ClientMapsSynchronization.Skipped.class);
        assertThat(maps.count()).isEqualTo(20);
    }

    private static GameMap map(int id, String version, String key, String cells) {
        return new GameMap(id, version, key, 15, 17, MapCoordinates.UNKNOWN, cells);
    }

    private String cellData() {
        StringBuilder data = new StringBuilder();
        for (int cell = 0; cell < 479; cell++) {
            data.append(CELLS[Math.min(CELLS.length - 1, (int) (-Math.log(random.nextDouble()) * 1.5))]);
        }
        return data.toString();
    }

    private String key(int length) {
        StringBuilder key = new StringBuilder();
        for (int i = 0; i < length; i++) {
            key.append((char) random.nextInt(MapCipher.FIRST_KEY_CHARACTER, MapCipher.LAST_KEY_CHARACTER + 1));
        }
        return key.toString();
    }

    private static byte[] encrypt(String plain, String key) {
        int shift = MapCipher.shift(key);
        byte[] encrypted = new byte[plain.length()];
        for (int i = 0; i < encrypted.length; i++) {
            encrypted[i] = (byte) (plain.charAt(i) ^ key.charAt((i + shift) % key.length()));
        }
        return encrypted;
    }

    private static final class FakeClient implements ClientMapLibrary {

        private final Map<Integer, String> versions = new HashMap<>();
        private final Map<Integer, byte[]> files = new HashMap<>();
        private boolean available = true;

        void add(int id, String version, byte[] encrypted) {
            versions.put(id, version);
            files.put(id, encrypted);
        }

        @Override
        public boolean isAvailable() {
            return available;
        }

        @Override
        public String description() {
            return "test client";
        }

        @Override
        public Map<Integer, String> versions() {
            return versions;
        }

        @Override
        public Optional<byte[]> encryptedCells(int mapId) {
            return Optional.ofNullable(files.get(mapId));
        }
    }
}
