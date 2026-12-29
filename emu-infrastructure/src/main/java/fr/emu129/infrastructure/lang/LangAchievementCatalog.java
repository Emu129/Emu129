package fr.emu129.infrastructure.lang;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.out.AchievementCatalog;
import fr.emu129.domain.achievement.Achievement;
import fr.emu129.domain.achievement.Goal;
import fr.emu129.infrastructure.lang.script.Expression;
import fr.emu129.infrastructure.lang.script.Expression.ArrayLiteral;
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
 * Les succès du client, lus dans la source texte du fichier lang « achievements » : ce que le serveur suit est donc
 * toujours ce que le client affiche. Le fichier est relu quand il change.
 */
public final class LangAchievementCatalog implements AchievementCatalog {

    private static final Logger LOGGER = LoggerFactory.getLogger(LangAchievementCatalog.class);
    private static final String FILE = "achievements_fr.txt";
    private static final String ACHIEVEMENTS = "AC";
    private static final String OBJECTIVES = "ACO";
    /** La race « Protecteurs des ressources » du client : les 684 à 739, et le Charme Ensorcelé ajouté après. */
    private static final Set<Integer> RESOURCE_PROTECTORS = IntStream.concat(IntStream.rangeClosed(684, 739),
            IntStream.of(782)).boxed().collect(Collectors.toUnmodifiableSet());

    /** Le tirage de quêtes de Félix Nowel dans les objectifs du client, et les quêtes « Joyeux Nowel » qui en font partie. */
    private static final int GIFT_MISSIONS_POOL = 28;
    private static final Set<Integer> GIFT_MISSIONS = IntStream.rangeClosed(495, 523).boxed()
            .collect(Collectors.toUnmodifiableSet());

    private final Path file;
    private Cached cached = new Cached(null, List.of(), Map.of());
    private boolean missingReported;

    /** @param file lang/text/achievements_&lt;langue&gt;.txt */
    public LangAchievementCatalog(Path file) {
        this.file = Objects.requireNonNull(file, "file");
    }

    /** Les succès en français, dans le dossier de emu.lang.directory : voir {@link LangTitleCatalog#french}. */
    public static LangAchievementCatalog french(Path directory) {
        Path file = directory.resolve("lang").resolve("text").resolve(FILE);
        return new LangAchievementCatalog(Files.isRegularFile(file) ? file
                : directory.resolve("text").resolve(FILE));
    }

    @Override
    public synchronized List<Achievement> all() {
        if (!Files.isRegularFile(file)) {
            if (!missingReported) {
                missingReported = true;
                LOGGER.warn("Aucun succès : {} introuvable", file);
            }
            return List.of();
        }
        try {
            FileTime modified = Files.getLastModifiedTime(file);
            if (!modified.equals(cached.modified())) {
                String text = Files.readString(file, StandardCharsets.UTF_8);
                cached = new Cached(modified, parse(text), parseNames(text));
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        } catch (IllegalArgumentException exception) {
            LOGGER.warn("Succès illisibles dans {} : {}", file, exception.getMessage());
        }
        return cached.achievements();
    }

    @Override
    public synchronized Map<Integer, String> names() {
        all();
        return cached.names();
    }

    /** Le nom de chaque entrée AC. */
    static Map<Integer, String> parseNames(String text) {
        Map<Integer, String> names = new TreeMap<>();
        for (Statement statement : ScriptReader.read(text)) {
            if (statement instanceof SetMember member && member.key() instanceof IntegerValue key
                    && member.target() instanceof Variable variable && variable.name().equals(ACHIEVEMENTS)
                    && member.value() instanceof ObjectLiteral entry
                    && property(entry, "n") instanceof StringValue name) {
                names.put(key.value(), name.value());
            }
        }
        return Map.copyOf(names);
    }

    /** Les entrées AC (succès), ACO (objectifs) et AC[id].r.i (objets offerts) d'une source texte. */
    static List<Achievement> parse(String text) {
        Map<Integer, ObjectLiteral> achievements = new TreeMap<>();
        Map<Integer, ObjectLiteral> objectives = new HashMap<>();
        Map<Integer, Map<Integer, Integer>> items = new HashMap<>();
        for (Statement statement : ScriptReader.read(text)) {
            if (!(statement instanceof SetMember member) || !(member.key() instanceof IntegerValue key)) {
                continue;
            }
            if (member.target() instanceof Variable variable && member.value() instanceof ObjectLiteral entry) {
                if (variable.name().equals(ACHIEVEMENTS)) {
                    achievements.put(key.value(), entry);
                } else if (variable.name().equals(OBJECTIVES)) {
                    objectives.put(key.value(), entry);
                }
            } else if (member.value() instanceof IntegerValue quantity) {
                rewardedAchievement(member.target()).ifPresent(id ->
                        items.computeIfAbsent(id, unused -> new HashMap<>()).put(key.value(), quantity.value()));
            }
        }
        List<Achievement> parsed = new ArrayList<>();
        achievements.forEach((id, entry) -> parsed.add(new Achievement(id, integer(entry, "s", 0),
                integers(entry, "o").stream().filter(objectives::containsKey)
                        .map(objective -> new Achievement.Objective(objective, goal(objectives.get(objective))))
                        .toList(),
                integer(object(entry, "r"), "xp", 0), items.getOrDefault(id, Map.of()), title(object(entry, "r")))));
        // Sans objectif, un succès ne pourrait jamais être obtenu.
        parsed.removeIf(achievement -> achievement.objectives().isEmpty());
        return List.copyOf(parsed);
    }

    /** Le succès de AC[id].r.i. */
    private static OptionalInt rewardedAchievement(Expression target) {
        return target instanceof Member items && items.target() instanceof Member reward
                && reward.target() instanceof Member achievement
                && achievement.target() instanceof Variable variable && variable.name().equals(ACHIEVEMENTS)
                && achievement.key() instanceof IntegerValue id ? OptionalInt.of(id.value()) : OptionalInt.empty();
    }

    /** « ct » : titre du personnage ; « at » : titre du compte, donné ici au personnage. */
    private static OptionalInt title(ObjectLiteral reward) {
        int title = integer(reward, "ct", integer(reward, "at", 0));
        return title > 0 ? OptionalInt.of(title) : OptionalInt.empty();
    }

    /** Ce que demande un objectif, d'après son type (table ACT du client). */
    private static Goal goal(ObjectLiteral objective) {
        int type = integer(objective, "t", 0);
        ObjectLiteral asked = object(objective, "p");
        Set<Integer> monsters = new HashSet<>(integers(asked, "monsters"));
        Set<Integer> items = new HashSet<>(integers(asked, "items"));
        int count = Math.max(1, integer(asked, "count", 1));
        int level = integer(asked, "level", 1);
        return switch (type) {
            case 1 -> new Goal.BossInTrial(monsters, integer(asked, "challenge", 0));
            case 2 -> new Goal.DefeatMonsters(monsters, count);
            case 3 -> new Goal.BossInDungeon(monsters, new HashSet<>(integers(asked, "subareas")));
            case 4 -> new Goal.EarnAchievement(integer(asked, "achievement", 0));
            case 5 -> new Goal.DefeatInChallenge(monsters);
            case 9 -> new Goal.FinishQuest(integer(asked, "quest", 0));
            case 11 -> new Goal.ReachLevel(level);
            case 13 -> new Goal.ReachPoints(integer(asked, "points", 0));
            case 14 -> new Goal.DiscoverMap(integer(asked, "map", 0));
            case 15 -> new Goal.DiscoverSubarea(integer(asked, "subarea", 0));
            case 17 -> new Goal.Craft(count, false);
            case 18 -> new Goal.PractiseJobs(count, level);
            case 19 -> new Goal.Harvest(count);
            case 20 -> new Goal.DefeatMonsters(RESOURCE_PROTECTORS, count);
            case 21 -> new Goal.Craft(count, true);
            case 22 -> new Goal.HireCrafter(count);
            case 23 -> new Goal.MergeRunes(count);
            case 24 -> new Goal.CrushRunes(count);
            case 26 -> integers(asked, "pool").equals(List.of(GIFT_MISSIONS_POOL))
                    ? new Goal.FinishQuests(GIFT_MISSIONS, count) : new Goal.OutOfReach(type, count);
            case 28 -> new Goal.CastrateMounts(count);
            case 29 -> new Goal.FreeMounts(count);
            case 30 -> new Goal.BreedMounts(count);
            case 31 -> new Goal.BreedMount(integer(asked, "model", 0));
            case 32 -> new Goal.CaptureMount(integer(asked, "model", 0));
            case 33 -> new Goal.SucceedChallenges(count);
            case 34, 35 -> new Goal.DefeatWearing(items, monsters, count);
            case 36 -> new Goal.ConsumeItems(items, count);
            case 37 -> new Goal.MateMounts(count);
            default -> new Goal.OutOfReach(type, count);
        };
    }

    private static int integer(ObjectLiteral entry, String key, int missing) {
        return property(entry, key) instanceof IntegerValue value ? value.value() : missing;
    }

    private static List<Integer> integers(ObjectLiteral entry, String key) {
        return property(entry, key) instanceof ArrayLiteral array ? array.elements().stream()
                .filter(IntegerValue.class::isInstance).map(value -> ((IntegerValue) value).value()).toList()
                : List.of();
    }

    private static ObjectLiteral object(ObjectLiteral entry, String key) {
        return property(entry, key) instanceof ObjectLiteral value ? value : new ObjectLiteral(List.of());
    }

    private static Expression property(ObjectLiteral entry, String key) {
        return entry.properties().stream()
                .filter(property -> property.key() instanceof StringValue name && name.value().equals(key))
                .map(Property::value)
                .findFirst().orElseGet(Expression.UndefinedValue::new);
    }

    private record Cached(FileTime modified, List<Achievement> achievements, Map<Integer, String> names) {
    }
}
