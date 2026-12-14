package fr.emu129.infrastructure.lang;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Les fichiers lang servis au client, avec la liste des serveurs remplacée par la nôtre :
 * versions_&lt;langue&gt;.txt annonce une version à nous du fichier « servers », que l'on fabrique
 * à partir de celui d'Ankama. Tous les autres fichiers sont servis tels quels.
 */
public final class LangFiles {

    private static final Logger LOGGER = LoggerFactory.getLogger(LangFiles.class);
    private static final Pattern LANGUAGE = Pattern.compile("[a-z]{2}");
    private static final String SERVERS = "servers";

    private final Path directory;
    private final ServerListPatcher patcher;
    private final Map<String, byte[]> patchedServerLists = new ConcurrentHashMap<>();
    private final Set<String> warned = ConcurrentHashMap.newKeySet();

    /** @param directory dossier qui contient lang/versions_fr.txt et lang/swf/ */
    public LangFiles(Path directory, ServerIdentity server) {
        this.directory = Objects.requireNonNull(directory, "directory");
        this.patcher = new ServerListPatcher(server);
    }

    /**
     * versions_&lt;langue&gt;.txt tel que le client doit le lire : chaque fichier annoncé existe vraiment
     * dans lang/swf (sinon sa version la plus récente présente est annoncée à la place), et le fichier
     * « servers » est remplacé par le nôtre. Un seul fichier introuvable suffit à arrêter le chargement
     * des fichiers lang dans le client : noms des PNJ, des cartes et raccourcis clavier manquent alors.
     */
    public Optional<String> versions(String language) {
        return entries(language).map(entries -> {
            StringBuilder versions = new StringBuilder("&f=");
            entries.forEach((name, version) -> versions.append(name).append(',').append(language).append(',')
                    .append(name.equals(SERVERS) ? String.valueOf(patcher.version()) : version).append('|'));
            return versions.toString();
        });
    }

    /** servers_&lt;langue&gt;_&lt;version&gt;.swf, pour la version que nous avons annoncée. */
    public Optional<byte[]> serverList(String language, int version) {
        if (version != patcher.version()) {
            return Optional.empty();
        }
        return entries(language).map(entries -> entries.get(SERVERS)).map(original ->
                patchedServerLists.computeIfAbsent(language, ignored -> patcher.patch(readBytes(
                        swf(language, SERVERS, original)))));
    }

    /** Fichiers annoncés par versions_&lt;langue&gt;.txt, dans l'ordre, avec la version réellement présente. */
    private Optional<Map<String, String>> entries(String language) {
        if (!LANGUAGE.matcher(language).matches() || !Files.isRegularFile(versionsFile(language))) {
            return Optional.empty();
        }
        Map<String, String> entries = new LinkedHashMap<>();
        Matcher entry = Pattern.compile("([A-Za-z]+)," + language + ",(\\d+)").matcher(read(versionsFile(language)));
        while (entry.find()) {
            String name = entry.group(1);
            String version = entry.group(2);
            if (!Files.isRegularFile(swf(language, name, version))) {
                Optional<String> present = latestPresentVersion(language, name);
                if (present.isPresent()) {
                    if (warned.add(language + name)) {
                        LOGGER.warn("lang/swf/{}_{}_{}.swf is missing: version {} announced instead", name,
                                language, version, present.get());
                    }
                    version = present.get();
                } else if (warned.add(language + name)) {
                    LOGGER.warn("lang/swf/{}_{}_{}.swf is missing and has no other version", name, language,
                            version);
                }
            }
            entries.put(name, version);
        }
        return Optional.of(entries);
    }

    private Optional<String> latestPresentVersion(String language, String name) {
        Pattern file = Pattern.compile(Pattern.quote(name + "_" + language + "_") + "(\\d+)\\.swf");
        try (Stream<Path> files = Files.list(directory.resolve("lang").resolve("swf"))) {
            return files.map(path -> file.matcher(path.getFileName().toString()))
                    .filter(Matcher::matches)
                    .map(matcher -> matcher.group(1))
                    .max(Comparator.comparingInt(Integer::parseInt));
        } catch (IOException exception) {
            return Optional.empty();
        }
    }

    private Path swf(String language, String name, String version) {
        return directory.resolve("lang").resolve("swf").resolve(name + "_" + language + "_" + version + ".swf");
    }

    private Path versionsFile(String language) {
        return directory.resolve("lang").resolve("versions_" + language + ".txt");
    }

    private static String read(Path file) {
        return new String(readBytes(file), StandardCharsets.ISO_8859_1);
    }

    private static byte[] readBytes(Path file) {
        try {
            return Files.readAllBytes(file);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + file, exception);
        }
    }
}
