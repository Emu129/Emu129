package fr.emu129.infrastructure.lang;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Objects;

/**
 * L'illustration du serveur dans la liste des serveurs : le client la lit dans ses propres fichiers
 * (clips/artworks/servers/&lt;id du serveur&gt;.swf). On y copie l'illustration choisie ; l'originale est
 * gardée une fois pour toutes à côté, en .swf.original.
 */
public final class ServerArtwork {

    private static final String ORIGINAL_SUFFIX = ".original";

    private final Path clientDirectory;

    public ServerArtwork(Path clientDirectory) {
        this.clientDirectory = Objects.requireNonNull(clientDirectory, "clientDirectory");
    }

    /**
     * @param serverId identifiant annoncé au client
     * @param image    numéro d'une illustration du client, ou chemin d'un fichier .swf
     * @return le fichier écrit dans le client
     */
    public Path install(int serverId, String image) {
        Path artworks = clientDirectory.resolve("clips").resolve("artworks").resolve("servers");
        if (!Files.isDirectory(artworks)) {
            throw new IllegalStateException("Client artworks folder not found: " + artworks);
        }
        Path source = image.chars().allMatch(Character::isDigit)
                ? artworks.resolve(image + ".swf")
                : Path.of(image);
        Path target = artworks.resolve(serverId + ".swf");
        Path original = artworks.resolve(serverId + ".swf" + ORIGINAL_SUFFIX);
        try {
            if (!Files.isRegularFile(source)) {
                throw new IllegalStateException("Server image not found: " + source.toAbsolutePath());
            }
            if (Files.isRegularFile(target) && !Files.exists(original)) {
                Files.copy(target, original);
            }
            Path sourceToCopy = source.normalize().equals(target.normalize()) && Files.exists(original)
                    ? original
                    : source;
            if (!Files.isRegularFile(target)
                    || !Arrays.equals(Files.readAllBytes(sourceToCopy), Files.readAllBytes(target))) {
                Files.copy(sourceToCopy, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return target;
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot install server image " + source, exception);
        }
    }
}
