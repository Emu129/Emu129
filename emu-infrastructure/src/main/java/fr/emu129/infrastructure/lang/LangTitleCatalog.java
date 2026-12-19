package fr.emu129.infrastructure.lang;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.out.TitleCatalog;
import fr.emu129.domain.character.TitleTemplate;
import fr.emu129.infrastructure.lang.script.Expression;
import fr.emu129.infrastructure.lang.script.Expression.IntegerValue;
import fr.emu129.infrastructure.lang.script.Expression.ObjectLiteral;
import fr.emu129.infrastructure.lang.script.Expression.Property;
import fr.emu129.infrastructure.lang.script.Expression.StringValue;
import fr.emu129.infrastructure.lang.script.Expression.Variable;
import fr.emu129.infrastructure.lang.script.ScriptReader;
import fr.emu129.infrastructure.lang.script.Statement;
import fr.emu129.infrastructure.lang.script.Statement.SetMember;

/**
 * Les titres du client, lus dans la source texte du fichier lang « titles » (lang/text/titles_fr.txt) : ce que le
 * serveur propose est donc toujours ce que le client affiche. Une ligne PT[id] ajoutée au fichier ajoute un titre
 * des deux côtés, sans redémarrer : le fichier est relu quand il change.
 */
public final class LangTitleCatalog implements TitleCatalog {

    private static final Logger LOGGER = LoggerFactory.getLogger(LangTitleCatalog.class);
    private static final String TITLES = "PT";
    private static final String TITLES_FILE = "titles_fr.txt";

    private final Path file;
    private Cached cached = new Cached(null, List.of());
    private boolean missingReported;

    /** @param file lang/text/titles_&lt;langue&gt;.txt */
    public LangTitleCatalog(Path file) {
        this.file = Objects.requireNonNull(file, "file");
    }

    /**
     * Les titres en français, dans le dossier de emu.lang.directory : comme {@link LangFiles}, celui qui contient
     * lang/text/ (/dofus/lang dans l'image Docker, la racine du dépôt en local). Un dossier qui contient
     * directement text/ convient aussi.
     */
    public static LangTitleCatalog french(Path directory) {
        Path file = directory.resolve("lang").resolve("text").resolve(TITLES_FILE);
        return new LangTitleCatalog(Files.isRegularFile(file) ? file
                : directory.resolve("text").resolve(TITLES_FILE));
    }

    @Override
    public synchronized List<TitleTemplate> all() {
        if (!Files.isRegularFile(file)) {
            if (!missingReported) {
                missingReported = true;
                LOGGER.warn("Aucun titre : {} introuvable", file);
            }
            return List.of();
        }
        try {
            FileTime modified = Files.getLastModifiedTime(file);
            if (!modified.equals(cached.modified())) {
                cached = new Cached(modified, parse(Files.readString(file, StandardCharsets.UTF_8)));
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        } catch (IllegalArgumentException exception) {
            LOGGER.warn("Titres illisibles dans {} : {}", file, exception.getMessage());
        }
        return cached.titles();
    }

    /** Les entrées PT[id] = {t, c, pt} d'une source texte. */
    static List<TitleTemplate> parse(String text) {
        List<TitleTemplate> titles = new ArrayList<>();
        for (Statement statement : ScriptReader.read(text)) {
            if (statement instanceof SetMember member && member.target() instanceof Variable variable
                    && variable.name().equals(TITLES) && member.key() instanceof IntegerValue id
                    && member.value() instanceof ObjectLiteral entry) {
                Optional<String> title = string(entry, "t");
                if (title.isPresent()) {
                    titles.add(new TitleTemplate(id.value(), title.get(), integer(entry, "c").orElse(0xFFFFFF),
                            integer(entry, "pt").orElse(0)));
                }
            }
        }
        titles.sort(Comparator.comparingInt(TitleTemplate::id));
        return List.copyOf(titles);
    }

    private static Optional<String> string(ObjectLiteral entry, String key) {
        return property(entry, key).filter(StringValue.class::isInstance).map(value -> ((StringValue) value).value());
    }

    private static Optional<Integer> integer(ObjectLiteral entry, String key) {
        return property(entry, key).filter(IntegerValue.class::isInstance)
                .map(value -> ((IntegerValue) value).value());
    }

    private static Optional<Expression> property(ObjectLiteral entry, String key) {
        return entry.properties().stream()
                .filter(property -> property.key() instanceof StringValue name && name.value().equals(key))
                .map(Property::value)
                .findFirst();
    }

    private record Cached(FileTime modified, List<TitleTemplate> titles) {
    }
}
