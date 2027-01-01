package fr.emu129.application.service.fight;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightFormulas;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.Weapon;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.PathStep;

/** Ce que fait un joueur pendant son tour : se déplacer, lancer un sort, frapper. */
final class FighterActions {

    private static final int PERCENT = 100;

    private final RunningFights fights;
    private final FightTurns turns;
    private final ChallengeReferee referee;
    private final SpellShows casts;
    private final CombatDataRepository combatData;
    private final RandomGenerator random;

    FighterActions(RunningFights fights, FightTurns turns, ChallengeReferee referee, SpellShows casts,
                   CombatDataRepository combatData, RandomGenerator random) {
        this.fights = Objects.requireNonNull(fights, "fights");
        this.turns = Objects.requireNonNull(turns, "turns");
        this.referee = Objects.requireNonNull(referee, "referee");
        this.casts = Objects.requireNonNull(casts, "casts");
        this.combatData = Objects.requireNonNull(combatData, "combatData");
        this.random = Objects.requireNonNull(random, "random");
    }

    boolean move(CharacterId characterId, List<PathStep> path) {
        boolean[] moved = new boolean[1];
        fights.withFight(characterId, running -> {
            Fight fight = running.fight();
            Optional<Fighter> fighter = fight.fighter(characterId.value());
            if (fighter.isEmpty() || fight.state() != Fight.State.ACTIVE || running.settling()) {
                return;
            }
            Optional<MovementPath> validated = MovementPath.validate(running.layout(), fighter.get().cellId(), path);
            if (validated.isEmpty() || !fight.isTurnOf(characterId.value()) || fight.moving()
                    || fight.remainingMovementPoints() == 0) {
                return;
            }
            if (tackled(running, fighter.get())) {
                moved[0] = true;
                return;
            }
            MovementPath stopped = fight.stopAtTrap(
                    fight.stopAtContact(characterId.value(), validated.get(), running.layout()), running.layout());
            OptionalInt cost = fight.move(characterId.value(), stopped, running.layout());
            if (cost.isPresent()) {
                moved[0] = true;
                turns.walks(running, cost.getAsInt());
                fights.notifyPlayers(running, new FightNotification.FighterMoving(characterId.value(), stopped));
            }
        });
        return moved[0];
    }

    /** Au contact d'ennemis, il faut d'abord leur échapper : sinon, plus de PM pour ce tour. */
    private boolean tackled(RunningFight running, Fighter fighter) {
        List<Fighter> enemies = running.fight().tacklers(fighter.id(), running.grid());
        if (enemies.isEmpty()) {
            return false;
        }
        int escape = FightFormulas.escapeChance(fighter.stats().agility(),
                enemies.stream().map(enemy -> enemy.stats().agility()).toList());
        if (random.nextInt(PERCENT) < escape) {
            return false;
        }
        int lost = running.fight().tackle(fighter.id());
        fights.notifyPlayers(running, new FightNotification.FighterTackled(fighter.id(), lost));
        return true;
    }

    boolean castSpell(CharacterId characterId, int spellId, int cellId) {
        boolean[] cast = new boolean[1];
        fights.withFight(characterId, running -> {
            Fight fight = running.fight();
            if (fight.state() != Fight.State.ACTIVE || running.settling()) {
                return;
            }
            SpellCasting.Outcome outcome = SpellCasting.cast(fight, running.grid(), characterId.value(), spellId,
                    cellId, random);
            if (outcome instanceof SpellCasting.Outcome.Cast done) {
                cast[0] = true;
                casts.show(running, characterId.value(), spellId, cellId, done);
                turns.afterAction(running, characterId.value(), done.endsTurn(),
                        FightTurns.castTime(done.events()));
            }
        });
        return cast[0];
    }

    boolean attackWithWeapon(CharacterId characterId, int cellId) {
        boolean[] attacked = new boolean[1];
        fights.withFight(characterId, running -> {
            Fight fight = running.fight();
            if (fight.state() != Fight.State.ACTIVE || running.settling()) {
                return;
            }
            Optional<SpellLevel> bareHands = combatData.findSpell(Weapon.SPELL_ID).flatMap(spell -> spell.level(1));
            if (bareHands.isEmpty()) {
                return;
            }
            SpellCasting.Outcome outcome = SpellCasting.closeCombat(fight, running.grid(), characterId.value(),
                    bareHands.get(), cellId, random);
            if (outcome instanceof SpellCasting.Outcome.Cast done) {
                attacked[0] = true;
                casts.show(running, characterId.value(), Weapon.SPELL_ID, cellId, done);
                turns.afterAction(running, characterId.value(), done.endsTurn(),
                        FightTurns.castTime(done.events()));
            }
        });
        return attacked[0];
    }

    void finishMove(CharacterId characterId) {
        fights.withFight(characterId, running -> running.fight().finishMove(characterId.value()).ifPresent(cost -> {
            turns.arrived(running);
            fights.notifyPlayers(running, new FightNotification.FighterMoved(characterId.value(), cost));
            SpellCasting.enterCell(running.fight(), running.grid(), characterId.value(), random).ifPresent(trap -> {
                fights.notifyPlayers(running, new FightNotification.TrapTriggered(trap));
                referee.watch(running, challenges ->
                        challenges.effectsApplied(running.fight(), characterId.value(), trap.events()));
                turns.afterAction(running, characterId.value(), false, FightTurns.castTime(trap.events()));
            });
            List<SpellCasting.Event> given = SpellCasting.enterAuras(running.fight(), running.grid(),
                    characterId.value(), random);
            if (!given.isEmpty()) {
                fights.notifyPlayers(running, new FightNotification.LastingEffectsTriggered(characterId.value(), given));
            }
        }));
    }
}
