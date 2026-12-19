package fr.emu129.domain.ai.selection;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;

import fr.emu129.domain.ai.behavior.BehaviorKind;
import fr.emu129.domain.ai.behavior.Behaviors;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Les groupes de comportements par défaut : ceux donnés à certains monstres, sinon déduits de leurs sorts.
 * <ul>
 *     <li>des sorts de soin : soutien dès qu'un allié est sous la moitié de sa vie ;</li>
 *     <li>que des attaques à distance (portée minimale de 2 ou plus) : distance, sinon mêlée.</li>
 * </ul>
 */
public final class DefaultBehaviorProfiles implements BehaviorProfiles {

    /** Sous cette part de sa vie, un monstre fuyard s'enfuit. */
    public static final int FLEE_BELOW_PERCENT = 50;

    private static final BehaviorProfile HIT_AND_RUN = BehaviorProfile.always(BehaviorKind.MELEE)
            .first(Conditions.lifeBelow(FLEE_BELOW_PERCENT), BehaviorKind.COWARD);
    private static final BehaviorProfile PASSIVE = BehaviorProfile.always(BehaviorKind.PASSIVE);

    /** Monstres au comportement connu, par numéro de monstre. */
    private static final Map<Integer, BehaviorProfile> KNOWN = Map.of(
            43, HIT_AND_RUN, // Tofu
            98, HIT_AND_RUN, // Tofu
            111, HIT_AND_RUN, // Tofu Maléfique
            252, PASSIVE // Coffre au trésor
    );

    private final Map<Integer, BehaviorProfile> known;

    public DefaultBehaviorProfiles() {
        this(KNOWN);
    }

    /** @param known groupes imposés, par numéro de monstre */
    public DefaultBehaviorProfiles(Map<Integer, BehaviorProfile> known) {
        this.known = Map.copyOf(Objects.requireNonNull(known, "known"));
    }

    @Override
    public BehaviorProfile profileOf(Fighter fighter) {
        if (fighter.combatant() instanceof Combatant.Monster monster && known.containsKey(monster.monster().id())) {
            return known.get(monster.monster().id());
        }
        return inferred(fighter.spells().values());
    }

    static BehaviorProfile inferred(Collection<SpellLevel> spells) {
        boolean rangedOnly = spells.stream().anyMatch(SpellRole.ATTACK::matches)
                && spells.stream().filter(SpellRole.ATTACK::matches).allMatch(spell -> spell.range().min() >= 2);
        BehaviorProfile profile = BehaviorProfile.always(rangedOnly ? BehaviorKind.RANGED : BehaviorKind.MELEE);
        if (spells.stream().anyMatch(SpellRole.HEAL::matches)) {
            profile = profile.first(Conditions.allyLifeBelow(Behaviors.HEAL_BELOW_PERCENT), BehaviorKind.SUPPORT);
        }
        return profile;
    }
}
