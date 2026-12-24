import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import fr.emu129.infrastructure.lang.LangSource;

/**
 * Convertit les fichiers lang de Dofus Retro au format de lang/text (une entrée par ligne).
 *
 * <pre>
 * mvn -q -pl emu-infrastructure -am compile
 * java -cp emu-infrastructure/target/classes tools/RetroLangToText.java /tmp/retro-lang jobs titles
 * java -cp emu-infrastructure/target/classes tools/RetroLangToText.java /tmp/retro-lang mon_fichier.swf
 * </pre>
 *
 * Un nom seul est téléchargé chez Ankama, dans la version annoncée par versions_fr.txt ; un chemin en .swf est lu
 * sur le disque ; sans nom, tous les fichiers sont pris. Le dossier de sortie doit rester hors du dépôt : on n'en
 * reprend que les entrées voulues dans lang/text.
 */
public class RetroLangToText {

    private static final String BASE = "https://dofusretro.cdn.ankama.com/static-data/612/lang/";
    private static final String SUFFIX = "_fr";
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length == 0) {
            System.err.println("Usage: RetroLangToText <output directory> [name | file.swf]...");
            System.exit(1);
        }
        Path output = Path.of(args[0]);
        List<String> wanted = Arrays.asList(args).subList(1, args.length);
        boolean downloads = wanted.isEmpty() || wanted.stream().anyMatch(name -> !name.endsWith(".swf"));
        Map<String, String> versions = downloads ? versions() : Map.of();
        Files.createDirectories(output);
        for (String name : wanted.isEmpty() ? versions.keySet() : wanted) {
            byte[] swf;
            String target;
            if (name.endsWith(".swf")) {
                swf = Files.readAllBytes(Path.of(name));
                target = Path.of(name).getFileName().toString().replaceFirst("(_fr)?(_\\d+)?\\.swf$", "");
            } else if (versions.containsKey(name)) {
                swf = download("swf/" + name + SUFFIX + "_" + versions.get(name) + ".swf");
                target = name;
            } else {
                System.err.println("Unknown lang file: " + name + ". Known: " + String.join(", ", versions.keySet()));
                System.exit(1);
                return;
            }
            Path file = output.resolve(target + SUFFIX + ".txt");
            String text = LangSource.toText(swf);
            Files.writeString(file, text);
            System.out.println(file + ": " + text.lines().count() + " lines");
        }
    }

    /** « &amp;f=jobs,fr,1398|titles,fr,1389|… » : la version de chaque fichier. */
    private static Map<String, String> versions() throws IOException, InterruptedException {
        Map<String, String> versions = new LinkedHashMap<>();
        String announced = new String(download("versions_fr.txt"), StandardCharsets.UTF_8).replaceFirst("^&f=", "");
        for (String entry : announced.split("\\|")) {
            String[] fields = entry.split(",");
            if (fields.length == 3) {
                versions.put(fields[0], fields[2]);
            }
        }
        return versions;
    }

    private static byte[] download(String path) throws IOException, InterruptedException {
        HttpResponse<byte[]> response = HTTP.send(HttpRequest.newBuilder(URI.create(BASE + path)).build(),
                HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() != 200) {
            throw new IOException("HTTP " + response.statusCode() + " for " + path);
        }
        return response.body();
    }
}
