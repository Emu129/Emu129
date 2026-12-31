package fr.emu129.domain.bot;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Ce que disent les bots.
 *
 * @param messagesPerHour messages par heure au plus, pour tous les bots de ce serveur ; à zéro, ils se taisent,
 *                        même en privé
 * @param phrases         leurs phrases, où {item}, {price}, {level}, {zone} et {role} sont remplacés par la vérité
 */
public record BotTalk(int messagesPerHour, Map<BotTopic, List<String>> phrases) {

    public static final int MAX_MESSAGES_PER_HOUR = 600;
    public static final int MAX_PHRASES = 200;
    public static final int MAX_PHRASE_LENGTH = 200;
    /** Un lien, même déguisé en simple nom de site : un bot n'en donne jamais. */
    private static final Pattern LINK = Pattern.compile("(?i)https?:|www\\.|"
            + "\\b[\\w-]+\\.(com|net|org|fr|gg|io|eu|be|ch|tv|me|xyz)\\b");

    public static final BotTalk DEFAULT = new BotTalk(60,
            Arrays.stream(BotTopic.values()).collect(Collectors.toMap(topic -> topic, BotTopic::usualPhrases)));

    /** Un sujet sans phrase n'est jamais abordé. */
    public BotTalk {
        EnumMap<BotTopic, List<String>> kept = new EnumMap<>(BotTopic.class);
        for (BotTopic topic : BotTopic.values()) {
            kept.put(topic, phrases.getOrDefault(topic, List.of()).stream().map(String::strip)
                    .filter(phrase -> !phrase.isEmpty()).distinct().toList());
        }
        phrases = Collections.unmodifiableMap(kept);
    }

    public List<String> phrasesAbout(BotTopic topic) {
        return phrases.get(topic);
    }

    boolean hasValidFrequency() {
        return messagesPerHour >= 0 && messagesPerHour <= MAX_MESSAGES_PER_HOUR;
    }

    boolean hasValidPhrases() {
        return phrases.values().stream().allMatch(list -> list.size() <= MAX_PHRASES
                && list.stream().allMatch(BotTalk::isValid));
    }

    private static boolean isValid(String phrase) {
        return phrase.length() <= MAX_PHRASE_LENGTH && phrase.indexOf('<') < 0 && phrase.indexOf('>') < 0
                && phrase.chars().noneMatch(Character::isISOControl) && !LINK.matcher(phrase).find();
    }
}
