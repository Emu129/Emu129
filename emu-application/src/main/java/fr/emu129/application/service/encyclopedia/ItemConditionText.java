package fr.emu129.application.service.encyclopedia;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Conditions d'un objet en français : « CS>30&PL>59 » donne « Force > 30 » et « Niveau > 59 ». Une condition
 * reliée par | (ou) reste sur la même ligne ; un critère inconnu reste tel quel.
 */
final class ItemConditionText {

    private static final Pattern CRITERION = Pattern.compile("([A-Za-z]{2})([<>=!~])(.*)");
    private static final Map<String, String> SUBJECTS = Map.ofEntries(
            Map.entry("CS", "Force"), Map.entry("Cs", "Force de base"),
            Map.entry("CV", "Vitalité"), Map.entry("Cv", "Vitalité de base"),
            Map.entry("CA", "Agilité"), Map.entry("Ca", "Agilité de base"),
            Map.entry("CI", "Intelligence"), Map.entry("Ci", "Intelligence de base"),
            Map.entry("CC", "Chance"), Map.entry("Cc", "Chance de base"),
            Map.entry("CW", "Sagesse"), Map.entry("Cw", "Sagesse de base"),
            Map.entry("CP", "PA"), Map.entry("CM", "PM"),
            Map.entry("PL", "Niveau"), Map.entry("PK", "Kamas"),
            Map.entry("Pa", "Niveau d'alignement"), Map.entry("PP", "Grade (ailes déployées)"), Map.entry("PJ", "Métier"),
            Map.entry("Pj", "Métier exercé"), Map.entry("PX", "Maître du jeu"));
    private static final Map<Integer, String> ALIGNMENTS = Map.of(0, "neutre", 1, "Bonta", 2, "Brâkmar", 3, "mercenaire");
    private static final Map<Integer, String> BREEDS = Map.ofEntries(
            Map.entry(1, "Féca"), Map.entry(2, "Osamodas"), Map.entry(3, "Enutrof"), Map.entry(4, "Sram"),
            Map.entry(5, "Xélor"), Map.entry(6, "Ecaflip"), Map.entry(7, "Eniripsa"), Map.entry(8, "Iop"),
            Map.entry(9, "Crâ"), Map.entry(10, "Sadida"), Map.entry(11, "Sacrieur"), Map.entry(12, "Pandawa"));

    private ItemConditionText() {
    }

    /** Une ligne par critère relié par &amp; ; vide sans condition. */
    static List<String> lines(String expression, IntFunction<String> itemName) {
        List<String> lines = new ArrayList<>();
        if (expression == null || expression.isBlank()) {
            return lines;
        }
        for (String part : expression.replace("(", "").replace(")", "").split("&")) {
            List<String> alternatives = new ArrayList<>();
            for (String criterion : part.split("\\|")) {
                if (!criterion.isBlank()) {
                    alternatives.add(criterion(criterion.strip(), itemName));
                }
            }
            if (!alternatives.isEmpty()) {
                lines.add(String.join(" ou ", alternatives));
            }
        }
        return lines;
    }

    private static String criterion(String criterion, IntFunction<String> itemName) {
        if (criterion.equals("BI")) {
            return "Ne peut pas être équipé";
        }
        Matcher matcher = CRITERION.matcher(criterion);
        if (!matcher.matches()) {
            return criterion;
        }
        String code = matcher.group(1);
        String operator = matcher.group(2);
        String value = matcher.group(3);
        switch (code) {
            case "PG" -> {
                String breed = integer(value).map(BREEDS::get).orElse(value);
                return operator.equals("!") ? "Classe autre que " + breed : "Classe : " + breed;
            }
            case "PS" -> {
                String gender = value.equals("1") ? "féminin" : "masculin";
                return operator.equals("!") ? "Sexe autre que " + gender : "Sexe " + gender;
            }
            case "Ps" -> {
                String alignment = integer(value).map(ALIGNMENTS::get).orElse(value);
                return operator.equals("!") ? "Alignement autre que " + alignment : "Alignement : " + alignment;
            }
            case "PR" -> {
                return value.equals("0") == operator.equals("=") ? "Ne pas être marié" : "Être marié";
            }
            case "PO" -> {
                String name = integer(value).map(itemName::apply).orElse(value);
                return operator.equals("!") ? "Ne pas posséder " + name : "Posséder " + name;
            }
            default -> {
                String subject = SUBJECTS.get(code);
                if (subject == null) {
                    return criterion;
                }
                String symbol = switch (operator) {
                    case "!" -> "≠";
                    case "~" -> "=";
                    default -> operator;
                };
                return subject + " " + symbol + " " + value;
            }
        }
    }

    private static Optional<Integer> integer(String value) {
        try {
            return Optional.of(Integer.parseInt(value.strip()));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }
}
