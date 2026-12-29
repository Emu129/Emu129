package fr.emu129.infrastructure.lang;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.out.EncyclopediaTexts;
import fr.emu129.infrastructure.lang.script.Expression;
import fr.emu129.infrastructure.lang.script.Expression.IntegerValue;
import fr.emu129.infrastructure.lang.script.Expression.Member;
import fr.emu129.infrastructure.lang.script.Expression.ObjectLiteral;
import fr.emu129.infrastructure.lang.script.Expression.Property;
import fr.emu129.infrastructure.lang.script.Expression.StringValue;
import fr.emu129.infrastructure.lang.script.Expression.Variable;
import fr.emu129.infrastructure.lang.script.ScriptReader;
import fr.emu129.infrastructure.lang.script.Statement;
import fr.emu129.infrastructure.lang.script.Statement.SetMember;

/**
 * Textes de l'encyclopédie, lus dans les sources des fichiers lang du client (lang/text) : effets (effects),
 * descriptions et dessins des objets (items), familles des monstres (monsters). Lus une fois, au premier besoin.
 */
public final class LangEncyclopediaTexts implements EncyclopediaTexts {

    private static final Logger LOGGER = LoggerFactory.getLogger(LangEncyclopediaTexts.class);
    /** « {~1~2 à } » : le texte n'apparaît que si les paramètres cités ont une valeur. */
    private static final Pattern CONDITIONAL = Pattern.compile("\\{~((?:\\d~?)+)([^}]*)}");
    private static final Pattern PARAMETER = Pattern.compile("#(\\d)");

    private final Path directory;
    private volatile Texts texts;

    /** @param directory lang/text, qui contient effects_fr.txt, items_fr.txt et monsters_fr.txt */
    public LangEncyclopediaTexts(Path directory) {
        this.directory = Objects.requireNonNull(directory, "directory");
    }

    /** Le dossier lang/text de emu.lang.directory, comme {@link LangTitleCatalog#french(Path)}. */
    public static LangEncyclopediaTexts french(Path directory) {
        Path text = directory.resolve("lang").resolve("text");
        return new LangEncyclopediaTexts(Files.isDirectory(text) ? text : directory.resolve("text"));
    }

    @Override
    public Optional<String> effect(int effectId, int min, int max) {
        return Optional.ofNullable(texts().effects.get(effectId)).flatMap(template -> describe(template, min, max));
    }

    @Override
    public Optional<String> itemDescription(int itemId) {
        return Optional.ofNullable(texts().itemDescriptions.get(itemId));
    }

    @Override
    public Optional<String> monsterFamily(int monsterId) {
        Texts current = texts();
        return Optional.ofNullable(current.monsterRaces.get(monsterId)).map(current.raceNames::get);
    }

    @Override
    public Optional<String> itemImage(int itemId) {
        return Optional.ofNullable(texts().itemImages.get(itemId));
    }

    /**
     * Texte d'un effet comme le client le compose : #1 la valeur basse, #2 la haute (absente si la fourchette
     * n'en est pas une). Un effet qui cite #3 ou #4 (sort, métier, nom…) n'a pas de sens sans l'objet réel : vide.
     */
    static Optional<String> describe(String template, int min, int max) {
        if (template == null || template.isBlank() || template.equals("null")
                || template.contains("#3") || template.contains("#4")) {
            return Optional.empty();
        }
        String[] parameters = {null, Integer.toString(min), max > min ? Integer.toString(max) : null};
        Matcher conditional = CONDITIONAL.matcher(template);
        StringBuilder text = new StringBuilder();
        while (conditional.find()) {
            boolean shown = true;
            for (String index : conditional.group(1).split("~")) {
                if (!index.isEmpty()) {
                    int parameter = Integer.parseInt(index);
                    shown &= parameter < parameters.length && parameters[parameter] != null;
                }
            }
            conditional.appendReplacement(text, Matcher.quoteReplacement(shown ? conditional.group(2) : ""));
        }
        conditional.appendTail(text);
        Matcher parameter = PARAMETER.matcher(text.toString());
        StringBuilder result = new StringBuilder();
        while (parameter.find()) {
            int index = Integer.parseInt(parameter.group(1));
            String value = index < parameters.length && parameters[index] != null ? parameters[index] : "";
            parameter.appendReplacement(result, Matcher.quoteReplacement(value));
        }
        parameter.appendTail(result);
        String described = result.toString().replaceAll("\\s+", " ").strip();
        return described.isEmpty() ? Optional.empty() : Optional.of(described);
    }

    private Texts texts() {
        Texts current = texts;
        if (current == null) {
            synchronized (this) {
                current = texts;
                if (current == null) {
                    current = new Texts();
                    Texts loading = current;
                    read("effects_fr.txt", (line, entry) -> {
                        if (line.key() instanceof IntegerValue id && isVariable(line.target(), "E")) {
                            string(entry, "d").ifPresent(text -> loading.effects.put(id.value(), text));
                        }
                    });
                    read("items_fr.txt", (line, entry) -> {
                        if (line.key() instanceof IntegerValue id && line.target() instanceof Member member
                                && isVariable(member.target(), "I") && member.key() instanceof StringValue name
                                && name.value().equals("u")) {
                            string(entry, "d").filter(text -> !text.isBlank())
                                    .ifPresent(text -> loading.itemDescriptions.put(id.value(), text));
                            // g : 0 pour les objets sans dessin
                            integer(entry, "g").filter(image -> image > 0).ifPresent(image ->
                                    integer(entry, "t").ifPresent(type -> loading.itemImages.put(id.value(),
                                            "items/" + type + "/" + image)));
                        }
                    });
                    read("monsters_fr.txt", (line, entry) -> {
                        if (line.key() instanceof IntegerValue id) {
                            if (isVariable(line.target(), "M")) {
                                integer(entry, "b").ifPresent(race -> loading.monsterRaces.put(id.value(), race));
                            } else if (isVariable(line.target(), "MR")) {
                                string(entry, "n").ifPresent(name -> loading.raceNames.put(id.value(), name));
                            }
                        }
                    });
                    texts = current;
                }
            }
        }
        return current;
    }

    /** Les lignes X[id] = {…} d'une source lang ; un fichier absent ou illisible ne donne rien. */
    private void read(String name, BiConsumer<SetMember, ObjectLiteral> entries) {
        Path file = directory.resolve(name);
        if (!Files.isRegularFile(file)) {
            LOGGER.warn("Encyclopédie : {} introuvable", file);
            return;
        }
        try {
            for (Statement statement : ScriptReader.read(Files.readString(file, StandardCharsets.UTF_8))) {
                if (statement instanceof SetMember member && member.value() instanceof ObjectLiteral entry) {
                    entries.accept(member, entry);
                }
            }
        } catch (IOException | IllegalArgumentException exception) {
            LOGGER.warn("Encyclopédie : {} illisible : {}", file, exception.getMessage());
        }
    }

    /** La variable X de « X[id] = … ». */
    private static boolean isVariable(Expression expression, String name) {
        return expression instanceof Variable variable && variable.name().equals(name);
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

    private static final class Texts {
        final Map<Integer, String> effects = new HashMap<>();
        final Map<Integer, String> itemDescriptions = new HashMap<>();
        final Map<Integer, Integer> monsterRaces = new HashMap<>();
        final Map<Integer, String> itemImages = new HashMap<>();
        final Map<Integer, String> raceNames = new HashMap<>();
    }
}
