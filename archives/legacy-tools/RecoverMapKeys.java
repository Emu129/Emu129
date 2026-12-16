import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import fr.emu129.domain.world.cipher.CellStatistics;
import fr.emu129.domain.world.cipher.MapCipher;
import fr.emu129.domain.world.cipher.MapKeyRecovery;

/**
 * Retrouve la clé des cartes du client dont aucune source ne donne la bonne clé, avec le même
 * algorithme que le serveur au démarrage (MapKeyRecovery), appris sur les cellules déjà connues.
 *
 * Usage : java -cp emu-domain/target/classes RecoverMapKeys.java CELLULES_CONNUES ENTREE.tsv SORTIE.tsv
 *   CELLULES_CONNUES : une carte par ligne (cellules en clair)
 *   ENTREE.tsv       : id, cellules chiffrées du client (hexadécimal)
 *   SORTIE.tsv       : id, clé hexadécimale, cellules en clair (cartes dont la clé a été trouvée)
 */
public final class RecoverMapKeys {
    public static void main(String[] args) throws Exception {
        CellStatistics.Builder builder = CellStatistics.builder();
        Files.readAllLines(Path.of(args[0]), StandardCharsets.US_ASCII).forEach(builder::add);
        MapKeyRecovery recovery = new MapKeyRecovery(builder.build());
        List<String> out = new ArrayList<>();
        for (String line : Files.readAllLines(Path.of(args[1]), StandardCharsets.US_ASCII)) {
            String[] parts = line.split("\t");
            byte[] encrypted = HexFormat.of().parseHex(parts[1]);
            recovery.recover(encrypted).ifPresent(key -> out.add(parts[0] + "\t" + MapCipher.encodeKey(key) + "\t"
                    + MapCipher.decrypt(encrypted, key)));
        }
        Files.write(Path.of(args[2]), out, StandardCharsets.ISO_8859_1);
        System.out.println(out.size() + " / " + Files.readAllLines(Path.of(args[1])).size() + " clés retrouvées");
    }
}
