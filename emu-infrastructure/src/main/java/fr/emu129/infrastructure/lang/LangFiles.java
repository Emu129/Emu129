package fr.emu129.infrastructure.lang;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Les fichiers lang servis au client, avec la liste des serveurs remplacée par la nôtre :
 * versions_&lt;langue&gt;.txt annonce une version à nous du fichier « servers », que l'on fabrique
 * à partir de celui d'Ankama. Tous les autres fichiers sont servis tels quels.
 */
public final class LangFiles {

    private static final Pattern LANGUAGE = Pattern.compile("[a-z]{2}");

    private final Path directory;
    private final ServerListPatcher patcher;
    private final Map<String, byte[]> patchedServerLists = new ConcurrentHashMap<>();

    /** @param directory dossier qui contient lang/versions_fr.txt et lang/swf/ */
    public LangFiles(Path directory, ServerIdentity server) {
        this.directory = Objects.requireNonNull(directory, "directory");
        this.patcher = new ServerListPatcher(server);
    }

    /** versions_&lt;langue&gt;.txt, avec notre version du fichier « servers » s'il y en a un. */
    public Optional<String> versions(String language) {
        if (!LANGUAGE.matcher(language).matches() || !Files.isRegularFile(versionsFile(language))) {
            return Optional.empty();
        }
        String versions = read(versionsFile(language));
        return Optional.of(originalServerListVersion(language).map(original -> versions.replace(
                serversEntry(language, original), serversEntry(language, String.valueOf(patcher.version()))))
                .orElse(versions));
    }

    /** servers_&lt;langue&gt;_&lt;version&gt;.swf, pour la version que nous avons annoncée. */
    public Optional<byte[]> serverList(String language, int version) {
        if (version != patcher.version()) {
            return Optional.empty();
        }
        return originalServerListVersion(language).map(original -> patchedServerLists.computeIfAbsent(language,
                ignored -> patcher.patch(readBytes(directory.resolve("lang").resolve("swf")
                        .resolve("servers_" + language + "_" + original + ".swf")))));
    }

    private Optional<String> originalServerListVersion(String language) {
        if (!LANGUAGE.matcher(language).matches() || !Files.isRegularFile(versionsFile(language))) {
            return Optional.empty();
        }
        Matcher entry = Pattern.compile("servers," + language + ",(\\d+)").matcher(read(versionsFile(language)));
        return entry.find() ? Optional.of(entry.group(1)) : Optional.empty();
    }

    private Path versionsFile(String language) {
        return directory.resolve("lang").resolve("versions_" + language + ".txt");
    }

    private static String serversEntry(String language, String version) {
        return "servers," + language + "," + version + "|";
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
