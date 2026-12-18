package fr.emu129.infrastructure.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Objects;

/**
 * Le panel admin du client (Maj + clic sur un personnage, pour un compte maître du jeu) : le client le lit
 * dans le fichier menuadmin.xml de son propre dossier, à côté de Dofus.exe. On y écrit le menu du serveur,
 * ou un fichier choisi ; un menuadmin.xml déjà présent et différent est gardé une fois pour toutes à côté,
 * en menuadmin.xml.original.
 */
public final class AdminMenuFile {

    public static final String FILE_NAME = "menuadmin.xml";
    /** Le menu fourni avec le serveur, une entrée au moins pour chaque commande de la console. */
    public static final String BUILT_IN_RESOURCE = "/client/" + FILE_NAME;

    private static final String ORIGINAL_SUFFIX = ".original";

    private final Path clientDirectory;

    public AdminMenuFile(Path clientDirectory) {
        this.clientDirectory = Objects.requireNonNull(clientDirectory, "clientDirectory");
    }

    /** Contenu du menu fourni avec le serveur. */
    public static byte[] builtInMenu() {
        try (InputStream input = AdminMenuFile.class.getResourceAsStream(BUILT_IN_RESOURCE)) {
            if (input == null) {
                throw new IllegalStateException("Built-in admin menu not found: " + BUILT_IN_RESOURCE);
            }
            return input.readAllBytes();
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read the built-in admin menu", exception);
        }
    }

    /**
     * @param source chemin d'un menu à installer à la place de celui du serveur ; vide pour celui du serveur
     * @return le fichier écrit dans le client
     */
    public Path install(String source) {
        if (!Files.isDirectory(clientDirectory)) {
            throw new IllegalStateException("Client folder not found: " + clientDirectory.toAbsolutePath());
        }
        Path target = clientDirectory.resolve(FILE_NAME);
        Path original = clientDirectory.resolve(FILE_NAME + ORIGINAL_SUFFIX);
        try {
            byte[] content = source.isBlank() ? builtInMenu() : read(Path.of(source));
            if (Files.isRegularFile(target)) {
                byte[] current = Files.readAllBytes(target);
                if (Arrays.equals(current, content)) {
                    return target;
                }
                if (!Files.exists(original) && !Arrays.equals(current, builtInMenu())) {
                    Files.write(original, current);
                }
            }
            Files.write(target, content);
            return target;
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot install the admin menu in " + clientDirectory, exception);
        }
    }

    private static byte[] read(Path source) throws IOException {
        if (!Files.isRegularFile(source)) {
            throw new IllegalStateException("Admin menu not found: " + source.toAbsolutePath());
        }
        return Files.readAllBytes(source);
    }
}
