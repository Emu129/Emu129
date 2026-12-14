package fr.emu129.infrastructure.world;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.out.WorldArchive;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.Teleporter;
import fr.emu129.domain.world.Zaap;

/** Archive du monde au format d'export MySQL des émulateurs 1.29 (cartes, expérience, PNJ, monstres…). */
public final class MysqlDumpWorldArchive implements WorldArchive {

    private static final Logger LOGGER = LoggerFactory.getLogger(MysqlDumpWorldArchive.class);
    private static final int COORDINATE_PARTS = 3;
    private static final int FIXED_MEMBER_PARTS = 3;
    private static final int DIALOG_ACTION = 1;
    private static final int DUNGEON_TELEPORT_ACTION = 15;
    private static final int TELEPORT_ACTION = 0;
    private static final int ON_STOP_EVENT = 1;
    private static final String NO_CONDITION = "-1";

    private final Path dump;
    private final MysqlDumpReader reader;

    public MysqlDumpWorldArchive(Path dump) {
        this.dump = Objects.requireNonNull(dump, "dump").toAbsolutePath().normalize();
        this.reader = new MysqlDumpReader(this.dump);
    }

    @Override
    public boolean isAvailable() {
        return Files.isRegularFile(dump);
    }

    @Override
    public String description() {
        return dump.toString();
    }

    @Override
    public ExperienceTable readExperience() {
        Map<Integer, Long> floors = new HashMap<>();
        reader.readTable("experience", row -> floors.put(row.integer("lvl"), row.longInteger("perso")));
        repairDecreasingLevels(floors);
        return ExperienceTable.of(floors);
    }

    /**
     * Certains exports contiennent une coquille (ex. niveau 151 plus bas que le 150) : la valeur fautive
     * est remplacée par le milieu de ses deux voisins, et signalée.
     */
    static void repairDecreasingLevels(Map<Integer, Long> floors) {
        for (int level = 2; floors.containsKey(level + 1); level++) {
            Long previous = floors.get(level - 1);
            Long current = floors.get(level);
            Long next = floors.get(level + 1);
            if (previous != null && current != null && current < previous && next > previous) {
                long repaired = previous + (next - previous) / 2;
                LOGGER.warn("Experience of level {} ({}) is lower than level {}: replaced by {}", level, current,
                        level - 1, repaired);
                floors.put(level, repaired);
            }
        }
    }

    @Override
    public void readMaps(Consumer<GameMap> consumer) {
        reader.readTable("maps", row -> consumer.accept(new GameMap(
                row.integer("id"),
                row.text("date"),
                row.text("key"),
                row.integer("width"),
                row.integer("heigth"),
                coordinates(row.integer("id"), row.text("mappos")),
                row.text("mapData"))));
    }

    /**
     * Table scripted_cells : seules les téléportations sans condition, déclenchées à l'arrêt sur la
     * cellule (action 0, événement 1), sont reprises. Les autres actions viendront avec leurs systèmes.
     */
    @Override
    public void readTeleporters(Consumer<Teleporter> consumer) {
        int[] skipped = {0};
        reader.readTable("scripted_cells", row -> {
            Optional<Teleporter> teleporter = toTeleporter(row);
            if (teleporter.isPresent()) {
                consumer.accept(teleporter.get());
            } else {
                skipped[0]++;
            }
        });
        if (skipped[0] > 0) {
            LOGGER.info("{} scripted cells skipped (conditions or actions not supported yet)", skipped[0]);
        }
    }

    private static Optional<Teleporter> toTeleporter(MysqlDumpReader.Row row) {
        String condition = row.text("Conditions").trim();
        if (row.integer("ActionID") != TELEPORT_ACTION || row.integer("EventID") != ON_STOP_EVENT
                || !(condition.isEmpty() || NO_CONDITION.equals(condition))) {
            return Optional.empty();
        }
        String[] target = row.text("ActionsArgs").split(",");
        try {
            if (target.length >= 2) {
                return Optional.of(new Teleporter(
                        new MapPosition(row.integer("MapID"), row.integer("CellID")),
                        new MapPosition(Integer.parseInt(target[0].trim()), Integer.parseInt(target[1].trim()))));
            }
        } catch (IllegalArgumentException e) {
            LOGGER.debug("Unreadable teleporter {}", row.values());
        }
        return Optional.empty();
    }

    @Override
    public void readNpcTemplates(Consumer<NpcTemplate> consumer) {
        reader.readTable("npc_template", row -> consumer.accept(new NpcTemplate(
                row.integer("id"),
                row.integer("gfxID"),
                row.integer("scaleX"),
                row.integer("scaleY"),
                row.integer("sex"),
                row.integer("color1"),
                row.integer("color2"),
                row.integer("color3"),
                row.text("accessories"),
                row.integer("extraClip"),
                row.integer("customArtWork"),
                row.has("initQuestion") ? row.integer("initQuestion") : NpcTemplate.NO_DIALOG)));
    }

    @Override
    public void readNpcSpawns(Consumer<NpcSpawn> consumer) {
        reader.readTable("npcs", row -> consumer.accept(new NpcSpawn(
                row.integer("npcid"),
                new MapPosition(row.integer("mapid"), row.integer("cellid")),
                Orientation.fromId(row.integer("orientation")).orElse(Orientation.DEFAULT))));
    }

    /** Table npc_questions : réponses et paramètres séparés par des points-virgules. */
    @Override
    public void readNpcQuestions(Consumer<NpcQuestion> consumer) {
        reader.readTable("npc_questions", row -> consumer.accept(new NpcQuestion(
                row.integer("ID"),
                splitList(row.text("params")),
                splitList(row.text("responses")).stream().map(MysqlDumpWorldArchive::parseNumber)
                        .flatMap(Optional::stream).toList())));
    }

    /**
     * Table npc_reponses_actions : plusieurs lignes par réponse, dans l'ordre. Types repris : 1 (question
     * suivante, ou « DV » pour fermer), 0 (téléportation « carte,cellule ») et 15 (téléportation de donjon
     * sans objet requis). Les autres sont gardés comme non gérés.
     */
    @Override
    public void readNpcAnswers(Consumer<NpcAnswer> consumer) {
        Map<Integer, List<AnswerAction>> answers = new LinkedHashMap<>();
        reader.readTable("npc_reponses_actions", row -> answers
                .computeIfAbsent(row.integer("ID"), id -> new ArrayList<>())
                .add(toAnswerAction(row.integer("type"), row.text("args").trim())));
        answers.forEach((id, actions) -> consumer.accept(new NpcAnswer(id, actions)));
    }

    private static AnswerAction toAnswerAction(int type, String arguments) {
        String[] parts = arguments.split(",");
        if (type == DIALOG_ACTION) {
            if ("DV".equalsIgnoreCase(arguments)) {
                return new AnswerAction.EndDialog();
            }
            Optional<Integer> question = parseNumber(arguments);
            return question.<AnswerAction>map(AnswerAction.AskQuestion::new).orElseGet(AnswerAction.EndDialog::new);
        }
        boolean freeDungeonTeleport = type == DUNGEON_TELEPORT_ACTION && parts.length >= 3 && "0".equals(parts[2].trim());
        if ((type == TELEPORT_ACTION || freeDungeonTeleport) && parts.length >= 2) {
            Optional<Integer> map = parseNumber(parts[0]);
            Optional<Integer> cell = parseNumber(parts[1]);
            if (map.isPresent() && cell.isPresent()) {
                return new AnswerAction.Teleport(new MapPosition(map.get(), cell.get()));
            }
        }
        return new AnswerAction.NotSupported(type, arguments);
    }

    @Override
    public void readZaaps(Consumer<Zaap> consumer) {
        reader.readTable("zaaps", row -> consumer.accept(
                new Zaap(new MapPosition(row.integer("mapID"), row.integer("cellID")))));
    }

    private static List<String> splitList(String text) {
        return text.isBlank() ? List.of()
                : Arrays.stream(text.split(";")).map(String::trim).filter(part -> !part.isEmpty()).toList();
    }

    /**
     * Colonne grades : « niveau@résistances » par grade, séparés par « | ». Les entrées sans résistances
     * (souvent un « 1@ » final) ne sont pas de vrais grades.
     */
    @Override
    public void readMonsters(Consumer<MonsterTemplate> consumer) {
        reader.readTable("monsters", row -> {
            List<Integer> levels = new ArrayList<>();
            for (String grade : row.text("grades").split("\\|")) {
                int separator = grade.indexOf('@');
                if (separator > 0 && separator < grade.length() - 1) {
                    parseNumber(grade.substring(0, separator)).ifPresent(levels::add);
                }
            }
            String colors = row.text("colors").isBlank() ? MonsterTemplate.DEFAULT_COLORS : row.text("colors");
            consumer.accept(new MonsterTemplate(row.integer("id"), row.text("name"), row.integer("gfxID"), colors,
                    levels));
        });
    }

    /** Table maps : colonne monsters « |monstre,niveau|… », numgroup et groupmaxsize, quand l'export les a. */
    @Override
    public void readMonsterRules(Consumer<MapMonsterRules> consumer) {
        reader.readTable("maps", row -> {
            if (!row.has("monsters") || !row.has("numgroup") || !row.has("groupmaxsize")) {
                return;
            }
            List<MonsterGrade> pool = new ArrayList<>();
            for (String entry : row.text("monsters").split("\\|")) {
                String[] parts = entry.split(",");
                if (parts.length == 2) {
                    Optional<Integer> monster = parseNumber(parts[0]);
                    Optional<Integer> level = parseNumber(parts[1]);
                    if (monster.isPresent() && level.isPresent()) {
                        pool.add(new MonsterGrade(monster.get(), level.get()));
                    }
                }
            }
            if (!pool.isEmpty()) {
                consumer.accept(new MapMonsterRules(row.integer("id"), pool,
                        Math.max(0, row.integer("numgroup")), Math.max(0, row.integer("groupmaxsize"))));
            }
        });
    }

    /** Table mobgroups_fix : « monstre,niveau min,niveau max » par membre, séparés par « ; ». */
    @Override
    public void readFixedMonsterGroups(Consumer<FixedMonsterGroup> consumer) {
        reader.readTable("mobgroups_fix", row -> {
            List<FixedMonsterGroup.Member> members = new ArrayList<>();
            for (String member : row.text("groupData").split(";")) {
                String[] parts = member.split(",");
                if (parts.length == FIXED_MEMBER_PARTS) {
                    Optional<Integer> monster = parseNumber(parts[0]);
                    Optional<Integer> min = parseNumber(parts[1]);
                    Optional<Integer> max = parseNumber(parts[2]);
                    if (monster.isPresent() && min.isPresent() && max.isPresent()) {
                        members.add(new FixedMonsterGroup.Member(monster.get(), min.get(), max.get()));
                    }
                }
            }
            if (!members.isEmpty()) {
                consumer.accept(new FixedMonsterGroup(new MapPosition(row.integer("mapid"), row.integer("cellid")),
                        members));
            }
        });
    }

    private static Optional<Integer> parseNumber(String text) {
        try {
            return Optional.of(Integer.parseInt(text.trim()));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** « x,y,sous-zone » ; une valeur illisible donne des coordonnées inconnues. */
    private static MapCoordinates coordinates(int mapId, String text) {
        String[] parts = text.split(",");
        try {
            if (parts.length == COORDINATE_PARTS) {
                return new MapCoordinates(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()),
                        Integer.parseInt(parts[2].trim()));
            }
        } catch (NumberFormatException e) {
            LOGGER.debug("Unreadable coordinates '{}' for map {}", text, mapId);
        }
        return MapCoordinates.UNKNOWN;
    }
}
