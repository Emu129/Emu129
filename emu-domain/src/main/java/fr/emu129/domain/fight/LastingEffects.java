package fr.emu129.domain.fight;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.LongPredicate;
import java.util.stream.Collectors;

import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellEffect;

/**
 * Les effets de sort qui durent, par combattant qui les porte, dans l'ordre où ils ont été posés, et ceux qui sont
 * partis sans que les joueurs l'aient encore vu.
 */
final class LastingEffects {

    private static final int STATE_EFFECT = 950;

    /** Ce que le combat défait quand un effet s'en va. */
    @FunctionalInterface
    interface Reversal {
        void revert(long carrierId, Buff buff);
    }

    private final Map<Long, List<Buff>> buffs = new HashMap<>();
    /** Effets partis depuis le dernier appel (fin de durée, mort de leur lanceur), sur des porteurs debout. */
    private final List<Fight.EndedBuff> endedBuffs = new ArrayList<>();
    /** Sorts passifs de chaque combattant : rien ne retire leurs effets. */
    private final Map<Long, Set<Integer>> passives = new HashMap<>();
    private final LongPredicate standing;
    private final Reversal reversal;

    /** @param standing ce combattant est encore debout */
    LastingEffects(LongPredicate standing, Reversal reversal) {
        this.standing = Objects.requireNonNull(standing, "standing");
        this.reversal = Objects.requireNonNull(reversal, "reversal");
    }

    List<Buff> of(long fighterId) {
        return List.copyOf(buffs.getOrDefault(fighterId, List.of()));
    }

    void add(long fighterId, Buff buff) {
        buffs.computeIfAbsent(fighterId, id -> new ArrayList<>()).add(buff);
    }

    /** Les effets de ce sort restent sur ce combattant jusqu'à la fin du combat, même désenvoûté. */
    void keep(long fighterId, int passiveSpellId) {
        passives.computeIfAbsent(fighterId, id -> new HashSet<>()).add(passiveSpellId);
    }

    boolean survivesDispel(long fighterId, Buff buff) {
        return Fight.isRidingState(buff) || buff.casterId() == fighterId
                && passives.getOrDefault(fighterId, Set.of()).contains(buff.spellId());
    }

    /** Un état que le combat donne lui-même (porter, chevaucher), sans sort. */
    void addState(long fighterId, int stateId) {
        add(fighterId, new Buff(fighterId, 0,
                new SpellEffect(STATE_EFFECT, 0, 0, stateId, -1, 0, "", AreaOfEffect.SINGLE_CELL), Buff.FOREVER,
                new Buff.Effect.State(stateId)));
    }

    /** Un abri ne sert qu'une fois. @return le combattant en avait un */
    boolean takeShelter(long fighterId) {
        List<Buff> carried = buffs.getOrDefault(fighterId, new ArrayList<>());
        return carried.stream().filter(buff -> buff.effect() instanceof Buff.Effect.Shelter).findFirst()
                .map(carried::remove).orElse(false);
    }

    /** @return le combattant avait des cartes */
    boolean discardCards(long fighterId) {
        return buffs.getOrDefault(fighterId, new ArrayList<>())
                .removeIf(buff -> buff.effect() instanceof Buff.Effect.Card);
    }

    /** @return le combattant était dans cet état */
    boolean removeState(long fighterId, int stateId) {
        List<Buff> carried = buffs.getOrDefault(fighterId, new ArrayList<>());
        return carried.removeIf(buff -> buff.effect() instanceof Buff.Effect.State state && state.stateId() == stateId);
    }

    Set<Integer> states(long fighterId) {
        return buffs.getOrDefault(fighterId, List.of()).stream().map(Buff::effect)
                .filter(Buff.Effect.State.class::isInstance).map(effect -> ((Buff.Effect.State) effect).stateId())
                .collect(Collectors.toUnmodifiableSet());
    }

    boolean invisible(long fighterId) {
        return buffs.getOrDefault(fighterId, List.of()).stream()
                .anyMatch(buff -> buff.effect() instanceof Buff.Effect.Invisible);
    }

    /** @return il était invisible */
    boolean reveal(long fighterId) {
        return buffs.getOrDefault(fighterId, new ArrayList<>())
                .removeIf(buff -> buff.effect() instanceof Buff.Effect.Invisible);
    }

    OptionalInt taming(long fighterId) {
        return of(fighterId).stream().map(Buff::effect).filter(Buff.Effect.Taming.class::isInstance)
                .mapToInt(effect -> ((Buff.Effect.Taming) effect).percent()).max();
    }

    OptionalInt soulCapture(long fighterId) {
        return of(fighterId).stream().map(Buff::effect).filter(Buff.Effect.SoulCapture.class::isInstance)
                .mapToInt(effect -> ((Buff.Effect.SoulCapture) effect).percent()).max();
    }

    /** Somme des bonus et malus de ses effets sur cette valeur. */
    int total(long fighterId, Statistic statistic) {
        return buffs.getOrDefault(fighterId, List.of()).stream().map(Buff::effect)
                .filter(effect -> effect instanceof Buff.Effect.Modifier modifier && modifier.statistic() == statistic)
                .mapToInt(effect -> ((Buff.Effect.Modifier) effect).amount()).sum();
    }

    /**
     * Désenvoûtement : retire tout, sauf l'état d'un joueur monté et ce que lui donnent ses sorts passifs.
     *
     * @return les effets retirés
     */
    List<Buff> dispel(long fighterId) {
        List<Buff> carried = buffs.remove(fighterId);
        if (carried == null) {
            return List.of();
        }
        // Désenvoûter ne fait pas descendre de sa monture
        List<Buff> removed = new ArrayList<>();
        for (Buff buff : carried) {
            if (survivesDispel(fighterId, buff)) {
                add(fighterId, buff);
            } else {
                removed.add(buff);
            }
        }
        removed.forEach(buff -> reversal.revert(fighterId, buff));
        return List.copyOf(removed);
    }

    /** Fin du tour de ce combattant : ses effets perdent un tour, ceux qui arrivent à 0 s'en vont. */
    void elapseOn(long fighterId) {
        List<Buff> carried = buffs.get(fighterId);
        if (carried == null) {
            return;
        }
        List<Buff> kept = new ArrayList<>();
        for (Buff buff : carried) {
            Buff elapsed = buff.elapsed();
            if (elapsed.expired()) {
                reversal.revert(fighterId, buff);
                ended(fighterId, buff, false);
            } else {
                kept.add(elapsed);
            }
        }
        buffs.put(fighterId, kept);
    }

    /** Il tombe : ses propres effets s'arrêtent, et ceux qu'il avait posés sur les autres aussi. */
    void fallen(long fighterId) {
        buffs.remove(fighterId);
        endedBuffs.removeIf(ended -> ended.fighterId() == fighterId);
        buffs.forEach((carrierId, carried) -> carried.removeIf(buff -> {
            boolean cast = buff.casterId() == fighterId;
            if (cast) {
                reversal.revert(carrierId, buff);
                ended(carrierId, buff, true);
            }
            return cast;
        }));
    }

    /** Les effets partis depuis le dernier appel. */
    List<Fight.EndedBuff> takeEnded() {
        List<Fight.EndedBuff> taken = List.copyOf(endedBuffs);
        endedBuffs.clear();
        return taken;
    }

    private void ended(long carrierId, Buff buff, boolean casterFell) {
        if (standing.test(carrierId)) {
            endedBuffs.add(new Fight.EndedBuff(carrierId, buff, casterFell));
        }
    }
}
