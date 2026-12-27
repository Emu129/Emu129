package fr.emu129.domain.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import fr.emu129.domain.alignment.Specialization;

/**
 * Conditions pour porter (ou utiliser) un objet, écrites comme le client 1.29.1 les affiche : des critères
 * reliés par {@code &} (et), {@code |} (ou) et des parenthèses, par exemple {@code CI>150&CV>150&(PG=2|PG=5)}.
 *
 * <p>Chaque critère tient en deux lettres, un opérateur ({@code = ! < > ~}) et une valeur :
 * <ul>
 *   <li>{@code CS CI CA CW CC CV CM CP} : force, intelligence, agilité, sagesse, chance, vitalité, PM et PA
 *       totaux (équipement compris) ; en minuscule après le C ({@code Cs}…), les valeurs de base seules ;</li>
 *   <li>{@code PL} niveau, {@code PG} classe, {@code PS} sexe (0 homme, 1 femme), {@code PK} kamas,
 *       {@code PN} nom du personnage, {@code PO} possède l'objet (numéro de modèle) ;</li>
 *   <li>{@code Qa} : quête en cours ({@code Qa=166}), ou pas en cours ({@code Qa!166}) ;</li>
 *   <li>{@code Ps} alignement (0 neutre, 1 Bonta, 2 Brâkmar, 3 mercenaire), {@code Pa} niveau d'alignement,
 *       {@code PP} grade affiché (0 ailes rangées), {@code Pg} don d'un ordre : {@code Pg=10} pour l'avoir,
 *       {@code Pg>10,3} pour l'avoir au-dessus du niveau 3 ;</li>
 *   <li>pour les dialogues seulement, et inconnus du client : {@code AG} grade même ailes rangées, {@code AD} jours
 *       depuis son dernier changement de camp, {@code AM} cité qui compte le moins de citoyens, {@code AO} ordre
 *       (numéroté comme le client, 0 sans ordre), {@code AR} rang dans cet ordre, {@code Qo} objectif déjà rempli
 *       d'une quête en cours, {@code Qf} quête terminée, {@code SK} sort connu, {@code SC=153,3} porte trois
 *       âmes de ce monstre (une seule sans deuxième nombre) ;</li>
 *   <li>{@code BI} : objet qu'on ne peut jamais porter.</li>
 * </ul>
 * Les critères qui portent sur ce que le serveur ne gère pas encore (métiers, étapes de quête, rang de
 * maître du jeu, mariage…) sont considérés comme remplis.
 */
public final class ItemConditions {

    public static final ItemConditions NONE = new ItemConditions("", Optional.empty());

    private final String expression;
    private final Optional<Node> root;

    private ItemConditions(String expression, Optional<Node> root) {
        this.expression = expression;
        this.root = root;
    }

    /**
     * Lit une expression du client ; vide ou blanche, l'objet n'a aucune condition.
     *
     * @throws IllegalArgumentException si l'expression est mal formée
     */
    public static ItemConditions parse(String expression) {
        Objects.requireNonNull(expression, "expression");
        String trimmed = expression.strip();
        if (trimmed.isEmpty()) {
            return NONE;
        }
        Parser parser = new Parser(trimmed);
        Node root = parser.expression();
        if (!parser.atEnd()) {
            throw new IllegalArgumentException("Unexpected '" + parser.peek() + "' in conditions: " + trimmed);
        }
        return new ItemConditions(trimmed, Optional.of(root));
    }

    public String expression() {
        return expression;
    }

    public boolean isEmpty() {
        return root.isEmpty();
    }

    public boolean isMetBy(ConditionSubject subject) {
        Objects.requireNonNull(subject, "subject");
        return root.map(node -> node.isMetBy(subject)).orElse(true);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ItemConditions conditions && expression.equals(conditions.expression);
    }

    @Override
    public int hashCode() {
        return expression.hashCode();
    }

    @Override
    public String toString() {
        return "ItemConditions[" + expression + "]";
    }

    // --- Arbre des conditions -----------------------------------------------------------------

    private sealed interface Node {
        boolean isMetBy(ConditionSubject subject);
    }

    private record All(List<Node> nodes) implements Node {
        @Override
        public boolean isMetBy(ConditionSubject subject) {
            return nodes.stream().allMatch(node -> node.isMetBy(subject));
        }
    }

    private record AnyOf(List<Node> nodes) implements Node {
        @Override
        public boolean isMetBy(ConditionSubject subject) {
            return nodes.stream().anyMatch(node -> node.isMetBy(subject));
        }
    }

    private record Criterion(String name, char operator, String value) implements Node {

        @Override
        public boolean isMetBy(ConditionSubject subject) {
            return switch (name) {
                case "BI" -> false;
                case "PL" -> compare(subject.level());
                case "PG" -> compare(subject.breedId());
                case "PS" -> compare(subject.genderId());
                case "PK" -> compare(subject.kamas());
                case "PN" -> compareName(subject.name());
                case "PO" -> owns(subject);
                case "Qa" -> includes(subject.ongoingQuestIds());
                case "Qo" -> includes(subject.fulfilledObjectiveIds());
                case "Qf" -> includes(subject.finishedQuestIds());
                case "SK" -> includes(subject.knownSpellIds());
                case "SC" -> carriesSouls(subject);
                case "Ps" -> compare(subject.allegiance().allegiance().alignment().id());
                case "Pa" -> compare(subject.allegiance().allegiance().level());
                case "PP" -> compare(subject.allegiance().allegiance().shownGrade());
                case "Pg" -> hasFeat(subject);
                case "AG" -> compare(subject.allegiance().allegiance().grade());
                case "AD" -> compare(subject.allegiance().daysSinceChange());
                case "AM" -> compare(subject.allegiance().minority().id());
                case "AO" -> compare(specialization(subject).order().map(Specialization.Order::clientId).orElse(0));
                case "AR" -> compare(specialization(subject).rank());
                default -> characteristic(subject);
            };
        }

        private boolean characteristic(ConditionSubject subject) {
            if (name.charAt(0) != 'C') {
                return true;
            }
            Optional<Stat> stat = switch (Character.toUpperCase(name.charAt(1))) {
                case 'S' -> Optional.of(Stat.STRENGTH);
                case 'I' -> Optional.of(Stat.INTELLIGENCE);
                case 'A' -> Optional.of(Stat.AGILITY);
                case 'W' -> Optional.of(Stat.WISDOM);
                case 'C' -> Optional.of(Stat.CHANCE);
                case 'V' -> Optional.of(Stat.VITALITY);
                case 'M' -> Optional.of(Stat.MOVEMENT_POINTS);
                case 'P' -> Optional.of(Stat.ACTION_POINTS);
                default -> Optional.empty();
            };
            if (stat.isEmpty()) {
                return true;
            }
            Stats stats = Character.isUpperCase(name.charAt(1)) ? subject.totalStats() : subject.baseStats();
            return compare(stats.get(stat.get()));
        }

        /** SC=monstre ou SC=monstre,nombre. */
        private boolean carriesSouls(ConditionSubject subject) {
            Optional<Long> monsterId = number();
            if (monsterId.isEmpty()) {
                return true;
            }
            String[] parts = value.split(",", 2);
            long wanted = parts.length > 1 ? parse(parts[1]).orElse(1L) : 1;
            boolean enough = subject.carriedSouls().getOrDefault(monsterId.get().intValue(), 0) >= wanted;
            return operator == '!' ? !enough : enough;
        }

        private boolean owns(ConditionSubject subject) {
            Optional<Long> templateId = number();
            if (templateId.isEmpty()) {
                return true;
            }
            boolean owned = subject.ownedTemplateIds().contains(templateId.get().intValue());
            return switch (operator) {
                case '=' -> owned;
                case '!' -> !owned;
                default -> true;
            };
        }

        private static Specialization specialization(ConditionSubject subject) {
            return Specialization.of(subject.allegiance().allegiance().specialization());
        }

        private boolean includes(Set<Integer> known) {
            Optional<Long> id = number();
            if (id.isEmpty()) {
                return true;
            }
            boolean included = known.contains(id.get().intValue());
            return switch (operator) {
                case '=' -> included;
                case '!' -> !included;
                default -> true;
            };
        }

        /** Pg=don, Pg!don, ou Pg&gt;don,niveau (et &lt;) : un don que le personnage n'a pas est au niveau 0. */
        private boolean hasFeat(ConditionSubject subject) {
            Optional<Long> featId = number();
            if (featId.isEmpty()) {
                return true;
            }
            int level = subject.allegiance().featLevel(featId.get().intValue());
            String[] parts = value.split(",", 2);
            long threshold = parts.length > 1 ? parse(parts[1]).orElse(0L) : 0;
            return switch (operator) {
                case '=' -> level > 0;
                case '!' -> level == 0;
                case '>' -> level > threshold;
                case '<' -> level < threshold;
                default -> true;
            };
        }

        private boolean compareName(String characterName) {
            String expected = value.strip();
            return switch (operator) {
                case '=' -> characterName.equals(expected);
                case '!' -> !characterName.equals(expected);
                case '~' -> characterName.toLowerCase(Locale.ROOT).equals(expected.toLowerCase(Locale.ROOT));
                default -> true;
            };
        }

        private boolean compare(long actual) {
            Optional<Long> expected = number();
            if (expected.isEmpty()) {
                return true;
            }
            long threshold = expected.get();
            return switch (operator) {
                case '=', '~' -> actual == threshold;
                case '!' -> actual != threshold;
                case '<' -> actual < threshold;
                case '>' -> actual > threshold;
                default -> true;
            };
        }

        /** Première valeur numérique ({@code PJ>2,20} : métier 2, niveau 20 ; seul le premier nombre compte ici). */
        private Optional<Long> number() {
            return parse(value.split(",", 2)[0]);
        }

        private static Optional<Long> parse(String text) {
            try {
                return Optional.of(Long.parseLong(text.strip()));
            } catch (NumberFormatException e) {
                return Optional.empty();
            }
        }
    }

    // --- Lecture ------------------------------------------------------------------------------

    private static final class Parser {

        private final String text;
        private int position;

        Parser(String text) {
            this.text = text;
        }

        boolean atEnd() {
            skipSpaces();
            return position >= text.length();
        }

        char peek() {
            return text.charAt(position);
        }

        Node expression() {
            List<Node> alternatives = new ArrayList<>();
            alternatives.add(conjunction());
            while (accept('|')) {
                alternatives.add(conjunction());
            }
            return alternatives.size() == 1 ? alternatives.getFirst() : new AnyOf(List.copyOf(alternatives));
        }

        private Node conjunction() {
            List<Node> terms = new ArrayList<>();
            terms.add(term());
            while (accept('&')) {
                terms.add(term());
            }
            return terms.size() == 1 ? terms.getFirst() : new All(List.copyOf(terms));
        }

        private Node term() {
            if (accept('(')) {
                Node inner = expression();
                if (!accept(')')) {
                    throw new IllegalArgumentException("Missing ')' in conditions: " + text);
                }
                return inner;
            }
            return criterion();
        }

        private Node criterion() {
            skipSpaces();
            if (position + 2 > text.length()
                    || !Character.isLetter(text.charAt(position)) || !Character.isLetter(text.charAt(position + 1))) {
                throw new IllegalArgumentException("Criterion expected at " + position + " in conditions: " + text);
            }
            String name = text.substring(position, position + 2);
            position += 2;
            char operator = position < text.length() ? text.charAt(position) : '\0';
            if (operator == '\0' || "&|()".indexOf(operator) >= 0) {
                return new Criterion(name, '\0', "");
            }
            position++;
            int start = position;
            while (position < text.length() && "&|()".indexOf(text.charAt(position)) < 0) {
                position++;
            }
            return new Criterion(name, operator, text.substring(start, position));
        }

        private boolean accept(char expected) {
            skipSpaces();
            if (position < text.length() && text.charAt(position) == expected) {
                position++;
                return true;
            }
            return false;
        }

        private void skipSpaces() {
            while (position < text.length() && Character.isWhitespace(text.charAt(position))) {
                position++;
            }
        }
    }
}
