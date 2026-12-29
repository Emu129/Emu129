package fr.emu129.temporis.parchomancy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellAnimation;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.temporis.common.SeasonTable;
import fr.emu129.temporis.common.SpellEffectTable;
import fr.emu129.temporis.common.SpellText;

/** Fait un sort de la saison avec sa ligne de table, ses effets (spell_effects.csv) et son apparence (spell_looks.csv). */
final class SpellSheets {

    private static final String PASSIVE_SLOT = "0";
    private static final int CRITICAL_HIT_RATE = 50;
    private static final int CRITICAL_FAILURE_RATE = 100;
    /** États qui empêchent de lancer presque tous les sorts du jeu (porteur, porté, affaibli…). */
    private static final Set<Integer> FORBIDDEN_STATES = Set.of(1, 3, 18, 19, 41);

    /** Pose d'un piège ou d'un glyphe : sur une case libre, sans ligne de vue. */
    private static final Set<Integer> PLACED_EFFECTS = Set.of(400, 401);

    private final SpellEffectTable effects = SpellEffectTable.read(SpellSheets.class, "spell_effects.csv");
    private final Map<Integer, Map<String, String>> looks = SeasonTable.read(SpellSheets.class, "spell_looks.csv").stream()
            .collect(Collectors.toMap(row -> number(row, "spell"), Function.identity()));

    boolean hasEffects(int spellId) {
        return effects.spells().contains(spellId);
    }

    /** @param rankLevels le niveau de personnage que demande chaque rang */
    Spell spell(Map<String, String> row, List<Integer> rankLevels) {
        Map<String, String> look = looks.get(number(row, "id"));
        List<SpellLevel> levels = IntStream.rangeClosed(1, rankLevels.size())
                .mapToObj(rank -> level(row, rank, rankLevels.get(rank - 1))).toList();
        return new Spell(number(row, "id"), row.get("name"), levels,
                new SpellAnimation(number(look, "sprite"), look.get("sprite_infos")), passive(row));
    }

    /** Le texte de ce sort, au format de ceux du jeu. */
    String text(Spell spell) {
        return text(spell, Map.of());
    }

    /**
     * « i » : le sort du jeu dont notre client prend l'icône.
     *
     * @param traits où la fenêtre de collection du client range ce sort
     */
    String text(Spell spell, Map<String, Object> traits) {
        Map<String, String> look = looks.get(spell.id());
        Map<String, Object> all = new HashMap<>(traits);
        all.put("i", look.get(look.get("icon").isEmpty() ? "like" : "icon"));
        return SpellText.of(spell, look.get("description"), all);
    }

    private static boolean passive(Map<String, String> row) {
        return PASSIVE_SLOT.equals(row.get("slot"));
    }

    private SpellLevel level(Map<String, String> row, int rank, int requiredLevel) {
        int id = number(row, "id");
        int maxRange = number(row, "max_range", rank);
        List<SpellEffect> normal = effects.effects(id, rank);
        List<SpellEffect> critical = effects.criticalEffects(id, rank);
        String cell = ofRank(row, "cell", rank);
        boolean placed = normal.stream().anyMatch(effect -> PLACED_EFFECTS.contains(effect.effectId()));
        int criticalRate = number(row, "critical_rate", rank);
        return new SpellLevel(id, rank, requiredLevel, number(row, "ap", rank),
                new SpellLevel.CastRange(number(row, "min_range", rank), maxRange, says(row, "boostable", rank, maxRange > 1),
                        cell.contains("line"), says(row, "sight", rank, maxRange > 0 && !placed),
                        placed || cell.contains("free")),
                critical.isEmpty() ? 0 : criticalRate == 0 ? CRITICAL_HIT_RATE : criticalRate,
                passive(row) ? 0 : CRITICAL_FAILURE_RATE, false,
                new SpellLevel.CastLimits(number(row, "per_turn", rank), number(row, "per_target", rank),
                        number(row, "cooldown", rank)),
                normal, critical, requiredStates(row), passive(row) ? Set.of() : FORBIDDEN_STATES);
    }

    /** @return ce que dit cette colonne, ou {@code otherwise} si elle est vide ou absente */
    private static boolean says(Map<String, String> row, String column, int rank, boolean otherwise) {
        String value = ofRank(row, column, rank);
        return value.isEmpty() ? otherwise : value.equals("yes");
    }

    private static String ofRank(Map<String, String> row, String column, int rank) {
        return SpellEffectTable.ofRank(row.getOrDefault(column, ""), rank);
    }

    private static int number(Map<String, String> row, String column, int rank) {
        return SpellEffectTable.atRank(row.getOrDefault(column, ""), rank);
    }

    private static Set<Integer> requiredStates(Map<String, String> row) {
        int state = number(row, "state");
        return state == 0 ? Set.of() : Set.of(state);
    }

    /** @return 0 si la case est vide, ou si la table n'a pas cette colonne */
    private static int number(Map<String, String> row, String column) {
        String value = row.getOrDefault(column, "");
        return value.isEmpty() ? 0 : Integer.parseInt(value);
    }
}
