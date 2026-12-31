package fr.emu129.domain.bot;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Ce qu'un joueur demande aux bots dans le tchat, avec ses mots à lui.
 *
 * @param count combien il en veut, s'il l'a dit
 * @param roles ceux qu'il demande, dans l'ordre où il les dit ; vide si peu lui importe
 */
public record BotOrder(Kind kind, OptionalInt count, List<BotRole> roles) {

    public enum Kind {
        COME,
        LEAVE
    }

    private static final Pattern ROLE = Pattern.compile("\\b(?:" + Arrays.stream(BotRole.values())
            .map(role -> "(" + role.words() + ")").collect(Collectors.joining("|")) + ")\\b");
    private static final Pattern COME_ALL = Pattern.compile(
            "\\b(venez|suivez[- ]moi|rejoignez[- ]moi|qui vient|qui m'?aide|besoin d'?aide"
                    + "|(?:cherche|recrute|besoin d'?(?=un|\\d))(?: ?une?| \\d)? " + ROLE.pattern() + ")\\b");
    private static final Pattern LEAVE_ALL = Pattern.compile("\\b(partez|rentrez|laissez[- ]moi)\\b");
    private static final Pattern COME = Pattern.compile("\\b(viens|venez|suis[- ]moi|rejoins[- ]moi|besoin d'?aide)\\b");
    private static final Pattern LEAVE = Pattern.compile("\\b(pars|partez|rentre|rentrez|laisse[- ]moi)\\b");
    private static final Pattern COUNT = Pattern.compile("(?<![\\w-])([1-9])(?!\\w)");

    public BotOrder {
        roles = List.copyOf(roles);
    }

    public BotOrder(Kind kind, OptionalInt count) {
        this(kind, count, List.of());
    }

    /** Dit à la cantonade : il faut s'adresser à plusieurs, pour ne pas les faire accourir à chaque « viens ». */
    public static Optional<BotOrder> saidToAll(String text) {
        return read(text, COME_ALL, LEAVE_ALL);
    }

    /** Dit en privé à un bot. */
    public static Optional<BotOrder> whispered(String text) {
        return read(text, COME, LEAVE);
    }

    private static Optional<BotOrder> read(String text, Pattern come, Pattern leave) {
        String plain = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .replace('’', '\'').toLowerCase(Locale.ROOT);
        if (leave.matcher(plain).find()) {
            return Optional.of(new BotOrder(Kind.LEAVE, OptionalInt.empty()));
        }
        if (!come.matcher(plain).find()) {
            return Optional.empty();
        }
        Matcher count = COUNT.matcher(plain);
        return Optional.of(new BotOrder(Kind.COME,
                count.find() ? OptionalInt.of(Integer.parseInt(count.group(1))) : OptionalInt.empty(),
                ROLE.matcher(plain).results().map(BotOrder::roleIn).toList()));
    }

    private static BotRole roleIn(MatchResult word) {
        return Arrays.stream(BotRole.values()).filter(role -> word.group(role.ordinal() + 1) != null).findFirst()
                .orElseThrow();
    }
}
