package fr.emu129.infrastructure.persistence;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.BotSettingsRepository;
import fr.emu129.domain.bot.BotActivity;
import fr.emu129.domain.bot.BotGrowth;
import fr.emu129.domain.bot.BotHabits;
import fr.emu129.domain.bot.BotPopulation;
import fr.emu129.domain.bot.BotSettings;
import fr.emu129.domain.bot.BotStallMode;
import fr.emu129.domain.bot.BotTalk;
import fr.emu129.domain.bot.BotTopic;
import fr.emu129.domain.bot.BotWatch;
import fr.emu129.domain.bot.BotZone;
import fr.emu129.domain.character.Breed;

/**
 * Réglages des bots, un par ligne. Ceux qui manquent gardent leur valeur par défaut ; si l'un est illisible, les bots
 * restent coupés, avec un avertissement dans le journal.
 */
public final class JdbcBotSettingsRepository implements BotSettingsRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(JdbcBotSettingsRepository.class);
    private static final String SEPARATOR = ",";

    private final JdbcClient jdbc;

    public JdbcBotSettingsRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public BotSettings load() {
        Map<String, String> rows = new HashMap<>();
        jdbc.sql("SELECT name, value FROM bot_settings").query(row -> {
            rows.put(row.getString("name"), row.getString("value"));
        });
        if (rows.isEmpty()) {
            return BotSettings.DEFAULT;
        }
        Map<String, String> values = toRows(BotSettings.DEFAULT);
        values.putAll(rows);
        try {
            BotSettings settings = fromRows(values);
            if (settings.problems().isEmpty()) {
                return settings;
            }
            LOGGER.warn("Invalid bot settings, bots stay off: {}", settings.problems());
        } catch (IllegalArgumentException malformed) {
            LOGGER.warn("Unreadable bot settings, bots stay off: {}", malformed.getMessage());
        }
        return BotSettings.DEFAULT;
    }

    @Override
    public void save(BotSettings settings) {
        toRows(settings).forEach((name, value) -> jdbc.sql("""
                        INSERT INTO bot_settings (name, value) VALUES (?, ?)
                        ON CONFLICT (name) DO UPDATE SET value = excluded.value""")
                .params(name, value).update());
    }

    private static Map<String, String> toRows(BotSettings settings) {
        BotPopulation population = settings.population();
        Map<String, String> rows = new LinkedHashMap<>();
        rows.put("enabled", String.valueOf(settings.enabled()));
        rows.put("population_mode", population.mode().name());
        rows.put("population_count", String.valueOf(population.count()));
        rows.put("population_percent", String.valueOf(population.percent()));
        rows.put("population_cap", String.valueOf(population.cap()));
        rows.put("hourly_percents", population.hourlyPercents().stream().map(String::valueOf)
                .collect(Collectors.joining(SEPARATOR)));
        rows.put("zones", weights(settings.zones()));
        rows.put("activities", weights(settings.activities()));
        rows.put("min_level", String.valueOf(settings.minLevel()));
        rows.put("max_level", String.valueOf(settings.maxLevel()));
        rows.put("breeds", settings.breeds().stream().map(Breed::name).collect(Collectors.joining(SEPARATOR)));
        rows.put("counted_online", String.valueOf(settings.countedOnline()));
        rows.put("help_percent", String.valueOf(settings.habits().helpPercent()));
        rows.put("group_percent", String.valueOf(settings.habits().groupPercent()));
        rows.put("followers", String.valueOf(settings.habits().followers()));
        rows.put("selling", String.valueOf(settings.habits().selling()));
        rows.put("buying", String.valueOf(settings.habits().buying()));
        rows.put("daily_purchases", String.valueOf(settings.habits().dailyPurchases()));
        rows.put("stalls", settings.habits().stalls().name());
        rows.put("messages_per_hour", String.valueOf(settings.habits().talk().messagesPerHour()));
        rows.put("watch", String.valueOf(settings.watch().enabled()));
        rows.put("journal_size", String.valueOf(settings.watch().journalSize()));
        rows.put("reporting", String.valueOf(settings.watch().reporting()));
        rows.put("daily_reports", String.valueOf(settings.watch().dailyReports()));
        rows.put("from_start", String.valueOf(settings.growth().fromStart()));
        rows.put("experience_percent", String.valueOf(settings.growth().experiencePercent()));
        rows.put("tower_percent", String.valueOf(settings.habits().towerPercent()));
        rows.put("geared", String.valueOf(settings.growth().geared()));
        settings.habits().talk().phrases().forEach((topic, phrases) -> rows.put(phrasesRow(topic), String.join("\n", phrases)));
        return rows;
    }

    /** Une phrase par ligne. */
    private static String phrasesRow(BotTopic topic) {
        return "phrases_" + topic.name().toLowerCase(Locale.ROOT);
    }

    private static BotSettings fromRows(Map<String, String> rows) {
        BotPopulation population = new BotPopulation(BotPopulation.Mode.valueOf(rows.get("population_mode")),
                number(rows, "population_count"), number(rows, "population_percent"), number(rows, "population_cap"),
                parts(rows.get("hourly_percents")).stream().map(Integer::valueOf).toList());
        Set<Breed> breeds = parts(rows.get("breeds")).stream().map(Breed::valueOf).collect(Collectors.toSet());
        return new BotSettings(Boolean.parseBoolean(rows.get("enabled")), population,
                weights(BotZone.class, rows.get("zones")), weights(BotActivity.class, rows.get("activities")),
                number(rows, "min_level"), number(rows, "max_level"), breeds,
                Boolean.parseBoolean(rows.get("counted_online")), habits(rows),
                new BotWatch(Boolean.parseBoolean(rows.get("watch")), number(rows, "journal_size"),
                        Boolean.parseBoolean(rows.get("reporting")), number(rows, "daily_reports")),
                new BotGrowth(Boolean.parseBoolean(rows.get("from_start")), number(rows, "experience_percent"),
                        Boolean.parseBoolean(rows.get("geared"))));
    }

    private static BotHabits habits(Map<String, String> rows) {
        return new BotHabits(number(rows, "help_percent"), number(rows, "group_percent"),
                number(rows, "followers"), Boolean.parseBoolean(rows.get("selling")),
                Boolean.parseBoolean(rows.get("buying")), number(rows, "daily_purchases"),
                new BotTalk(number(rows, "messages_per_hour"), Arrays.stream(BotTopic.values()).collect(
                        Collectors.toMap(topic -> topic, topic -> rows.get(phrasesRow(topic)).lines().toList()))),
                BotStallMode.valueOf(rows.get("stalls")), number(rows, "tower_percent"));
    }

    private static int number(Map<String, String> rows, String name) {
        return Integer.parseInt(rows.get(name));
    }

    private static List<String> parts(String list) {
        return Arrays.stream(list.split(SEPARATOR)).map(String::strip).filter(part -> !part.isEmpty()).toList();
    }

    /** « ASTRUB:50,BONTA:10 ». */
    private static String weights(Map<? extends Enum<?>, Integer> weights) {
        return weights.entrySet().stream().map(entry -> entry.getKey().name() + ":" + entry.getValue())
                .collect(Collectors.joining(SEPARATOR));
    }

    private static <E extends Enum<E>> Map<E, Integer> weights(Class<E> type, String list) {
        Map<E, Integer> weights = new EnumMap<>(type);
        for (String part : parts(list)) {
            String[] pair = part.split(":");
            if (pair.length != 2) {
                throw new IllegalArgumentException("Expected name:weight, got " + part);
            }
            weights.put(Enum.valueOf(type, pair[0]), Integer.valueOf(pair[1]));
        }
        return weights;
    }
}
