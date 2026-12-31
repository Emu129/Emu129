package fr.emu129.domain.ai.selection;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import fr.emu129.domain.ai.behavior.BehaviorKind;
import fr.emu129.domain.ai.behavior.Behaviors;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.bot.BotRole;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Les groupes de comportements par défaut : ceux donnés à certains monstres, sinon déduits de leurs sorts.
 * <ul>
 *     <li>des sorts de soin : soutien dès qu'un allié est sous la moitié de sa vie ;</li>
 *     <li>ni attaque ni affaiblissement, mais des invocations : invocateur ;</li>
 *     <li>ni attaque ni affaiblissement, mais des soins ou des bonus : soutien ;</li>
 *     <li>que des attaques qui portent loin (ou pas au contact) : distance, sinon mêlée.</li>
 * </ul>
 * Un personnage joué par l'IA suit d'abord le rôle de sa classe : soigneur ou gardien.
 */
public final class DefaultBehaviorProfiles implements BehaviorProfiles {

    /** Sous cette part de sa vie, un monstre fuyard ne s'approche plus que pour frapper. */
    public static final int FLEE_BELOW_PERCENT = 50;

    /** À partir de cette portée, une attaque se lance de loin. */
    public static final int RANGED_REACH = 8;
    private static final BehaviorProfile HIT_AND_RUN = BehaviorProfile.always(BehaviorKind.HIT_AND_RUN)
            .first(Conditions.lifeBelow(FLEE_BELOW_PERCENT).and(Conditions.canAttack().negate()), BehaviorKind.COWARD);
    private static final BehaviorProfile PASSIVE = BehaviorProfile.always(BehaviorKind.PASSIVE);

    /** Monstres au comportement connu, par numéro de monstre. */
    private static final Map<Integer, BehaviorProfile> KNOWN = known();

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
        BehaviorProfile inferred = inferred(fighter.spells().values());
        return fighter.combatant() instanceof Combatant.Player player && player.role().isEmpty()
                ? played(BotRole.of(player.character().breed()), fighter.spells().values(), inferred) : inferred;
    }

    /** Un personnage joué par l'IA tient le rôle de sa classe, s'il en a déjà les sorts. */
    private static BehaviorProfile played(BotRole role, Collection<SpellLevel> spells, BehaviorProfile otherwise) {
        return switch (role) {
            case HEALER -> has(spells, SpellRole.HEAL) ? BehaviorProfile.always(BehaviorKind.HEALER) : otherwise;
            case TANK -> BehaviorProfile.always(BehaviorKind.GUARDIAN);
            case DAMAGE -> otherwise;
        };
    }

    private static Map<Integer, BehaviorProfile> known() {
        Map<Integer, BehaviorProfile> profiles = new HashMap<>();
        profiles.put(252, PASSIVE); // Coffre au trésor
        profiles.put(2795, BehaviorProfile.always(BehaviorKind.TIME_BOMB)); // Krokille
        profiles.put(1181, BehaviorProfile.always(BehaviorKind.DEVOURER)); // Gloutoblop
        // Gloutovore et son archimonstre, Gloubibou le Gars
        List.of(216, 2495).forEach(eater -> profiles.put(eater, BehaviorProfile.always(BehaviorKind.PREDATOR)));
        // Les tofus, d'Incarnam au Tofulailler, avec le Batofu, le Tofu Royal et les archimonstres. Pas le Tofukaz,
        // la Tofoune ni les tofus obèses, qui viennent au contact.
        List.of(43, 98, 111, 120, 382, 473, 794, 796, 800, 801, 803, 805, 807, 841, 868, 970, 2355, 2356, 2357, 2788)
                .forEach(tofu -> profiles.put(tofu, HIT_AND_RUN));
        // Les pissenlits, archimonstre compris
        List.of(79, 979, 2348).forEach(dandelion -> profiles.put(dandelion, HIT_AND_RUN));
        return Map.copyOf(profiles);
    }

    static BehaviorProfile inferred(Collection<SpellLevel> spells) {
        BehaviorProfile profile = BehaviorProfile.always(fallback(spells));
        if (has(spells, SpellRole.HEAL)) {
            profile = profile.first(Conditions.allyLifeBelow(Behaviors.HEAL_BELOW_PERCENT), BehaviorKind.SUPPORT);
        }
        return profile;
    }

    private static BehaviorKind fallback(Collection<SpellLevel> spells) {
        if (!has(spells, SpellRole.ATTACK)) {
            if (has(spells, SpellRole.HINDER)) {
                return BehaviorKind.MELEE;
            }
            if (has(spells, SpellRole.SUMMON)) {
                return BehaviorKind.SUMMONER;
            }
            return has(spells, SpellRole.HEAL) || has(spells, SpellRole.BOOST) ? BehaviorKind.SUPPORT
                    : BehaviorKind.MELEE;
        }
        return spells.stream().filter(SpellRole.ATTACK::matches).allMatch(DefaultBehaviorProfiles::fromAfar)
                ? BehaviorKind.RANGED : BehaviorKind.MELEE;
    }

    private static boolean has(Collection<SpellLevel> spells, SpellRole role) {
        return spells.stream().anyMatch(role::matches);
    }

    private static boolean fromAfar(SpellLevel spell) {
        return spell.range().min() >= 2 || spell.range().max() >= RANGED_REACH;
    }
}
