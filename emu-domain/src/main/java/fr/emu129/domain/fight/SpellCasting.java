package fr.emu129.domain.fight;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import fr.emu129.domain.spell.EffectTargets;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Lance un sort dans un combat : vérifie qu'il peut partir, tire le coup critique ou l'échec critique, puis
 * applique ses effets à tous les combattants debout dans chaque zone, alliés compris, comme en 1.29, sauf pour
 * les effets qui ne visent qu'un camp ou que le lanceur (voir {@link EffectTargets}).
 *
 * <p>Les effets qui durent (poisons, bonus et malus, retraits de PA ou de PM, armures, renvois, états) sont posés
 * sur leur cible et comptés en tours de celle-ci ; voir {@link Buff}. Poussées, attirances, téléportations et
 * échanges de places déplacent les combattants. Les invocations entrent dans l'ordre de jeu après leur
 * lanceur ; les pièges et les glyphes restent au sol (voir {@link Mark}).
 *
 * <p>Ses effets sont confiés à {@link SpellEffects}, qui appelle la classe de chaque famille : coups
 * ({@link Blows}), effets qui durent ({@link LastingSpellEffects}), déplacements ({@link Displacements}),
 * invocations ({@link Summoning}), pièges et glyphes ({@link MarkEffects}) ; {@link TurnEffects} règle ceux qui
 * partent tout seuls.
 */
public final class SpellCasting {

    private static final int PERCENT = 100;

    private SpellCasting() {
    }

    public static Outcome cast(Fight fight, FightGrid grid, long casterId, int spellId, int targetCell,
                               RandomGenerator random) {
        Objects.requireNonNull(fight, "fight");
        Objects.requireNonNull(grid, "grid");
        Objects.requireNonNull(random, "random");
        Optional<CastRefusal> refusal = fight.castRefusal(casterId, spellId, targetCell, grid);
        if (refusal.isPresent()) {
            return new Outcome.Refused(refusal.get());
        }
        Fighter caster = fight.fighter(casterId).orElseThrow();
        return castLevel(fight, grid, caster, caster.spell(spellId).orElseThrow(), targetCell, random);
    }

    /**
     * Un coup d'arme (ou à mains nues) : comme un sort, avec le coût, la portée, les taux et les effets de l'arme
     * portée (voir {@link Weapon}), ou du coup de poing {@code bareHands} sans arme. L'échec critique termine le
     * tour.
     *
     * @param bareHands le coup de poing (sort 0), pour un combattant sans arme
     */
    public static Outcome closeCombat(Fight fight, FightGrid grid, long casterId, SpellLevel bareHands,
                                      int targetCell, RandomGenerator random) {
        Objects.requireNonNull(fight, "fight");
        Objects.requireNonNull(grid, "grid");
        Objects.requireNonNull(bareHands, "bareHands");
        Objects.requireNonNull(random, "random");
        Optional<Fighter> found = fight.fighter(casterId);
        if (found.isEmpty()) {
            return new Outcome.Refused(CastRefusal.NOT_YOUR_TURN);
        }
        SpellLevel level = closeCombatLevel(fight, found.get(), bareHands);
        Optional<CastRefusal> refusal = fight.closeCombatRefusal(casterId, level, targetCell, grid);
        if (refusal.isPresent()) {
            return new Outcome.Refused(refusal.get());
        }
        return castLevel(fight, grid, found.get(), level, targetCell, random);
    }

    /** Le coup d'arme du combattant : son arme, avec son habileté et ses maîtrises, ou le coup de poing. */
    static SpellLevel closeCombatLevel(Fight fight, Fighter caster, SpellLevel bareHands) {
        if (!(caster.combatant() instanceof Combatant.Player player) || player.weapon().isEmpty()) {
            return withFists(bareHands, LifeChanges.total(fight, caster.id(), Buff.Effect.StrongFists.class,
                    Buff.Effect.StrongFists::percent));
        }
        Weapon weapon = player.weapon().get();
        int mastery = Math.max(mastery(fight, caster, weapon.typeId()),
                mastery(fight, caster, Buff.Effect.WeaponMastery.EVERY_WEAPON));
        int discount = LifeChanges.total(fight, caster.id(), Buff.Effect.CheaperWeapon.class,
                Buff.Effect.CheaperWeapon::actionPoints);
        return weapon.asSpellLevel(Weapon.ability(player.character().breed(), weapon.typeId()) + mastery, discount);
    }

    /** @param percent part des dommages que font les poings, 0 pour les laisser tels quels */
    private static SpellLevel withFists(SpellLevel bareHands, int percent) {
        if (percent == 0) {
            return bareHands;
        }
        return new SpellLevel(bareHands.spellId(), bareHands.grade(), bareHands.requiredLevel(),
                bareHands.actionPoints(), bareHands.range(), bareHands.criticalHitRate(),
                bareHands.criticalFailureRate(), bareHands.criticalFailureEndsTurn(), bareHands.limits(),
                multiplied(bareHands.effects(), percent), multiplied(bareHands.criticalEffects(), percent),
                bareHands.requiredStates(), bareHands.forbiddenStates());
    }

    private static List<SpellEffect> multiplied(List<SpellEffect> effects, int percent) {
        return effects.stream().map(effect -> EffectKind.of(effect.effectId()).filter(EffectKind::hurts).isEmpty()
                ? effect : new SpellEffect(effect.effectId(), effect.param1() * percent / PERCENT,
                effect.param2() * percent / PERCENT, effect.param3(), effect.duration(), effect.chance(), "",
                effect.area(), effect.targets())).toList();
    }

    private static int mastery(Fight fight, Fighter caster, int weaponTypeId) {
        return fight.buffs(caster.id()).stream().map(Buff::effect)
                .filter(effect -> effect instanceof Buff.Effect.WeaponMastery found
                        && found.weaponTypeId() == weaponTypeId)
                .mapToInt(effect -> ((Buff.Effect.WeaponMastery) effect).percent()).sum();
    }

    private static Outcome castLevel(Fight fight, FightGrid grid, Fighter caster, SpellLevel level, int targetCell,
                                     RandomGenerator random) {
        long casterId = caster.id();
        fight.recordCast(casterId, level, targetCell);
        EffectScene scene = EffectScene.of(fight, grid, random);
        int failureRate = criticalFailureRate(level.criticalFailureRate(),
                fight.bonus(casterId, Statistic.CRITICAL_FAILURES));
        if (failureRate > 0 && random.nextInt(failureRate) == 0) {
            return new Outcome.Cast(level, targetCell, Kind.CRITICAL_FAILURE, scene.events(),
                    level.criticalFailureEndsTurn());
        }
        int criticalRate = FightFormulas.criticalRate(level.criticalHitRate(), caster.stats());
        boolean critical = criticalRate > 0 && random.nextInt(criticalRate) == 0;
        List<SpellEffect> effects = critical && !level.criticalEffects().isEmpty()
                ? level.criticalEffects() : level.effects();
        SpellEffects applied = new SpellEffects(scene);
        for (SpellEffect effect : drawn(effects, random)) {
            applied.apply(caster, level.spellId(), effect, targetCell);
        }
        if (level.spellId() != Weapon.SPELL_ID && effects.stream().noneMatch(SpellCasting::playsCards)) {
            new LastingSpellEffects(scene).drawCard(caster);
        }
        return new Outcome.Cast(level, targetCell, critical ? Kind.CRITICAL_HIT : Kind.NORMAL, scene.events(),
                false);
    }

    private static boolean playsCards(SpellEffect effect) {
        return EffectKind.of(effect.effectId()).filter(EffectKind.DiscardCards.class::isInstance).isPresent();
    }

    /**
     * Les effets d'un lancer. Ceux qui ont une chance de partir s'excluent : un seul est tiré, selon leurs chances
     * (Bluff frappe à l'eau ou à l'air, un sort de Xélor rend 1 PA 10 % du temps et rien les 90 autres). Seul de son
     * espèce, un tel effet part ou non.
     */
    static List<SpellEffect> drawn(List<SpellEffect> effects, RandomGenerator random) {
        List<SpellEffect> uncertain = effects.stream().filter(effect -> effect.chance() > 0).toList();
        if (uncertain.isEmpty()) {
            return effects;
        }
        int total = uncertain.stream().mapToInt(SpellEffect::chance).sum();
        int left = random.nextInt(uncertain.size() == 1 ? PERCENT : total);
        SpellEffect chosen = null;
        for (SpellEffect effect : uncertain) {
            if (left >= 0 && left < effect.chance()) {
                chosen = effect;
            }
            left -= effect.chance();
        }
        List<SpellEffect> drawn = new ArrayList<>();
        for (SpellEffect effect : effects) {
            // le même objet : deux effets identiques ne partent pas ensemble
            if (effect.chance() <= 0 || effect == chosen) {
                drawn.add(effect);
            }
        }
        return List.copyOf(drawn);
    }

    /** Le n du « 1 chance sur n » d'échec critique : chaque bonus d'échecs critiques le rapproche de 1. */
    static int criticalFailureRate(int baseRate, int bonus) {
        if (baseRate <= 0) {
            return 0;
        }
        return Math.max(1, baseRate - bonus);
    }

    /**
     * Punition : au plus fort à mi-vie, nul à vie pleine ou presque nulle :
     * {@code (cos(2π(vie/max − ½)) + 1)² / 4 × max × pourcentage / 100}.
     */
    static int punishmentDamage(int life, int maxLife, int percent) {
        if (maxLife <= 0 || percent <= 0) {
            return 0;
        }
        double base = Math.cos(2 * Math.PI * ((double) life / maxLife - 0.5)) + 1;
        return Math.max(0, (int) (base * base / 4 * maxLife * percent / PERCENT));
    }

    /**
     * Le combattant vient d'arriver sur sa cellule : s'il entre dans un piège, celui-ci disparaît et lance son
     * sort autour de lui.
     *
     * @return le piège déclenché et ce qu'il a fait ; vide s'il n'y en avait pas
     */
    public static Optional<TrapTriggered> enterCell(Fight fight, FightGrid grid, long fighterId,
                                                    RandomGenerator random) {
        return new TurnEffects(EffectScene.of(fight, grid, random)).enterCell(fighterId);
    }

    /**
     * Ce combattant a fini de marcher : les auras où il se trouve repartent.
     *
     * @return ce qui s'est passé, dans l'ordre
     */
    public static List<Event> enterAuras(Fight fight, FightGrid grid, long fighterId, RandomGenerator random) {
        return new TurnEffects(EffectScene.of(fight, grid, random)).enterAuras(fighterId);
    }

    /**
     * Début du tour de ce combattant : ses poisons le blessent (ou le soignent), avec les caractéristiques de
     * leur lanceur au moment du sort.
     *
     * @return ce qui s'est passé, dans l'ordre
     */
    public static List<Event> startTurn(Fight fight, FightGrid grid, long fighterId, RandomGenerator random) {
        return new TurnEffects(EffectScene.of(fight, grid, random)).startTurn(fighterId);
    }

    /**
     * Début du combat : donne à ce combattant ce que font ses sorts passifs, sans qu'il les lance.
     *
     * @return ce qui s'est passé, dans l'ordre
     */
    public static List<Event> applyPassives(Fight fight, FightGrid grid, long fighterId, List<SpellLevel> passives,
                                            RandomGenerator random) {
        EffectScene scene = EffectScene.of(fight, grid, random);
        new SpellEffects(scene).givePassives(fighterId, passives);
        return scene.events();
    }

    /**
     * Fin du tour de ce combattant, avant que ses effets perdent un tour : chaque poison de PA lui fait perdre de
     * la vie pour les PA dépensés pendant le tour, moins son armure et sa réduction physique.
     *
     * @return ce qui s'est passé, dans l'ordre
     */
    public static List<Event> endTurn(Fight fight, FightGrid grid, long fighterId, RandomGenerator random) {
        return new TurnEffects(EffectScene.of(fight, grid, random)).endTurn(fighterId);
    }

    public enum Kind {
        NORMAL,
        CRITICAL_HIT,
        CRITICAL_FAILURE
    }

    /** Ce que le lancer a fait. */
    public sealed interface Outcome {

        record Refused(CastRefusal reason) implements Outcome {
            public Refused {
                Objects.requireNonNull(reason, "reason");
            }
        }

        /** @param endsTurn un échec critique de ce sort termine le tour du lanceur */
        record Cast(SpellLevel level, int targetCell, Kind kind, List<Event> events, boolean endsTurn)
                implements Outcome {
            public Cast {
                Objects.requireNonNull(level, "level");
                Objects.requireNonNull(kind, "kind");
                events = List.copyOf(events);
            }
        }
    }

    /**
     * Un piège déclenché.
     *
     * @param fighterId celui qui est entré dedans
     */
    public record TrapTriggered(long fighterId, Mark mark, List<Event> events) {
        public TrapTriggered {
            Objects.requireNonNull(mark, "mark");
            events = List.copyOf(events);
        }
    }

    /** Un changement à montrer aux joueurs, dans l'ordre où il s'est produit. */
    public sealed interface Event {

        /**
         * @param delta   vie gagnée (positive) ou perdue (négative)
         * @param element celui des dommages ; aucun pour un soin, une poussée ou un renvoi
         */
        record LifeChanged(long fighterId, int delta, Optional<Element> element) implements Event {

            public LifeChanged {
                Objects.requireNonNull(element, "element");
            }

            public LifeChanged(long fighterId, int delta) {
                this(fighterId, delta, Optional.empty());
            }
        }

        record Died(long fighterId) implements Event {
        }

        /** Une invocation quitte le combat d'un coup, sans mourir : son départ ne retarde pas la suite. */
        record Withdrawn(long fighterId) implements Event {
        }

        /** Un effet qui dure est posé : bonus, malus, poison, armure, renvoi ou état. */
        record BuffAdded(long fighterId, Buff buff) implements Event {
            public BuffAdded {
                Objects.requireNonNull(buff, "buff");
            }
        }

        /** La cible a esquivé une partie d'un retrait de PA (ou de PM). */
        record PointsDodged(long fighterId, boolean actionPoints, int amount) implements Event {
        }

        /** Une armure a réduit le coup. */
        record DamageReduced(long fighterId, int amount) implements Event {
        }

        record StateRemoved(long fighterId, int stateId) implements Event {
        }

        /** Désenvoûtement : tous ses effets qui duraient sont partis. */
        record BuffsRemoved(long fighterId) implements Event {
        }

        /** Ce joueur vient de tirer la dernière de ces cartes. */
        record CardDrawn(String name, List<Integer> hand) implements Event {
            public CardDrawn {
                Objects.requireNonNull(name, "name");
                hand = List.copyOf(hand);
            }
        }

        /** Ce joueur a joué ces cartes, et n'en a plus ; vide s'il n'en avait pas. */
        record HandPlayed(String name, List<Integer> hand) implements Event {
            public HandPlayed {
                Objects.requireNonNull(name, "name");
                hand = List.copyOf(hand);
            }
        }

        /** Des effets sont partis avant la fin de leur durée : voici ceux qui restent. */
        record BuffsRefreshed(long fighterId, List<Buff> kept) implements Event {
            public BuffsRefreshed {
                kept = List.copyOf(kept);
            }
        }

        /** Il passera son prochain tour. */
        record TurnSkipped(long fighterId) implements Event {
        }

        /** Poussé ou attiré jusqu'à cette case, en glissant. */
        record Slid(long fighterId, int cellId) implements Event {
        }

        /** Téléporté sur cette case (téléportation, échange de places). */
        record Teleported(long fighterId, int cellId) implements Event {
        }

        /** Un monstre invoqué entre dans le combat ; l'ordre de jeu change. */
        record Summoned(long summonerId, Fighter summon, List<Long> order) implements Event {
            public Summoned {
                Objects.requireNonNull(summon, "summon");
                order = List.copyOf(order);
            }
        }

        /** Plus invisible. */
        record Revealed(long fighterId) implements Event {
        }

        /** Le lanceur soulève la cible : elle se déplace avec lui. */
        record Carried(long carrierId, long carriedId) implements Event {
        }

        /** Le lanceur jette celui qu'il portait sur cette case. */
        record Thrown(long carrierId, long carriedId, int cellId) implements Event {
        }

        /** Laisse spirituelle : un allié tombé revient dans le combat ; l'ordre de jeu est rappelé. */
        record Revived(long casterId, Fighter fighter, List<Long> order) implements Event {
            public Revived {
                Objects.requireNonNull(fighter, "fighter");
                order = List.copyOf(order);
            }
        }

        /** Vol de kamas : le voleur prend jusqu'à {@code amount} kamas à sa cible (voir le service de combat). */
        record KamasStolen(long thiefId, long victimId, int amount) implements Event {
        }

        /** Un piège ou un glyphe est posé. */
        record MarkPlaced(Mark mark) implements Event {
            public MarkPlaced {
                Objects.requireNonNull(mark, "mark");
            }
        }

        /** Un piège adverse est découvert : le camp d'en face le voit désormais aussi. */
        record MarkRevealed(Mark mark) implements Event {
            public MarkRevealed {
                Objects.requireNonNull(mark, "mark");
            }
        }
    }
}
