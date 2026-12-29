package fr.emu129.infrastructure.combat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.LongFunction;

import fr.emu129.domain.fight.Buff;
import fr.emu129.domain.fight.Element;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.Mark;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.Statistic;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Ce qu'un effet de sort de classe doit faire, d'après son numéro et ses paramètres au client 1.29, écrit à part du
 * moteur de combat pour pouvoir le contredire. Lance l'effet dans une {@link SpellScene} et note chaque écart entre
 * ce qui est attendu et ce qui s'est passé.
 */
final class SpellEffectCheck {

    private static final int PERCENT = 100;
    private static final int PARALYSING_POISON = 200;

    /** Les bonus et malus simples : ce qu'ils changent, et dans quel sens. */
    private record Bonus(String name, int sign, BiFunction<Fight, Fighter, Integer> value) {
    }

    private static final Map<Integer, Bonus> BONUSES = new HashMap<>();

    static {
        bonus("PA", (fight, fighter) -> fighter.actionPoints(), List.of(111, 120), List.of());
        bonus("PM", (fight, fighter) -> fighter.movementPoints(), List.of(78, 128), List.of());
        bonus("vie maximale", (fight, fighter) -> fighter.maxLife(), List.of(110, 125), List.of(153));
        bonus("portée", (fight, fighter) -> fighter.stats().range(), List.of(117), List.of(116));
        bonus("dommages", (fight, fighter) -> fighter.stats().damage(), List.of(112, 121), List.of(145));
        bonus("% dommages", (fight, fighter) -> fighter.stats().damagePercent(), List.of(138), List.of(186));
        bonus("soins", (fight, fighter) -> fighter.stats().heals(), List.of(178), List.of(179));
        bonus("coups critiques", (fight, fighter) -> fighter.stats().criticalHits(), List.of(115), List.of(171));
        bonus("force", (fight, fighter) -> fighter.stats().strength(), List.of(118), List.of(157));
        bonus("intelligence", (fight, fighter) -> fighter.stats().intelligence(), List.of(126), List.of(155));
        bonus("chance", (fight, fighter) -> fighter.stats().chance(), List.of(123), List.of(152));
        bonus("agilité", (fight, fighter) -> fighter.stats().agility(), List.of(119), List.of(154));
        bonus("sagesse", (fight, fighter) -> fighter.stats().wisdom(), List.of(124), List.of(156));
        bonus("esquive PA", (fight, fighter) -> fighter.resistances().dodgeActionPoints(), List.of(160), List.of(162));
        bonus("esquive PM", (fight, fighter) -> fighter.resistances().dodgeMovementPoints(), List.of(161),
                List.of(163));
        bonus("% résistance terre", (fight, fighter) -> fighter.resistances().earth(), List.of(210), List.of(215));
        bonus("% résistance eau", (fight, fighter) -> fighter.resistances().water(), List.of(211), List.of(216));
        bonus("% résistance air", (fight, fighter) -> fighter.resistances().air(), List.of(212), List.of(217));
        bonus("% résistance feu", (fight, fighter) -> fighter.resistances().fire(), List.of(213), List.of(218));
        bonus("% résistance neutre", (fight, fighter) -> fighter.resistances().neutral(), List.of(214), List.of(219));
        bonus("invocations", counted(Statistic.SUMMONS), List.of(182), List.of());
        bonus("échecs critiques", counted(Statistic.CRITICAL_FAILURES), List.of(122), List.of());
        bonus("dommages physiques", counted(Statistic.PHYSICAL_DAMAGE), List.of(142), List.of());
        bonus("réduction magique", counted(Statistic.MAGIC_REDUCTION), List.of(183), List.of(172));
        bonus("réduction physique", counted(Statistic.PHYSICAL_REDUCTION), List.of(184), List.of());
    }

    private final SpellScene scene;
    private final SpellEffect effect;
    private final int roll;
    private final Set<Long> targets;
    private final Map<Long, Fighter> before = new HashMap<>();
    private final Map<Long, Map<String, Integer>> valuesBefore = new HashMap<>();
    private final List<String> gaps = new ArrayList<>();

    private SpellEffectCheck(SpellScene scene) {
        this.scene = scene;
        this.effect = scene.effect;
        this.roll = scene.random.roll(effect.param1(), effect.param2());
        this.targets = scene.expectedTargets();
    }

    /** Les écarts de cet effet ; aucun s'il fait ce qu'il doit. */
    static List<String> gaps(SpellScene scene) {
        SpellEffectCheck check = new SpellEffectCheck(scene);
        check.run();
        return check.gaps;
    }

    private static BiFunction<Fight, Fighter, Integer> counted(Statistic statistic) {
        return (fight, fighter) -> fight.bonus(fighter.id(), statistic);
    }

    private static void bonus(String name, BiFunction<Fight, Fighter, Integer> value, List<Integer> gains,
                              List<Integer> losses) {
        gains.forEach(effectId -> BONUSES.put(effectId, new Bonus(name, 1, value)));
        losses.forEach(effectId -> BONUSES.put(effectId, new Bonus(name, -1, value)));
    }

    private void run() {
        prepare();
        Map<Long, Integer> buffsBefore = new HashMap<>();
        scene.fight.fighters().forEach(fighter -> {
            before.put(fighter.id(), fighter);
            buffsBefore.put(fighter.id(), scene.fight.buffs(fighter.id()).size());
            Map<String, Integer> values = new HashMap<>();
            BONUSES.values().forEach(bonus -> values.put(bonus.name(), bonus.value().apply(scene.fight, fighter)));
            valuesBefore.put(fighter.id(), values);
        });
        int pointsBefore = scene.fight.remainingActionPoints();
        SpellCasting.Outcome outcome = scene.cast();
        if (!(outcome instanceof SpellCasting.Outcome.Cast cast)) {
            gaps.add("le sort part ; obtenu : " + outcome);
            return;
        }
        int points = pointsBefore - scene.level.actionPoints();
        if (!changesCasterPoints()) {
            compare("PA restants du lanceur", points, scene.fight.remainingActionPoints());
        }
        for (Fighter fighter : before.values()) {
            if (!targets.contains(fighter.id()) && fighter.id() != SpellScene.CASTER) {
                boolean same = scene.fighter(fighter.id()).equals(fighter)
                        && scene.fight.buffs(fighter.id()).size() == buffsBefore.get(fighter.id());
                if (!same && !movesOutsideTargets(fighter.id())) {
                    gaps.add(name(fighter.id()) + " n'est pas touché ; obtenu : il l'est");
                }
            }
        }
        check(cast.events());
    }

    private boolean movesOutsideTargets(long id) {
        return id == SpellScene.ALLY && (effect.effectId() == 783 || effect.effectId() == 51);
    }

    private boolean changesCasterPoints() {
        return switch (effect.effectId()) {
            case 101, 111, 120, 168, 84 -> true;
            default -> false;
        };
    }

    /** Ce qu'il faut avoir posé avant pour que l'effet ait quelque chose à faire. */
    private void prepare() {
        switch (effect.effectId()) {
            case 132 -> scene.fight.fighters().forEach(fighter -> scene.addBuff(fighter.id(), 118,
                    new Buff.Effect.Modifier(Statistic.STRENGTH, 33)));
            case 202 -> scene.fight.fighters().forEach(fighter -> scene.addBuff(fighter.id(), 150,
                    new Buff.Effect.Invisible()));
            case 951 -> scene.addState(SpellScene.CASTER, effect.param3());
            default -> {
                // rien à préparer
            }
        }
    }

    private void check(List<SpellCasting.Event> events) {
        int effectId = effect.effectId();
        if (BONUSES.containsKey(effectId)) {
            Bonus bonus = BONUSES.get(effectId);
            targets.forEach(id -> lasts(id, bonus, bonus.sign() * roll));
            checkEnd(bonus);
            return;
        }
        switch (effectId) {
            case 96, 97, 98, 99, 100 -> damage(element(effectId), false);
            case 91, 93, 94 -> damage(element(effectId + 5), true);
            case 82 -> {
                targets.forEach(id -> compare("vie de " + name(id), -roll, lifeChange(id)));
                compare("vie du lanceur", roll * targets.size(), lifeChange(SpellScene.CASTER));
            }
            case 81, 108 -> heal();
            case 143 -> targets.forEach(id -> compare("vie de " + name(id), roll, lifeChange(id)));
            case 89 -> casterLifeDamage();
            case 90 -> giveLife();
            case 109 -> compare("vie du lanceur", -dealt(Element.NEUTRAL, SpellScene.CASTER),
                    lifeChange(SpellScene.CASTER));
            case 672 -> targets.forEach(id -> compare("vie de " + name(id), -punishment(id), lifeChange(id)));
            case 130 -> targets.forEach(id -> happened("vol de " + roll + " kamas à " + name(id), events.contains(
                    new SpellCasting.Event.KamasStolen(SpellScene.CASTER, id, roll))));
            case 101, 168 -> removePoints(true, false);
            case 127, 169 -> removePoints(false, false);
            case 84 -> removePoints(true, true);
            case 77 -> removePoints(false, true);
            case 320 -> steal(116, 117);
            case 268 -> steal(154, 119);
            case 271 -> steal(157, 118);
            case 105, 265 -> armor();
            case 107 -> reflect();
            case 106 -> reflectSpell();
            case 765 -> sacrifice();
            case 776 -> erosion();
            case 788 -> receivedDamageBecomesBonus();
            case 79 -> gamble();
            case 9 -> dodge();
            case 131 -> actionPointPoison();
            case 293 -> boostedSpell();
            case 950 -> targets.forEach(id -> happened("état " + effect.param3() + " sur " + name(id),
                    scene.fight.states(id).contains(effect.param3())));
            case 951 -> happened("état " + effect.param3() + " retiré",
                    !scene.fight.states(SpellScene.CASTER).contains(effect.param3()));
            case 132 -> targets.forEach(id -> happened("envoûtements de " + name(id) + " retirés",
                    scene.fighter(id).stats().strength() == before(id).stats().strength() - 33));
            case 140 -> targets.forEach(id -> happened(name(id) + " passe son tour", scene.fight.takeSkippedTurn(id)));
            case 149 -> targets.forEach(id -> happened("apparence de " + name(id) + " changée",
                    hasBuff(id, Buff.Effect.Appearance.class)));
            case 150 -> targets.forEach(id -> happened(name(id) + " invisible", scene.fight.isInvisible(id)));
            case 202 -> before.keySet().forEach(id -> happened(name(id) + " visible : "
                    + (targets.contains(id) && enemy(id)), scene.fight.isInvisible(id)
                    != (targets.contains(id) && enemy(id))));
            case 4 -> compare("cellule du lanceur", scene.targetCell, cell(SpellScene.CASTER));
            case 5 -> targets.forEach(this::pushed);
            case 6 -> targets.forEach(this::pulled);
            case 8 -> swapped();
            case 783 -> compare("cellule du voisin poussé", scene.targetCell, cell(SpellScene.ALLY));
            case 50 -> targets.forEach(id -> happened(name(id) + " porté",
                    scene.fight.carriedBy(SpellScene.CASTER).equals(Optional.of(id))));
            case 51 -> compare("cellule du porté", scene.targetCell, cell(SpellScene.ALLY));
            case 180 -> doubled();
            case 181, 185 -> summoned(effectId == 181);
            case 400, 401 -> marked(effectId == 400);
            case 666 -> happened("rien ne se passe", events.isEmpty());
            default -> gaps.add("aucune attente écrite pour l'effet " + effectId);
        }
    }

    // ------------------------------------------------------------------ dommages et soins

    private void damage(Element element, boolean steal) {
        if (effect.duration() == 0) {
            int stolen = 0;
            for (long id : targets) {
                int dealt = dealt(element, id);
                stolen += steal ? dealt / 2 : 0;
                compare("vie de " + name(id), -dealt + (steal && id == SpellScene.CASTER ? dealt / 2 : 0),
                        lifeChange(id));
            }
            if (!targets.contains(SpellScene.CASTER)) {
                compare("vie du lanceur", stolen, lifeChange(SpellScene.CASTER));
            }
            return;
        }
        everyTurn(id -> -dealt(element, id));
    }

    /** Un pourcentage de la vie du lanceur : tout de suite, ou à chaque tour de la cible si l'effet dure. */
    private void casterLifeDamage() {
        LongFunction<Integer> lost = id -> -resisted(before(SpellScene.CASTER).life() * roll / PERCENT,
                Element.NEUTRAL, id);
        if (effect.duration() == 0) {
            targets.forEach(id -> compare("vie de " + name(id), lost.apply(id), lifeChange(id)));
        } else {
            everyTurn(lost);
        }
    }

    private void heal() {
        int amount = roll * (PERCENT + before(SpellScene.CASTER).stats().intelligence()) / PERCENT
                + before(SpellScene.CASTER).stats().heals();
        if (effect.duration() == 0) {
            targets.forEach(id -> compare("vie de " + name(id), Math.min(amount,
                    before(id).maxLife() - before(id).life()), lifeChange(id)));
        } else {
            everyTurn(id -> amount);
        }
    }

    /** Rien au lancer, puis la même chose au début de chacun des tours de la cible, le temps de l'effet. */
    private void everyTurn(LongFunction<Integer> perTurn) {
        for (long id : targets) {
            compare("vie de " + name(id) + " au lancer", 0, lifeChange(id));
        }
        for (long id : targets.stream().limit(1).toList()) {
            for (int turn = 1; turn <= effect.duration() + 1; turn++) {
                scene.playUntilTurnOf(id);
                compare("vie de " + name(id) + " au tour " + turn,
                        Math.min(turn, effect.duration()) * perTurn.apply(id), lifeChange(id));
            }
        }
    }

    private int dealt(Element element, long id) {
        FighterStats caster = before(SpellScene.CASTER).stats();
        int characteristic = switch (element) {
            case NEUTRAL, EARTH -> caster.strength();
            case FIRE -> caster.intelligence();
            case WATER -> caster.chance();
            case AIR -> caster.agility();
        };
        return resisted(roll * (PERCENT + characteristic + caster.damagePercent()) / PERCENT + caster.damage(),
                element, id);
    }

    private int resisted(int damage, Element element, long id) {
        Resistances percent = before(id).resistances();
        FighterStats fixed = before(id).stats();
        return Math.max(0, switch (element) {
            case NEUTRAL -> damage * (PERCENT - percent.neutral()) / PERCENT - fixed.neutralReduction();
            case EARTH -> damage * (PERCENT - percent.earth()) / PERCENT - fixed.earthReduction();
            case FIRE -> damage * (PERCENT - percent.fire()) / PERCENT - fixed.fireReduction();
            case WATER -> damage * (PERCENT - percent.water()) / PERCENT - fixed.waterReduction();
            case AIR -> damage * (PERCENT - percent.air()) / PERCENT - fixed.airReduction();
        });
    }

    /** Au plus fort à la moitié de la vie du lanceur. */
    private int punishment(long id) {
        Fighter caster = before(SpellScene.CASTER);
        double share = (double) caster.life() / caster.maxLife();
        double strength = Math.pow(Math.cos(2 * Math.PI * (share - 0.5)) + 1, 2) / 4;
        return resisted((int) (strength * caster.maxLife() * roll / PERCENT), Element.NEUTRAL, id);
    }

    private void giveLife() {
        int left = before(SpellScene.CASTER).life();
        List<Integer> given = new ArrayList<>();
        for (int i = 0; i < targets.size(); i++) {
            given.add(left * roll / PERCENT);
            left -= given.getLast();
        }
        compare("vie du lanceur", left - before(SpellScene.CASTER).life(), lifeChange(SpellScene.CASTER));
        List<Integer> received = targets.stream().map(this::lifeChange)
                .sorted(Comparator.reverseOrder()).toList();
        happened("vie donnée " + given + " aux cibles " + received, given.equals(received));
    }

    // ------------------------------------------------------------------ bonus, malus et retraits

    private void lasts(long id, Bonus bonus, int change) {
        compare(bonus.name() + " de " + name(id), change, value(bonus, id) - normal(bonus, id));
    }

    /** Sa valeur avant le sort. */
    private int normal(Bonus bonus, long id) {
        return valuesBefore.get(id).get(bonus.name());
    }

    private int value(Bonus bonus, long id) {
        return bonus.value().apply(scene.fight, scene.fighter(id));
    }

    /** Le bonus tient pendant toute la durée annoncée, puis s'en va. */
    private void checkEnd(Bonus bonus) {
        Optional<Long> first = targets.stream().findFirst();
        if (first.isEmpty() || effect.duration() < 0 || roll == 0) {
            return;
        }
        long id = first.get();
        int during = value(bonus, id);
        // posé pendant son propre tour, il compte à partir du tour suivant
        int turns = id == SpellScene.CASTER ? effect.duration() : Math.max(1, effect.duration());
        for (int turn = 1; turn <= turns; turn++) {
            scene.playUntilTurnOf(id);
        }
        if (turns > 0) {
            compare(bonus.name() + " de " + name(id) + " au tour " + turns, during, value(bonus, id));
        }
        scene.playUntilTurnOf(id);
        compare(bonus.name() + " de " + name(id) + " après " + turns + " tours", normal(bonus, id), value(bonus, id));
    }

    private void removePoints(boolean actionPoints, boolean steal) {
        Bonus points = BONUSES.get(actionPoints ? 111 : 128);
        int total = 0;
        for (long id : targets) {
            int available = normal(points, id);
            if (id == SpellScene.CASTER && actionPoints) {
                available -= scene.level.actionPoints();
            }
            int lost = Math.min(roll, available);
            if (steal && id == SpellScene.CASTER) {
                continue;
            }
            total += lost;
            lasts(id, points, -lost);
        }
        if (steal) {
            lasts(SpellScene.CASTER, points, total);
        }
        checkEnd(points);
    }

    private void steal(int lossEffect, int gainEffect) {
        int total = 0;
        for (long id : targets) {
            if (id != SpellScene.CASTER) {
                lasts(id, BONUSES.get(lossEffect), -roll);
                total += roll;
            }
        }
        lasts(SpellScene.CASTER, BONUSES.get(gainEffect), total);
        checkEnd(BONUSES.get(lossEffect));
    }

    // ------------------------------------------------------------------ protections

    /** Les armures du Féca ne protègent que de leur élément, d'après leur description au client. */
    private static Set<Element> protectedElements(int spellId) {
        return switch (spellId) {
            case 1 -> Set.of(Element.FIRE);
            case 6 -> Set.of(Element.EARTH, Element.NEUTRAL);
            case 14 -> Set.of(Element.AIR);
            case 18 -> Set.of(Element.WATER);
            default -> Set.of(Element.values());
        };
    }

    /** Réduction : la valeur, plus la moitié de l'intelligence et la moitié de la caractéristique de l'élément en %. */
    private void armor() {
        Set<Element> elements = protectedElements(scene.level.spellId());
        for (long id : targets) {
            FighterStats stats = before(effect.effectId() == 265 ? SpellScene.CASTER : id).stats();
            for (Element element : Element.values()) {
                int characteristic = switch (element) {
                    case NEUTRAL, EARTH -> stats.strength();
                    case FIRE -> stats.intelligence();
                    case WATER -> stats.chance();
                    case AIR -> stats.agility();
                };
                int reduction = elements.contains(element)
                        ? roll * (PERCENT + stats.intelligence() / 2 + characteristic / 2) / PERCENT : 0;
                int life = scene.life(id);
                scene.probe(id, element);
                compare("coup " + element + " reçu par " + name(id),
                        Math.max(0, resisted(SpellScene.PROBE, element, id) - reduction), life - scene.life(id));
            }
        }
    }

    private void reflect() {
        int wisdom = before(SpellScene.CASTER).stats().wisdom();
        for (long id : targets) {
            int attacker = scene.life(SpellScene.ATTACKER);
            scene.probe(id, Element.FIRE);
            compare("dommages renvoyés par " + name(id), roll * (PERCENT + wisdom) / PERCENT,
                    attacker - scene.life(SpellScene.ATTACKER));
        }
    }

    private void reflectSpell() {
        for (long id : targets) {
            int attacker = scene.life(SpellScene.ATTACKER);
            scene.probe(id, Element.FIRE);
            compare("vie de " + name(id), 0, lifeChange(id));
            compare("sort de niveau 1 renvoyé par " + name(id), SpellScene.PROBE,
                    attacker - scene.life(SpellScene.ATTACKER));
        }
    }

    private void sacrifice() {
        for (long id : targets) {
            if (id == SpellScene.CASTER) {
                continue;
            }
            int caster = scene.life(SpellScene.CASTER);
            scene.probe(id, Element.FIRE);
            compare("vie de " + name(id), 0, lifeChange(id));
            compare("coup encaissé à la place de " + name(id), SpellScene.PROBE, caster - scene.life(SpellScene.CASTER));
        }
    }

    private void erosion() {
        for (long id : targets) {
            scene.probe(id, Element.FIRE);
            int lost = resisted(SpellScene.PROBE, Element.FIRE, id);
            compare("vie maximale de " + name(id), -lost * roll / PERCENT,
                    scene.fighter(id).maxLife() - before(id).maxLife());
        }
    }

    /** Châtiments : la vie perdue devient un bonus, jusqu'au maximum. */
    private void receivedDamageBecomesBonus() {
        Bonus bonus = BONUSES.get(effect.param1() == 108 ? 125 : effect.param1());
        for (long id : targets) {
            int normal = value(bonus, id);
            scene.probe(id, Element.FIRE);
            compare(bonus.name() + " de " + name(id) + " après un coup", Math.min(effect.param2(), SpellScene.PROBE),
                    value(bonus, id) - normal);
            scene.probe(id, Element.FIRE);
            compare(bonus.name() + " de " + name(id) + " au plus", effect.param2(), value(bonus, id) - normal);
            for (int turn = 0; turn < effect.param3() + 1; turn++) {
                scene.playUntilTurnOf(id);
            }
            compare(bonus.name() + " de " + name(id) + " après " + effect.param3() + " tours", normal,
                    value(bonus, id));
        }
    }

    private void gamble() {
        for (long id : targets) {
            int life = scene.life(id);
            scene.probe(id, Element.FIRE);
            int hit = resisted(SpellScene.PROBE, Element.FIRE, id);
            compare("vie de " + name(id), scene.random == ScriptedRandom.LOWEST ? -hit * effect.param1()
                    : hit * effect.param2(), scene.life(id) - life);
        }
    }

    private void dodge() {
        for (long id : targets) {
            scene.bringAttackerNextTo(id);
            int cell = cell(id);
            scene.probe(id, Element.FIRE);
            if (effect.param1() >= PERCENT || scene.random == ScriptedRandom.LOWEST) {
                compare("vie de " + name(id), 0, lifeChange(id));
                compare("recul de " + name(id), effect.param2(), scene.distance(cell, cell(id)));
            }
        }
    }

    private void actionPointPoison() {
        FighterStats caster = before(SpellScene.CASTER).stats();
        for (long id : targets) {
            if (id == SpellScene.CASTER) {
                continue;
            }
            scene.playUntilTurnOf(id);
            int life = scene.life(id);
            int spent = 4;
            scene.fight.recordCast(id, spending(spent), cell(id));
            SpellCasting.endTurn(scene.fight, SpellScene.GRID, id, scene.random);
            int lost = spent / effect.param1() * effect.param2();
            if (scene.level.spellId() == PARALYSING_POISON) {
                lost = lost * (PERCENT + caster.intelligence() + caster.damagePercent()) / PERCENT;
            }
            compare("vie de " + name(id) + " après " + spent + " PA dépensés", -lost, scene.life(id) - life);
        }
    }

    private SpellLevel spending(int actionPoints) {
        return new SpellLevel(9_998, 1, 1, actionPoints, scene.level.range(), 0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(), List.of(), Set.of(), Set.of());
    }

    /** « Augmente les dommages du sort » : c'est le lanceur qui en profite, pas celui qu'il frappe. */
    private void boostedSpell() {
        List<Buff> boosts = scene.fight.buffs(SpellScene.CASTER).stream()
                .filter(buff -> buff.effect() instanceof Buff.Effect.SpellBoost).toList();
        happened("lanceur : +" + effect.param3() + " dommages au sort " + effect.param1() + ", une fois",
                boosts.size() == 1 && boosts.getFirst().effect()
                        .equals(new Buff.Effect.SpellBoost(effect.param1(), effect.param3())));
    }

    // ------------------------------------------------------------------ déplacements

    /** Poussé dans l'axe, jusqu'au premier obstacle ; s'il en rencontre un, il perd de la vie. */
    private void pushed(long id) {
        int from = before(id).cellId();
        int origin = from == scene.targetCell ? before(SpellScene.CASTER).cellId() : scene.targetCell;
        if (from == origin) {
            return;
        }
        int moved = scene.distance(from, cell(id));
        int next = scene.along(origin, from, scene.distance(origin, from) + moved + 1);
        boolean blocked = !scene.free(next);
        happened("poussée de " + roll + " cases de " + name(id) + ", parcourues : " + moved,
                moved == roll || moved < roll && blocked && lifeChange(id) < 0);
        if (moved > 0) {
            happened(name(id) + " s'éloigne en ligne droite", scene.distance(origin, cell(id))
                    == scene.distance(origin, from) + moved);
        }
    }

    private void pulled(long id) {
        int caster = before(SpellScene.CASTER).cellId();
        int from = scene.distance(caster, before(id).cellId());
        compare("distance de " + name(id) + " au lanceur", Math.max(1, from - roll), scene.distance(caster, cell(id)));
    }

    private void swapped() {
        for (long id : targets) {
            compare("cellule de " + name(id), before(SpellScene.CASTER).cellId(), cell(id));
            compare("cellule du lanceur", before(id).cellId(), cell(SpellScene.CASTER));
        }
    }

    // ------------------------------------------------------------------ invocations, pièges et glyphes

    private void doubled() {
        Optional<Fighter> copy = scene.fight.fighterAt(scene.targetCell);
        happened("double du lanceur sur la case visée", copy.filter(found -> found.team()
                == before(SpellScene.CASTER).team() && found.life() == before(SpellScene.CASTER).life()
                && scene.fight.isSummon(found.id())).isPresent());
    }

    private void summoned(boolean playing) {
        Optional<Fighter> summon = scene.fight.fighterAt(scene.targetCell);
        happened("monstre " + effect.param1() + " de grade " + effect.param2() + " invoqué sur la case visée",
                summon.filter(found -> scene.fight.summonerOf(found.id()).equals(Optional.of(SpellScene.CASTER)))
                        .isPresent());
        summon.ifPresent(found -> {
            compareTeam(found);
            happened("l'invoqué joue : " + playing, scene.fight.playsTurns(found.id()) == playing);
        });
    }

    private void compareTeam(Fighter summon) {
        happened("l'invoqué est du camp du lanceur", summon.team() == before(SpellScene.CASTER).team());
    }

    /** La zone est posée où il faut, et son sort touche celui qui marche dedans (ou y commence son tour). */
    private void marked(boolean trap) {
        List<Mark> marks = scene.fight.marks();
        if (marks.size() != 1) {
            gaps.add((trap ? "un piège posé" : "un glyphe posé") + " ; obtenu : " + marks.size());
            return;
        }
        Mark mark = marks.getFirst();
        compare("sort de la zone", effect.param1(), mark.spell().spellId());
        compare("niveau du sort de la zone", effect.param2(), mark.spell().grade());
        happened("zone de forme " + effect.area(), mark.cells().stream().allMatch(scene::covers)
                && mark.cells().size() == cellsOf());
        if (trap) {
            scene.enter(SpellScene.ATTACKER, scene.targetCell);
            happened("le piège disparaît une fois déclenché", scene.fight.marks().isEmpty());
        } else {
            scene.enter(SpellScene.ATTACKER, scene.targetCell);
            scene.playUntilTurnOf(SpellScene.ATTACKER);
        }
        List<SpellEffect> direct = mark.spell().effects().stream().filter(found -> found.duration() == 0
                && found.effectId() >= 96 && found.effectId() <= 100).toList();
        int expected = direct.stream().mapToInt(found -> -zoneDamage(found)).sum();
        if (!direct.isEmpty()) {
            compare("vie perdue dans la zone", expected, lifeChange(SpellScene.ATTACKER));
        } else {
            happened("la zone agit sur celui qui y entre", !scene.fight.buffs(SpellScene.ATTACKER).isEmpty()
                    || cell(SpellScene.ATTACKER) != scene.targetCell || mark.spell().effects().stream()
                    .allMatch(found -> found.effectId() == 5));
        }
    }

    private int cellsOf() {
        int size = effect.area().size();
        return effect.area().shape() == 'C' ? 2 * size * (size + 1) + 1 : 1;
    }

    private int zoneDamage(SpellEffect hit) {
        FighterStats caster = before(SpellScene.CASTER).stats();
        int characteristic = switch (element(hit.effectId())) {
            case NEUTRAL, EARTH -> caster.strength();
            case FIRE -> caster.intelligence();
            case WATER -> caster.chance();
            case AIR -> caster.agility();
        };
        return scene.random.roll(hit.param1(), hit.param2()) * (PERCENT + characteristic + caster.damagePercent())
                / PERCENT + caster.damage();
    }

    // ------------------------------------------------------------------ outils

    private static Element element(int effectId) {
        return switch (effectId) {
            case 96 -> Element.WATER;
            case 97 -> Element.EARTH;
            case 98 -> Element.AIR;
            case 99 -> Element.FIRE;
            case 100 -> Element.NEUTRAL;
            default -> throw new IllegalArgumentException("Not a damage effect: " + effectId);
        };
    }

    private Fighter before(long id) {
        return before.get(id);
    }

    private int lifeChange(long id) {
        return scene.life(id) - before(id).life();
    }

    private int cell(long id) {
        return scene.fighter(id).cellId();
    }

    private boolean enemy(long id) {
        return scene.fighter(id).team() != before(SpellScene.CASTER).team();
    }

    private boolean hasBuff(long id, Class<? extends Buff.Effect> type) {
        return scene.fight.buffs(id).stream().anyMatch(buff -> type.isInstance(buff.effect()));
    }

    private static String name(long id) {
        if (id == SpellScene.CASTER) {
            return "lanceur";
        }
        if (id == SpellScene.ALLY) {
            return "allié";
        }
        if (id == SpellScene.SUMMON) {
            return "invocation";
        }
        if (id == SpellScene.ENEMY) {
            return "ennemi";
        }
        return id == SpellScene.NEIGHBOUR ? "ennemi voisin" : "attaquant";
    }

    private void compare(String what, int expected, int got) {
        if (expected != got) {
            gaps.add(what + " : attendu " + expected + ", obtenu " + got);
        }
    }

    private void happened(String what, boolean done) {
        if (!done) {
            gaps.add(what + " ; obtenu : non");
        }
    }
}
