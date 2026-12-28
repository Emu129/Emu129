package fr.emu129.domain.fight;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import fr.emu129.domain.spell.SpellLevel;

/** Les sorts déjà lancés d'un combat : combien pendant ce tour, sur qui, et ceux qui doivent attendre. */
final class CastHistory {

    private final Map<Integer, Integer> castsThisTurn = new HashMap<>();
    private final Map<Integer, Map<Long, Integer>> castsOnTargets = new HashMap<>();
    /** Tours à attendre avant de relancer un sort, par combattant puis par sort. */
    private final Map<Long, Map<Integer, Integer>> cooldowns = new HashMap<>();

    /** Un nouveau tour commence : on repart de zéro, et les délais de celui qui joue perdent un tour. */
    void beginTurnOf(long fighterId) {
        castsThisTurn.clear();
        castsOnTargets.clear();
        Map<Integer, Integer> waits = cooldowns.getOrDefault(fighterId, new HashMap<>());
        waits.replaceAll((spellId, turns) -> turns - 1);
        waits.values().removeIf(turns -> turns <= 0);
    }

    void record(long casterId, SpellLevel level, Optional<Fighter> target) {
        castsThisTurn.merge(level.spellId(), 1, Integer::sum);
        target.ifPresent(found -> castsOnTargets
                .computeIfAbsent(level.spellId(), spellId -> new HashMap<>()).merge(found.id(), 1, Integer::sum));
        if (level.limits().cooldown() > 0) {
            cooldowns.computeIfAbsent(casterId, id -> new HashMap<>()).put(level.spellId(), level.limits().cooldown());
        }
    }

    /** Il ne l'a pas lancé ce tour-ci et n'a plus à attendre pour le faire. */
    boolean unused(long casterId, int spellId) {
        return !castsThisTurn.containsKey(spellId) && !waiting(casterId, spellId);
    }

    /** @return vide si les limites du sort permettent encore ce lancer */
    Optional<CastRefusal> refusal(long casterId, SpellLevel level, Optional<Fighter> target) {
        int spellId = level.spellId();
        if (waiting(casterId, spellId)) {
            return Optional.of(CastRefusal.COOLDOWN);
        }
        SpellLevel.CastLimits limits = level.limits();
        if (limits.perTurn() > 0 && castsThisTurn.getOrDefault(spellId, 0) >= limits.perTurn()) {
            return Optional.of(CastRefusal.TOO_MANY_CASTS);
        }
        if (limits.perTarget() > 0 && target.isPresent() && castsOnTargets.getOrDefault(spellId, Map.of())
                .getOrDefault(target.get().id(), 0) >= limits.perTarget()) {
            return Optional.of(CastRefusal.TOO_MANY_ON_TARGET);
        }
        return Optional.empty();
    }

    private boolean waiting(long casterId, int spellId) {
        return cooldowns.getOrDefault(casterId, Map.of()).containsKey(spellId);
    }
}
