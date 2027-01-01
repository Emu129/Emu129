package fr.emu129.application.service.fight;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.domain.ai.MonsterAi;
import fr.emu129.domain.ai.core.AiStep;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.Mark;
import fr.emu129.domain.fight.MonsterScript;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.spell.SpellLevel;

/** Le déroulement d'un combat : placement, début, tours et minuteurs, monstres compris. */
final class FightTurns {

    /** Temps laissé au client pour montrer un sort de monstre. */
    static final Duration MONSTER_CAST_TIME = Duration.ofMillis(1500);
    /** Temps laissé au client pour montrer un pas de monstre. */
    static final Duration MONSTER_STEP_TIME = Duration.ofMillis(300);
    /** Tours qu'un joueur déconnecté peut manquer avant d'être compté hors de combat. */
    static final int MAX_MISSED_TURNS = 20;

    private final RunningFights fights;
    private final FightFlags flags;
    private final ChallengeReferee referee;
    private final SpellShows casts;
    private final FightEnding ending;
    private final FightScheduler scheduler;
    private final RandomGenerator random;
    /** Sorts passifs d'un combattant. */
    private final Function<Fighter, List<SpellLevel>> passives;
    private final MonsterAi monsterAi = new MonsterAi();
    private IntFunction<Optional<MonsterScript>> scripts = monsterId -> Optional.empty();

    FightTurns(RunningFights fights, FightFlags flags, ChallengeReferee referee, SpellShows casts,
               FightEnding ending, FightScheduler scheduler, RandomGenerator random,
               Function<Fighter, List<SpellLevel>> passives) {
        this.passives = Objects.requireNonNull(passives, "passives");
        this.fights = Objects.requireNonNull(fights, "fights");
        this.flags = Objects.requireNonNull(flags, "flags");
        this.referee = Objects.requireNonNull(referee, "referee");
        this.casts = Objects.requireNonNull(casts, "casts");
        this.ending = Objects.requireNonNull(ending, "ending");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** @param byMonster ce que fait un monstre de ce modèle, s'il ne joue pas comme les autres */
    void scriptMonstersWith(IntFunction<Optional<MonsterScript>> byMonster) {
        scripts = Objects.requireNonNull(byMonster, "byMonster");
    }

    void changePlace(CharacterId characterId, int cellId) {
        fights.withFight(characterId, running -> {
            if (running.fight().changePlace(characterId.value(), cellId)) {
                fights.notifyPlayers(running, new FightNotification.FighterPlaced(characterId.value(), cellId));
            }
        });
    }

    void setReady(CharacterId characterId, boolean ready) {
        fights.withFight(characterId, running -> {
            Fight fight = running.fight();
            if (fight.setReady(characterId.value(), ready)) {
                fights.notifyPlayers(running, new FightNotification.FighterReadinessChanged(characterId.value(), ready));
                beginIfReady(running);
            }
        });
    }

    void beginIfReady(RunningFight running) {
        if (running.fight().everyPlayerReady() && !running.recruiting()) {
            beginFight(running);
        }
    }

    void beginFight(RunningFight running) {
        Fight fight = running.fight();
        fight.start();
        flags.removeFlags(running);
        fights.notifyPlayers(running, new FightNotification.FightStarted(fight.fighters(), fight.order()));
        givePassives(running);
        if (fight.type() == FightType.PVM) {
            referee.draw(running);
        }
        beginTurn(running);
    }

    /** Les sorts passifs agissent d'eux-mêmes au début du combat. */
    private void givePassives(RunningFight running) {
        Fight fight = running.fight();
        for (Fighter fighter : fight.fighters()) {
            fights.attempt(running, "passives of fighter " + fighter.id(), () -> {
                List<SpellCasting.Event> given = SpellCasting.applyPassives(fight, running.grid(), fighter.id(),
                        passives.apply(fighter), random);
                if (!given.isEmpty()) {
                    fights.notifyPlayers(running, new FightNotification.LastingEffectsTriggered(fighter.id(), given));
                }
            });
        }
    }

    private void beginTurn(RunningFight running) {
        Fight fight = running.fight();
        Optional<Fighter> next = fight.beginNextTurn();
        if (next.isEmpty()) {
            return;
        }
        int turn = fight.turnCount();
        if (!fights.attempt(running, "turn of fighter " + next.get().id(), () -> playTurn(running, next.get(), turn))) {
            // Le combat ne doit pas rester figé : ce tour est écourté et la main passe au suivant.
            endTurnAfter(FightService.MONSTER_TURN_TIME, running, turn);
        }
    }

    private void playTurn(RunningFight running, Fighter fighter, int turn) {
        Fight fight = running.fight();
        showEndedBuffs(running);
        fights.notifyPlayers(running,
                new FightNotification.TurnStarted(fighter.id(), (int) FightService.TURN_TIME.toMillis(), fight.round()));
        referee.watch(running, challenges ->
                challenges.turnStarted(fight, fighter.id()));
        List<Mark> expired = fight.takeExpiredMarks();
        if (!expired.isEmpty()) {
            fights.notifyPlayers(running, new FightNotification.MarksRemoved(expired));
        }
        List<SpellCasting.Event> lasting = SpellCasting.startTurn(fight, running.grid(), fighter.id(), random);
        if (!lasting.isEmpty()) {
            fights.notifyPlayers(running, new FightNotification.LastingEffectsTriggered(fighter.id(), lasting));
            referee.watch(running, challenges ->
                    challenges.effectsApplied(fight, fighter.id(), lasting));
            afterAction(running, fighter.id(), false);
            if (!running.active() || fight.turnCount() != turn) {
                return;
            }
        }
        if (running.disconnected(fighter.id())) {
            int turnsLeft = MAX_MISSED_TURNS - running.missTurn(fighter.id());
            if (turnsLeft < 0) {
                fight.kill(fighter.id());
                fight.forbidRevival(fighter.id());
                fights.notifyPlayers(running, new FightNotification.FighterAbandoned(fighter.id(),
                        RunningFights.nameOf(fighter)));
                afterAction(running, fighter.id(), false);
            } else {
                if (turnsLeft > 0) {
                    fights.notifyPlayers(running, new FightNotification.FighterStillAway(
                            RunningFights.nameOf(fighter), turnsLeft));
                }
                endTurn(running);
            }
            return;
        }
        if (fight.takeSkippedTurn(fighter.id()) || !fight.playsTurns(fighter.id())) {
            endTurn(running);
            return;
        }
        Duration wait = FightService.TURN_TIME;
        if (!fighter.isPlayer() || fight.isSummon(fighter.id()) || new CharacterId(fighter.id()).isBot()) {
            wait = playMonster(running, fighter);
            if (!running.active() || fight.turnCount() != turn) {
                return;
            }
        }
        endTurnAfter(wait, running, turn);
    }

    /** Passe la main au bout de ce temps, si ce tour est toujours en cours. */
    private void endTurnAfter(Duration wait, RunningFight running, int turn) {
        scheduler.schedule(wait, () -> {
            synchronized (running) {
                if (running.active() && running.fight().turnCount() == turn) {
                    endTurn(running);
                }
            }
        });
    }

    /**
     * Le monstre, l'invocation ou le bot joue tout son tour d'un coup ; les joueurs voient ses actions dans l'ordre.
     *
     * @return le temps à laisser avant de passer la main
     */
    private Duration playMonster(RunningFight running, Fighter monster) {
        Fight fight = running.fight();
        Duration wait = FightService.MONSTER_TURN_TIME;
        Optional<MonsterScript> script = monster.combatant() instanceof Combatant.Monster own
                ? scripts.apply(own.monster().id()) : Optional.empty();
        if (script.isPresent()) {
            List<SpellCasting.Event> played = script.get().play(fight, running.grid(), monster.id(), random);
            if (!played.isEmpty() || !script.get().thenFights()) {
                fights.notifyPlayers(running, new FightNotification.LastingEffectsTriggered(monster.id(), played));
                wait = wait.plus(MONSTER_CAST_TIME);
            }
            if (!script.get().thenFights()) {
                afterAction(running, monster.id(), false);
                return wait;
            }
        }
        for (AiStep action : monsterAi.playTurn(fight, running.grid(), monster.id(), random,
                referee.disciplineOf(running, monster.id())).steps()) {
            switch (action) {
                case AiStep.Move move -> {
                    fights.notifyPlayers(running, new FightNotification.FighterMoving(monster.id(), move.path()));
                    fights.notifyPlayers(running, new FightNotification.FighterMoved(monster.id(), move.cost()));
                    wait = wait.plus(MONSTER_STEP_TIME.multipliedBy(move.cost()));
                }
                case AiStep.Cast cast -> {
                    SpellCasting.Outcome.Cast done = cast.outcome();
                    casts.show(running, monster.id(), cast.spellId(), done.targetCell(), done);
                    wait = wait.plus(MONSTER_CAST_TIME);
                }
                case AiStep.Tackled tackled -> fights.notifyPlayers(running,
                        new FightNotification.FighterTackled(monster.id(), tackled.lostMovementPoints()));
                case AiStep.Trap trap -> {
                    fights.notifyPlayers(running, new FightNotification.TrapTriggered(trap.triggered()));
                    referee.watch(running, challenges ->
                            challenges.effectsApplied(fight, monster.id(), trap.triggered().events()));
                    wait = wait.plus(MONSTER_CAST_TIME);
                }
            }
        }
        afterAction(running, monster.id(), false);
        return wait;
    }

    void endTurn(RunningFight running) {
        running.fight().current().ifPresent(fighter ->
                fights.attempt(running, "end of turn of fighter " + fighter.id(), () -> closeTurn(running, fighter)));
        if (running.active()) {
            beginTurn(running);
        }
    }

    /** Fin du tour d'un combattant : challenges et effets de fin de tour, qui peuvent terminer le combat. */
    private void closeTurn(RunningFight running, Fighter fighter) {
        Fight fight = running.fight();
        // Tour passé en pleine marche : sans cette fin d'action, le client du marcheur croit qu'il marche toujours et
        // refuse tous ses sorts au tour suivant.
        fight.finishMove(fighter.id()).ifPresent(cost ->
                fights.notifyPlayers(running, new FightNotification.FighterMoved(fighter.id(), cost)));
        referee.watch(running, challenges ->
                challenges.turnEnded(fight, running.grid(), fighter.id()));
        List<SpellCasting.Event> lasting = SpellCasting.endTurn(fight, running.grid(), fighter.id(), random);
        if (!lasting.isEmpty()) {
            fights.notifyPlayers(running, new FightNotification.LastingEffectsTriggered(fighter.id(), lasting));
            referee.watch(running, challenges ->
                    challenges.effectsApplied(fight, fighter.id(), lasting));
            showEndedBuffs(running);
            Optional<FightTeam> winner = fight.winner();
            if (winner.isPresent()) {
                ending.finishWith(running, winner.get());
                return;
            }
        }
        fights.notifyPlayers(running, new FightNotification.TurnEnded(fighter.id(), fight.fighters()));
    }

    /** Après un sort : le combat peut être fini, ou le tour du lanceur (tombé, ou échec critique). */
    void afterAction(RunningFight running, long actorId, boolean endsTurn) {
        Fight fight = running.fight();
        showEndedBuffs(running);
        Optional<FightTeam> winner = fight.winner();
        if (winner.isPresent()) {
            ending.finishWith(running, winner.get());
            return;
        }
        if (fight.fighter(actorId).map(Fighter::dead).orElse(true)) {
            // Tombé pendant son propre tour : son tour s'arrête là.
            fights.notifyPlayers(running, new FightNotification.TurnEnded(actorId, fight.fighters()));
            beginTurn(running);
        } else if (endsTurn) {
            endTurn(running);
        }
    }

    /** Les effets partis (fin de durée, mort de leur lanceur) se retirent de l'écran des joueurs. */
    private void showEndedBuffs(RunningFight running) {
        List<Fight.EndedBuff> ended = running.fight().takeEndedBuffs();
        if (!ended.isEmpty()) {
            fights.notifyPlayers(running, new FightNotification.BuffsEnded(ended));
        }
    }

    void passTurn(CharacterId characterId) {
        fights.withFight(characterId, running -> {
            Fight fight = running.fight();
            if (fight.isTurnOf(characterId.value())) {
                endTurn(running);
            }
        });
    }
}
