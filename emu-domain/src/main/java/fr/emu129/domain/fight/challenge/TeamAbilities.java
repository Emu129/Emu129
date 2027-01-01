package fr.emu129.domain.fight.challenge;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import fr.emu129.domain.fight.CombatCatalog;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.EffectKind;
import fr.emu129.domain.fight.Element;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.Statistic;
import fr.emu129.domain.fight.Weapon;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Ce que des joueurs savent faire en combat, d'après les sorts qu'ils ont les PA de lancer, leur arme et leurs
 * invocations. Le suivi des challenges s'appuie sur les mêmes règles : ce qui fait échouer un challenge est
 * exactement ce que le tirage a cherché.
 */
final class TeamAbilities {

    private static final int WHOLE_WEAPON_DAMAGE = 100;
    /** Un invoqué qu'on regarde sans le faire entrer dans le combat. */
    private static final long NOBODY = Long.MIN_VALUE;

    private final CombatCatalog catalog;
    private final Set<Ability> abilities = EnumSet.noneOf(Ability.class);
    private final Set<Element> elements = EnumSet.noneOf(Element.class);

    private TeamAbilities(CombatCatalog catalog) {
        this.catalog = catalog;
    }

    static Set<Ability> of(Fight fight, List<Fighter> allies) {
        TeamAbilities team = new TeamAbilities(fight.catalog());
        allies.forEach(team::add);
        if (team.elements.size() > 1) {
            team.abilities.add(Ability.CHANGE_ELEMENT);
        }
        if (allies.stream().allMatch(team::canSpendAllActionPoints)) {
            team.abilities.add(Ability.SPEND_ALL_ACTION_POINTS);
        }
        return team.abilities;
    }

    /** Les sorts que ce combattant a les PA de lancer. */
    static List<SpellLevel> castable(Fighter fighter) {
        return fighter.spells().values().stream()
                .filter(level -> level.actionPoints() <= fighter.actionPoints()).toList();
    }

    private void add(Fighter ally) {
        for (SpellLevel level : castable(ally)) {
            for (SpellEffect effect : effectsOf(level)) {
                addAction(effect);
                addSpell(ally, effect);
            }
        }
        weaponOf(ally).filter(level -> level.actionPoints() <= ally.actionPoints())
                .ifPresent(level -> effectsOf(level).forEach(effect -> {
                    addAction(effect);
                    if (hurtsAtOnce(effect)) {
                        abilities.add(Ability.HURT_WITH_WEAPON);
                    }
                }));
    }

    /** Ce que permet un effet, qu'il vienne d'un sort, d'une arme ou d'une invocation. */
    private void addAction(SpellEffect effect) {
        removal(effect).ifPresent(abilities::add);
        Optional<EffectKind> kind = kindOf(effect);
        if (kind.filter(TeamAbilities::heals).isPresent()) {
            abilities.add(Ability.HEAL);
        }
        if (hurtsAtOnce(effect)) {
            kind.flatMap(TeamAbilities::elementOf).ifPresent(elements::add);
        }
    }

    private void addSpell(Fighter caster, SpellEffect effect) {
        Optional<EffectKind> kind = kindOf(effect);
        if (kind.filter(TeamAbilities::heals).isPresent() && !(kind.get() instanceof EffectKind.GiveLife)
                && effect.targets().accepts(true, true, false)) {
            abilities.add(Ability.HEAL_ONESELF);
        }
        List<SpellEffect> summoned = summonedBy(caster, effect);
        summoned.forEach(this::addAction);
        boolean indirectly = hurtsIndirectly(effect) || summoned.stream().anyMatch(TeamAbilities::hurts);
        if (indirectly) {
            abilities.add(Ability.HURT_INDIRECTLY);
        }
        if (indirectly || hurtsAtOnce(effect)) {
            abilities.add(Ability.HURT_WITH_SPELL);
        }
    }

    /** Les effets des sorts de l'invocation que cet effet appelle ; aucun s'il n'en appelle pas, ou si elle ne joue pas. */
    private List<SpellEffect> summonedBy(Fighter caster, SpellEffect effect) {
        boolean summons = kindOf(effect).filter(kind -> kind instanceof EffectKind.Summon summon && summon.playing()
                || kind instanceof EffectKind.KillAndSummon).isPresent();
        if (!summons) {
            return List.of();
        }
        return catalog.summon(effect.param1(), Math.max(1, effect.param2()), NOBODY, caster.team(), caster.cellId())
                .stream().flatMap(summoned -> castable(summoned).stream())
                .flatMap(level -> effectsOf(level).stream()).toList();
    }

    private boolean hurtsIndirectly(SpellEffect effect) {
        return kindOf(effect).filter(kind -> switch (kind) {
            case EffectKind.Trap _, EffectKind.Glyph _, EffectKind.DelayedSpell _, EffectKind.EveryTurnSpell _ ->
                    catalog.spellLevel(effect.param1(), Math.max(1, effect.param2())).stream()
                            .flatMap(level -> level.effects().stream()).anyMatch(TeamAbilities::hurts);
            case EffectKind.Reflect _ -> true;
            case EffectKind.Push _, EffectKind.PushTowardTarget _, EffectKind.ActionPointPoison _ ->
                    touchesEnemies(effect);
            default -> kind.hurts() && effect.duration() != 0 && touchesEnemies(effect);
        }).isPresent();
    }

    /**
     * Ce combattant peut dépenser exactement ses PA à chaque tour, avec les sorts sans délai de relance et son arme,
     * ou ses poings.
     */
    private boolean canSpendAllActionPoints(Fighter fighter) {
        int points = Math.max(0, fighter.actionPoints());
        boolean[] spendable = new boolean[points + 1];
        spendable[0] = true;
        for (SpellLevel level : actionsOfEveryTurn(fighter)) {
            int cost = level.actionPoints();
            int casts = level.limits().perTurn() > 0 ? level.limits().perTurn() : points;
            for (int cast = 0; cast < casts && cost > 0; cast++) {
                for (int spent = points; spent >= cost; spent--) {
                    spendable[spent] |= spendable[spent - cost];
                }
            }
        }
        return spendable[points];
    }

    private List<SpellLevel> actionsOfEveryTurn(Fighter fighter) {
        List<SpellLevel> actions = new ArrayList<>(castable(fighter).stream()
                .filter(level -> level.limits().cooldown() == 0).toList());
        weaponOf(fighter).or(() -> catalog.spellLevel(Weapon.SPELL_ID, 1)).ifPresent(actions::add);
        return actions;
    }

    private static Optional<SpellLevel> weaponOf(Fighter fighter) {
        return fighter.combatant() instanceof Combatant.Player player
                ? player.weapon().map(weapon -> weapon.asSpellLevel(WHOLE_WEAPON_DAMAGE)) : Optional.empty();
    }

    private static Set<SpellEffect> effectsOf(SpellLevel level) {
        Set<SpellEffect> effects = new HashSet<>(level.effects());
        effects.addAll(level.criticalEffects());
        return effects;
    }

    // ------------------------------------------------------------------ règles communes au tirage et au suivi

    /** Ce que cet effet retire aux adversaires : PA, PM ou portée. */
    static Optional<Ability> removal(SpellEffect effect) {
        if (!touchesEnemies(effect)) {
            return Optional.empty();
        }
        return kindOf(effect).map(kind -> switch (kind) {
            case EffectKind.RemovePoints remove -> pointsRemoval(remove.actionPoints());
            case EffectKind.StealPoints steal -> pointsRemoval(steal.actionPoints());
            case EffectKind.Modify modify when modify.statistic() == Statistic.RANGE && modify.sign() < 0 ->
                    Ability.REMOVE_RANGE;
            case EffectKind.StealStatistic steal when steal.statistic() == Statistic.RANGE -> Ability.REMOVE_RANGE;
            default -> null;
        });
    }

    private static Ability pointsRemoval(boolean actionPoints) {
        return actionPoints ? Ability.REMOVE_ACTION_POINTS : Ability.REMOVE_MOVEMENT_POINTS;
    }

    static boolean heals(EffectKind kind) {
        return kind instanceof EffectKind.Heal || kind instanceof EffectKind.FixedHeal
                || kind instanceof EffectKind.GiveLife;
    }

    static Optional<Element> elementOf(EffectKind kind) {
        return switch (kind) {
            case EffectKind.Damage damage -> Optional.of(damage.element());
            case EffectKind.LifeSteal steal -> Optional.of(steal.element());
            case EffectKind.CasterLifeDamage damage -> Optional.of(damage.element());
            default -> Optional.empty();
        };
    }

    static Optional<EffectKind> kindOf(SpellEffect effect) {
        return EffectKind.of(effect.effectId());
    }

    private static boolean hurts(SpellEffect effect) {
        return kindOf(effect).filter(EffectKind::hurts).isPresent() && touchesEnemies(effect);
    }

    static boolean hurtsAtOnce(SpellLevel level) {
        return level.effects().stream().anyMatch(TeamAbilities::hurtsAtOnce);
    }

    private static boolean hurtsAtOnce(SpellEffect effect) {
        return hurts(effect) && effect.duration() == 0;
    }

    private static boolean touchesEnemies(SpellEffect effect) {
        return effect.targets().accepts(false, false, false);
    }
}
