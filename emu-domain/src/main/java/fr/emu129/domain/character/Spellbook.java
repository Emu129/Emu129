package fr.emu129.domain.character;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Les sorts connus d'un personnage, leur niveau et leur place dans la barre. Immuable. */
public final class Spellbook {

    public static final Spellbook EMPTY = new Spellbook(List.of());
    /** Cases de la barre de sorts, numérotées de 1 à BAR_SIZE : 14 dans l'onglet S1 du client, 14 dans l'onglet S2. */
    public static final int BAR_SIZE = 28;

    private final List<SpellSlot> slots;

    public Spellbook(List<SpellSlot> slots) {
        this.slots = List.copyOf(slots);
        if (slots.stream().map(SpellSlot::spellId).distinct().count() != slots.size()) {
            throw new IllegalArgumentException("A spell is known twice: " + slots);
        }
        List<Integer> positions = slots.stream().map(SpellSlot::position)
                .filter(position -> position != SpellSlot.NOT_IN_BAR).toList();
        if (positions.stream().distinct().count() != positions.size()
                || positions.stream().anyMatch(position -> position > BAR_SIZE)) {
            throw new IllegalArgumentException("Invalid spell bar: " + slots);
        }
    }

    public List<SpellSlot> slots() {
        return slots;
    }

    public Optional<SpellSlot> find(int spellId) {
        return slots.stream().filter(slot -> slot.spellId() == spellId).findFirst();
    }

    /**
     * Apprend, au niveau 1, les sorts de la classe accessibles au niveau du personnage qu'il ne connaît pas
     * encore ; chacun prend la première case libre de la barre, sauf les passifs. Si les sorts de la classe montent
     * seuls, chacun prend le niveau que donne celui du personnage.
     */
    public Learning learnAvailable(BreedProgression progression, Level level) {
        List<SpellSlot> result = new ArrayList<>(slots);
        List<SpellTemplate> learned = new ArrayList<>();
        for (SpellTemplate spell : progression.spells()) {
            if (spell.learnedAt() <= level.value() && find(spell.id()).isEmpty()) {
                result.add(new SpellSlot(spell.id(), 1,
                        spell.passive() ? SpellSlot.NOT_IN_BAR : firstFreePosition(result)));
                learned.add(spell);
            }
        }
        if (progression.automaticRanks()) {
            result.replaceAll(slot -> progression.spell(slot.spellId())
                    .map(spell -> new SpellSlot(slot.spellId(), spell.highestLevelAt(level), slot.position()))
                    .orElse(slot));
        }
        return new Learning(new Spellbook(result), learned);
    }

    /**
     * Ramène les sorts au niveau 1 et oublie ceux que la classe n'a pas encore à ce niveau ; les places dans
     * la barre sont gardées. Les sorts hors de la classe ne sont pas touchés.
     */
    public Spellbook resetFor(BreedProgression progression, Level level) {
        return new Spellbook(slots.stream()
                .filter(slot -> progression.spell(slot.spellId())
                        .map(spell -> spell.learnedAt() <= level.value()).orElse(true))
                .map(slot -> progression.spell(slot.spellId()).isPresent()
                        ? new SpellSlot(slot.spellId(), 1, slot.position())
                        : slot)
                .toList());
    }

    /**
     * Remplace les sorts d'une classe par ceux d'une autre, au niveau 1. Les sorts communs à toutes les classes restent ;
     * l'Invocation de Dopeul devient celle de la nouvelle classe.
     */
    public Spellbook changingBreed(Breed former, BreedProgression formerSpells, Breed next, BreedProgression nextSpells,
                                   Level level) {
        List<SpellSlot> kept = slots.stream()
                .filter(slot -> formerSpells.spell(slot.spellId()).isEmpty() && slot.spellId() != next.doppleSpellId())
                .map(slot -> slot.spellId() == former.doppleSpellId()
                        ? new SpellSlot(next.doppleSpellId(), slot.level(), slot.position())
                        : slot)
                .toList();
        return new Spellbook(kept).learnAvailable(nextSpells, level).spellbook();
    }

    /**
     * Monte un sort d'un niveau : passer du niveau n au niveau n + 1 coûte n points de sorts.
     *
     * @param spellPoints points de sorts disponibles
     */
    public SpellBoost boost(SpellTemplate spell, Level level, int spellPoints) {
        Optional<SpellSlot> known = find(spell.id());
        if (known.isEmpty()) {
            return new SpellBoost.Refused(SpellBoost.Reason.UNKNOWN_SPELL);
        }
        int current = known.get().level();
        if (current >= spell.maxLevel()) {
            return new SpellBoost.Refused(SpellBoost.Reason.MAX_LEVEL);
        }
        if (spell.requiredLevel(current + 1) > level.value()) {
            return new SpellBoost.Refused(SpellBoost.Reason.LEVEL_TOO_LOW);
        }
        if (spellPoints < current) {
            return new SpellBoost.Refused(SpellBoost.Reason.NOT_ENOUGH_POINTS);
        }
        SpellSlot boosted = new SpellSlot(spell.id(), current + 1, known.get().position());
        return new SpellBoost.Boosted(replace(slot -> slot.spellId() == spell.id() ? boosted : slot), boosted,
                current);
    }

    /**
     * Apprend un sort à ce niveau, de la classe ou non (maître du jeu) : un sort connu change de niveau et garde
     * sa case, un nouveau prend la première case libre de la barre.
     */
    public Spellbook teach(int spellId, int level) {
        Optional<SpellSlot> known = find(spellId);
        if (known.isPresent()) {
            SpellSlot changed = new SpellSlot(spellId, level, known.get().position());
            return replace(slot -> slot.spellId() == spellId ? changed : slot);
        }
        List<SpellSlot> result = new ArrayList<>(slots);
        result.add(new SpellSlot(spellId, level, firstFreePosition(result)));
        return new Spellbook(result);
    }

    /** Fait perdre un niveau à un sort connu ; vide s'il est inconnu ou déjà au niveau 1. */
    public Optional<Spellbook> forgetLevel(int spellId) {
        return find(spellId).filter(slot -> slot.level() > 1).map(slot -> teach(spellId, slot.level() - 1));
    }

    /** Ramène un sort connu au niveau 1 ; vide s'il est inconnu ou y est déjà. */
    public Optional<Spellbook> forget(int spellId) {
        return find(spellId).filter(slot -> slot.level() > 1).map(slot -> teach(spellId, 1));
    }

    /**
     * Range un sort connu dans une case de la barre ; le sort qui l'occupait en sort.
     *
     * @return vide si le sort est inconnu ou la case invalide
     */
    public Optional<Spellbook> moveTo(int spellId, int position) {
        if (find(spellId).isEmpty() || position < 1 || position > BAR_SIZE) {
            return Optional.empty();
        }
        return Optional.of(replace(slot -> {
            if (slot.spellId() == spellId) {
                return new SpellSlot(spellId, slot.level(), position);
            }
            return slot.position() == position ? new SpellSlot(slot.spellId(), slot.level(), SpellSlot.NOT_IN_BAR)
                    : slot;
        }));
    }

    /**
     * Retire de la barre le sort rangé dans cette case ; il reste connu.
     *
     * @return vide si la case l'est déjà
     */
    public Optional<Spellbook> clearPosition(int position) {
        if (position == SpellSlot.NOT_IN_BAR || slots.stream().noneMatch(slot -> slot.position() == position)) {
            return Optional.empty();
        }
        return Optional.of(replace(slot -> slot.position() == position
                ? new SpellSlot(slot.spellId(), slot.level(), SpellSlot.NOT_IN_BAR)
                : slot));
    }

    /**
     * Range ces sorts, et eux seuls, dans la barre ; ceux qu'il ne connaît pas sont ignorés.
     *
     * @param spellsByCell le sort de chaque case
     */
    public Spellbook withBar(Map<Integer, Integer> spellsByCell) {
        Map<Integer, Integer> cells = new HashMap<>();
        spellsByCell.entrySet().stream().filter(entry -> entry.getKey() >= 1 && entry.getKey() <= BAR_SIZE)
                .sorted(Map.Entry.comparingByKey()).forEach(entry -> cells.putIfAbsent(entry.getValue(), entry.getKey()));
        return replace(slot -> new SpellSlot(slot.spellId(), slot.level(),
                cells.getOrDefault(slot.spellId(), SpellSlot.NOT_IN_BAR)));
    }

    /**
     * Réduit la barre à ses premières cases. Un sort qui doit y rester et n'y est pas reprend la première case libre, ou
     * la dernière case d'un sort qui peut en sortir.
     *
     * @param pinned les sorts qui ne quittent jamais la barre, moins nombreux que ses cases
     */
    public Spellbook keptInBar(int cells, Set<Integer> pinned) {
        NavigableMap<Integer, Integer> bar = new TreeMap<>();
        slots.stream().filter(slot -> slot.position() != SpellSlot.NOT_IN_BAR && slot.position() <= cells)
                .forEach(slot -> bar.put(slot.position(), slot.spellId()));
        slots.stream().map(SpellSlot::spellId).filter(spell -> pinned.contains(spell) && !bar.containsValue(spell))
                .forEach(spell -> IntStream.rangeClosed(1, cells).filter(cell -> !bar.containsKey(cell)).boxed().findFirst()
                        .or(() -> bar.descendingMap().entrySet().stream()
                                .filter(entry -> !pinned.contains(entry.getValue())).map(Map.Entry::getKey).findFirst())
                        .ifPresent(cell -> bar.put(cell, spell)));
        return withBar(bar);
    }

    private Spellbook replace(UnaryOperator<SpellSlot> change) {
        return new Spellbook(slots.stream().map(change).toList());
    }

    private static int firstFreePosition(List<SpellSlot> slots) {
        Set<Integer> used = slots.stream().map(SpellSlot::position).collect(Collectors.toSet());
        for (int position = 1; position <= BAR_SIZE; position++) {
            if (!used.contains(position)) {
                return position;
            }
        }
        return SpellSlot.NOT_IN_BAR;
    }

    /** Sorts triés par case de la barre, ceux hors de la barre à la fin. */
    public List<SpellSlot> byPosition() {
        return slots.stream().sorted(Comparator.comparingInt((SpellSlot slot) ->
                slot.position() == SpellSlot.NOT_IN_BAR ? Integer.MAX_VALUE : slot.position())).toList();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Spellbook book && slots.equals(book.slots);
    }

    @Override
    public int hashCode() {
        return Objects.hash(slots);
    }

    @Override
    public String toString() {
        return "Spellbook" + slots;
    }

    /** Résultat de l'apprentissage des sorts accessibles. */
    public record Learning(Spellbook spellbook, List<SpellTemplate> learned) {
        public Learning {
            Objects.requireNonNull(spellbook, "spellbook");
            learned = List.copyOf(learned);
        }
    }

    /** Résultat d'une montée de sort. */
    public sealed interface SpellBoost {

        /** @param cost points de sorts dépensés */
        record Boosted(Spellbook spellbook, SpellSlot slot, int cost) implements SpellBoost {
            public Boosted {
                Objects.requireNonNull(spellbook, "spellbook");
                Objects.requireNonNull(slot, "slot");
            }
        }

        record Refused(Reason reason) implements SpellBoost {
            public Refused {
                Objects.requireNonNull(reason, "reason");
            }
        }

        enum Reason {
            UNKNOWN_SPELL,
            MAX_LEVEL,
            LEVEL_TOO_LOW,
            NOT_ENOUGH_POINTS
        }
    }
}
