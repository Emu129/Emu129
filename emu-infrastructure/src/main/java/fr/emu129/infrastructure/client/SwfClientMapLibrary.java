package fr.emu129.infrastructure.client;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

import fr.emu129.application.port.out.ClientMapLibrary;

/**
 * Lit les cartes du client 1.29 : data/maps/&lt;id&gt;_&lt;version&gt;X.swf. Le fichier est un SWF,
 * compressé (signature CWS) ou non (FWS) ; les cellules chiffrées y sont la plus longue chaîne
 * hexadécimale.
 */
public final class SwfClientMapLibrary implements ClientMapLibrary {

    private static final Pattern FILE_NAME = Pattern.compile("(\\d+)_(\\d+)X\\.swf");
    private static final int SWF_HEADER = 8;
    private static final int MIN_HEX_LENGTH = 200;
    private static final int BUFFER = 64 * 1024;

    private static final String NOT_CONFIGURED = "client maps folder (not configured)";

    /** Absent si aucun dossier n'est configuré : la synchronisation est alors sautée. */
    private final Path folder;
    private Map<Integer, Path> files;
    private Map<Integer, String> versions;

    public SwfClientMapLibrary(Path folder) {
        this.folder = Objects.requireNonNull(folder, "folder");
    }

    private SwfClientMapLibrary() {
        this.folder = null;
    }

    /** Dossier lu dans la configuration ; vide pour désactiver. */
    public static SwfClientMapLibrary configured(String folder) {
        return folder == null || folder.isBlank() ? new SwfClientMapLibrary() : new SwfClientMapLibrary(Path.of(folder));
    }

    @Override
    public boolean isAvailable() {
        return folder != null && Files.isDirectory(folder);
    }

    @Override
    public String description() {
        return folder == null ? NOT_CONFIGURED : folder.toAbsolutePath().normalize().toString();
    }

    @Override
    public synchronized Map<Integer, String> versions() {
        if (versions == null) {
            scan();
        }
        return versions;
    }

    @Override
    public Optional<byte[]> encryptedCells(int mapId) {
        versions();
        Path file = files.get(mapId);
        if (file == null) {
            return Optional.empty();
        }
        try {
            return longestHex(uncompressed(Files.readAllBytes(file))).map(SwfClientMapLibrary::parseHex);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + file, exception);
        }
    }

    /** Si une carte existe en plusieurs versions, la plus récente l'emporte, comme dans le client. */
    private void scan() {
        Map<Integer, Path> foundFiles = new HashMap<>();
        Map<Integer, String> foundVersions = new HashMap<>();
        if (isAvailable()) {
            try (Stream<Path> listing = Files.list(folder)) {
                listing.forEach(file -> {
                    Matcher name = FILE_NAME.matcher(file.getFileName().toString());
                    if (name.matches()) {
                        int id = Integer.parseInt(name.group(1));
                        String version = name.group(2);
                        String known = foundVersions.get(id);
                        if (known == null || known.compareTo(version) < 0) {
                            foundVersions.put(id, version);
                            foundFiles.put(id, file);
                        }
                    }
                });
            } catch (IOException exception) {
                throw new UncheckedIOException("Cannot list " + folder, exception);
            }
        }
        files = Map.copyOf(foundFiles);
        versions = Map.copyOf(foundVersions);
    }

    static byte[] uncompressed(byte[] swf) {
        if (swf.length < SWF_HEADER || swf[0] != 'C' || swf[1] != 'W' || swf[2] != 'S') {
            return swf;
        }
        Inflater inflater = new Inflater();
        inflater.setInput(swf, SWF_HEADER, swf.length - SWF_HEADER);
        try (ByteArrayOutputStream output = new ByteArrayOutputStream(swf.length * 4)) {
            byte[] buffer = new byte[BUFFER];
            while (!inflater.finished()) {
                int read = inflater.inflate(buffer);
                if (read == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    break;
                }
                output.write(buffer, 0, read);
            }
            return output.toByteArray();
        } catch (DataFormatException | IOException exception) {
            throw new IllegalArgumentException("Corrupted SWF", exception);
        } finally {
            inflater.end();
        }
    }

    /** Plus longue suite de chiffres hexadécimaux minuscules (au moins 200). */
    static Optional<String> longestHex(byte[] content) {
        int bestStart = 0;
        int bestLength = 0;
        int start = -1;
        for (int i = 0; i <= content.length; i++) {
            boolean hex = i < content.length && isLowerHex(content[i]);
            if (hex && start < 0) {
                start = i;
            } else if (!hex && start >= 0) {
                if (i - start > bestLength) {
                    bestStart = start;
                    bestLength = i - start;
                }
                start = -1;
            }
        }
        if (bestLength < MIN_HEX_LENGTH) {
            return Optional.empty();
        }
        return Optional.of(new String(Arrays.copyOfRange(content, bestStart, bestStart + bestLength - bestLength % 2),
                StandardCharsets.US_ASCII));
    }

    private static boolean isLowerHex(byte value) {
        return value >= '0' && value <= '9' || value >= 'a' && value <= 'f';
    }

    private static byte[] parseHex(String hex) {
        return HexFormat.of().parseHex(hex);
    }
}
