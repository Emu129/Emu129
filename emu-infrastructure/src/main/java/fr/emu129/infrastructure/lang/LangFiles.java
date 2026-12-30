package fr.emu129.infrastructure.lang;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BinaryOperator;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.CRC32;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.infrastructure.lang.script.Expression;
import fr.emu129.infrastructure.lang.script.Expression.ArrayLiteral;
import fr.emu129.infrastructure.lang.script.Expression.IntegerValue;
import fr.emu129.infrastructure.lang.script.Expression.ObjectLiteral;
import fr.emu129.infrastructure.lang.script.Expression.Property;
import fr.emu129.infrastructure.lang.script.Expression.StringValue;
import fr.emu129.infrastructure.lang.script.Expression.Variable;
import fr.emu129.infrastructure.lang.script.ScriptWriter;
import fr.emu129.infrastructure.lang.script.Statement;
import fr.emu129.infrastructure.lang.script.Statement.SetMember;

/**
 * Les fichiers lang servis au client, compilés à la demande depuis leur source texte
 * (lang/text/&lt;nom&gt;_&lt;langue&gt;.txt).
 *
 * <p>Le client garde chaque fichier en cache selon le numéro annoncé par versions_&lt;langue&gt;.txt : ce numéro
 * est donc calculé à partir du texte, pour qu'une modification soit toujours rechargée. Le fichier « servers »
 * reçoit en plus l'entrée de chacun de nos serveurs. Dans tous les textes, ${server.name} et ${server.website} sont
 * remplacés par le nom et l'adresse du site, communs à tous nos serveurs.
 *
 * <p>D'autres fichiers n'ont pas de source dans lang/text : le serveur écrit leur texte depuis la base monde, pour que
 * le client montre toujours les données du jeu.
 */
public final class LangFiles {

    private static final Logger LOGGER = LoggerFactory.getLogger(LangFiles.class);
    private static final Pattern LANGUAGE = Pattern.compile("[a-z]{2}");
    private static final Pattern NAME = Pattern.compile("[A-Za-z]+");
    /** Une table du client, déclarée vide : « I.u = new Object(); ». */
    private static final Pattern DECLARATION = Pattern.compile("[A-Z]+(\\.[a-z]+)? = new (Object|Array)\\(\\);");
    private static final String SERVERS = "servers";
    private static final String NAME_PLACEHOLDER = "${server.name}";
    private static final String WEBSITE_PLACEHOLDER = "${server.website}";
    private static final String TEXT_SUFFIX = ".txt";
    /** Plage des versions calculées : au-dessus de celles d'Ankama, qui restent sous 1000. */
    private static final int VERSION_BASE = 10_000;
    private static final int VERSION_RANGE = 80_000;
    /** Date d'ouverture montrée par le client pour notre serveur : 1er janvier 2010. */
    private static final String OPENING_DATE = "1262300400000";

    private final Path directory;
    private final String name;
    private final List<ServerIdentity> servers;
    private final Map<String, Supplier<String>> generated;
    private final BinaryOperator<String> additions;
    private final Map<String, Compiled> compiled = new ConcurrentHashMap<>();
    private final Map<String, CompiledAdditions> compiledAdditions = new ConcurrentHashMap<>();
    private final Set<String> warned = ConcurrentHashMap.newKeySet();

    /** @param directory dossier qui contient lang/versions_fr.txt et lang/text/ */
    public LangFiles(Path directory, ServerIdentity server) {
        this(directory, server.name(), List.of(server), Map.of());
    }

    /**
     * @param directory dossier qui contient lang/versions_fr.txt et lang/text/
     * @param name      nom commun à tous les serveurs, dans les textes du client (« Compte … »)
     * @param servers   serveurs de jeu proposés au joueur
     * @param generated texte des fichiers que le serveur écrit lui-même, par nom, le même dans toutes les langues
     */
    public LangFiles(Path directory, String name, List<ServerIdentity> servers,
                     Map<String, Supplier<String>> generated) {
        this(directory, name, servers, generated, (file, language) -> "");
    }

    private LangFiles(Path directory, String name, List<ServerIdentity> servers,
                      Map<String, Supplier<String>> generated, BinaryOperator<String> additions) {
        this.additions = Objects.requireNonNull(additions, "additions");
        this.directory = Objects.requireNonNull(directory, "directory");
        this.name = Objects.requireNonNull(name, "name");
        if (servers.isEmpty()) {
            throw new IllegalArgumentException("At least one server is required");
        }
        this.servers = List.copyOf(servers);
        this.generated = Map.copyOf(generated);
    }

    /**
     * Une autre banque : les mêmes fichiers, complétés.
     *
     * @param additions lignes ajoutées à la fin d'un fichier, d'après son nom et sa langue ; vide pour aucune
     */
    public LangFiles completedWith(BinaryOperator<String> additions) {
        return new LangFiles(directory, name, servers, generated, additions);
    }

    /**
     * versions_&lt;langue&gt;.txt tel que le client doit le lire : les fichiers dans l'ordre d'Ankama (celui de
     * lang/versions_&lt;langue&gt;.txt, dont les numéros ne servent plus), puis ceux ajoutés dans lang/text.
     * Un fichier sans source texte n'est pas annoncé : un seul fichier introuvable suffirait à arrêter le
     * chargement des fichiers lang dans le client.
     */
    public Optional<String> versions(String language) {
        if (!LANGUAGE.matcher(language).matches() || !Files.isDirectory(textDirectory())) {
            return Optional.empty();
        }
        StringBuilder versions = new StringBuilder("&f=");
        names(language).forEach(name -> versions.append(name).append(',').append(language).append(',')
                .append(version(name, source(language, name))).append('|'));
        return Optional.of(versions.toString());
    }

    /** &lt;nom&gt;_&lt;langue&gt;_&lt;version&gt;.swf, seulement pour la version que nous annonçons. */
    public Optional<byte[]> swf(String name, String language, int version) {
        if (!LANGUAGE.matcher(language).matches() || !NAME.matcher(name).matches()
                || !generated.containsKey(name) && !Files.isRegularFile(textFile(language, name))) {
            return Optional.empty();
        }
        String source = source(language, name);
        int current = version(name, source);
        if (version != current) {
            return Optional.empty();
        }
        Compiled swf = compiled.compute(name + "_" + language, (key, cached) -> cached != null
                && cached.version() == current ? cached : new Compiled(current, compile(name, source, current)));
        return Optional.of(swf.bytes());
    }

    /**
     * Les seules lignes que cette banque ajoute, en un SWF : notre client les lit par-dessus les textes du jeu, sans
     * télécharger une seconde banque entière. Chaque table y est déclarée vide, comme au début du fichier d'origine.
     * Le client le redemande à chaque entrée sur un serveur : il n'est refait que si un des textes a changé.
     */
    public Optional<byte[]> additionsSwf(String language) {
        if (!LANGUAGE.matcher(language).matches() || !Files.isDirectory(textDirectory())) {
            return Optional.empty();
        }
        List<Addition> current = names(language).stream().filter(name -> !generated.containsKey(name))
                .map(name -> new Addition(textFile(language, name), additions.apply(name, language)))
                .filter(addition -> !addition.lines().isEmpty()).toList();
        List<FileTime> dates = current.stream().map(addition -> lastModified(addition.completed())).toList();
        return Optional.of(compiledAdditions.compute(language, (key, cached) -> cached != null
                && cached.additions().equals(current) && cached.dates().equals(dates) ? cached
                : new CompiledAdditions(current, dates, compileAdditions(current))).bytes());
    }

    private byte[] compileAdditions(List<Addition> additions) {
        StringBuilder source = new StringBuilder();
        for (Addition addition : additions) {
            new String(readBytes(addition.completed()), StandardCharsets.UTF_8).lines()
                    .filter(line -> DECLARATION.matcher(line).matches())
                    .forEach(line -> source.append(line).append('\n'));
            source.append(addition.lines()).append('\n');
        }
        return compile("additions", withServer(source.toString()), 0);
    }

    private static FileTime lastModified(Path file) {
        try {
            return Files.getLastModifiedTime(file);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + file, exception);
        }
    }

    private static byte[] compile(String name, String source, int version) {
        try {
            return LangSource.compile(source, version);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("lang/text/" + name + ": " + exception.getMessage(), exception);
        }
    }

    /** Le texte compilé : la source, avec le nom et le site du serveur, plus les entrées du fichier « servers ». */
    private String source(String language, String name) {
        Supplier<String> written = generated.get(name);
        if (written != null) {
            return written.get();
        }
        String text = withServer(followedBy(new String(readBytes(textFile(language, name)), StandardCharsets.UTF_8),
                additions.apply(name, language)));
        if (!name.equals(SERVERS)) {
            return text;
        }
        return followedBy(text, ScriptWriter.write(servers.stream()
                .<Statement>map(server -> serverEntry(language, server)).toList()));
    }

    private String withServer(String text) {
        return text.replace(NAME_PLACEHOLDER, escape(name))
                .replace(WEBSITE_PLACEHOLDER, escape(servers.getFirst().website()));
    }

    private static String followedBy(String text, String lines) {
        return text + (lines.isEmpty() || text.isEmpty() || text.endsWith("\n") ? "" : "\n") + lines;
    }

    /** Le texte tel qu'il s'écrit entre les guillemets d'une chaîne de la source. */
    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /** SR[id] = {rlng: [], date, c, t, p, l, n, d}, comme les entrées d'Ankama. */
    private static SetMember serverEntry(String language, ServerIdentity server) {
        return new SetMember(new Variable("SR"), new IntegerValue(server.id()), new ObjectLiteral(List.of(
                property("rlng", new ArrayLiteral(List.of())),
                property("date", new StringValue(OPENING_DATE)),
                property("c", new StringValue("0")),
                property("t", new IntegerValue(server.type().clientId())),
                property("p", new StringValue("4")),
                property("l", new StringValue(language)),
                property("d", new StringValue(server.description())),
                property("n", new StringValue(server.name())))));
    }

    private static Property property(String key, Expression value) {
        return new Property(new StringValue(key), value);
    }

    private static int version(String name, String source) {
        CRC32 crc = new CRC32();
        crc.update((name + "\n" + source).getBytes(StandardCharsets.UTF_8));
        return VERSION_BASE + (int) (crc.getValue() % VERSION_RANGE);
    }

    /** Noms dans l'ordre de versions_&lt;langue&gt;.txt, puis les autres sources présentes, par ordre alphabétique. */
    private List<String> names(String language) {
        Map<String, Boolean> names = new LinkedHashMap<>();
        Path manifest = directory.resolve("lang").resolve("versions_" + language + TEXT_SUFFIX);
        if (Files.isRegularFile(manifest)) {
            Matcher entry = Pattern.compile("([A-Za-z]+)," + language + ",\\d+")
                    .matcher(new String(readBytes(manifest), StandardCharsets.ISO_8859_1));
            while (entry.find()) {
                names.put(entry.group(1), Boolean.TRUE);
            }
        }
        List<String> present = new ArrayList<>();
        Pattern file = Pattern.compile("([A-Za-z]+)_" + language + Pattern.quote(TEXT_SUFFIX));
        try (Stream<Path> files = Files.list(textDirectory())) {
            files.map(path -> file.matcher(path.getFileName().toString())).filter(Matcher::matches)
                    .map(matcher -> matcher.group(1)).sorted().forEach(present::add);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot list " + textDirectory(), exception);
        }
        List<String> ordered = new ArrayList<>();
        names.keySet().forEach(name -> {
            if (present.contains(name)) {
                ordered.add(name);
            } else if (warned.add(language + name)) {
                LOGGER.warn("lang/text/{}_{}.txt is missing: file not announced to the client", name, language);
            }
        });
        present.stream().filter(name -> !names.containsKey(name)).forEach(ordered::add);
        generated.keySet().stream().filter(name -> !ordered.contains(name)).sorted().forEach(ordered::add);
        return ordered;
    }

    private Path textDirectory() {
        return directory.resolve("lang").resolve("text");
    }

    private Path textFile(String language, String name) {
        return textDirectory().resolve(name + "_" + language + TEXT_SUFFIX);
    }

    private static byte[] readBytes(Path file) {
        try {
            return Files.readAllBytes(file);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + file, exception);
        }
    }

    private record Compiled(int version, byte[] bytes) {
    }

    /** Les lignes que cette banque ajoute à la fin d'un fichier du jeu. */
    private record Addition(Path completed, String lines) {
    }

    /** @param dates dernière modification de chaque fichier complété, dans le même ordre */
    private record CompiledAdditions(List<Addition> additions, List<FileTime> dates, byte[] bytes) {
    }
}
