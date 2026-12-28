package fr.emu129.application.service.fight;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.PlayerConnection;
import fr.emu129.domain.fight.Buff;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.challenge.Challenge;
import fr.emu129.domain.fight.challenge.FightChallenges;

/** Montre un combat tel qu'il est maintenant à un joueur qui y revient ou qui commence à le regarder. */
final class FightReplay {

    private FightReplay() {
    }

    static void show(RunningFight running, PlayerConnection connection) {
        Fight fight = running.fight();
        connection.notify(new FightNotification.FightersShown(fight.fighters()));
        if (fight.state() != Fight.State.ACTIVE) {
            return;
        }
        // Le combat a déjà commencé, et quelqu'un joue.
        connection.notify(new FightNotification.FightStarted(fight.fighters(), fight.order()));
        Map<Long, List<Buff>> buffs = new LinkedHashMap<>();
        // L'état « Chevauchant » est déjà remontré avec le début du combat
        fight.fighters().stream().filter(Fighter::alive).forEach(fighter -> {
            List<Buff> shown = fight.buffs(fighter.id()).stream()
                    .filter(buff -> !Fight.isRidingState(buff)).toList();
            if (!shown.isEmpty()) {
                buffs.put(fighter.id(), shown);
            }
        });
        if (!buffs.isEmpty()) {
            connection.notify(new FightNotification.BuffsShown(buffs));
        }
        if (!fight.marks().isEmpty()) {
            connection.notify(new FightNotification.MarksShown(fight.marks()));
        }
        running.challenges().ifPresent(challenges -> challenges.challenges().forEach(challenge -> {
            connection.notify(new FightNotification.ChallengeShown(challenge));
            showOutcome(challenges, challenge, connection);
        }));
        running.trials().ifPresent(trials -> trials.challenges().forEach(trial -> {
            int number = trials.numberOf(trial.type());
            connection.notify(new FightNotification.TrialShown(number, trial.target(),
                    running.achievementOf(number)));
            showOutcome(trials, trial, connection);
        }));
        fight.current().ifPresent(current -> connection.notify(new FightNotification.TurnStarted(current.id(),
                (int) FightService.TURN_TIME.toMillis(), fight.round())));
    }

    private static void showOutcome(FightChallenges challenges, Challenge challenge, PlayerConnection connection) {
        if (challenge.status() != Challenge.Status.RUNNING) {
            connection.notify(new FightNotification.ChallengeResolved(challenges.numberOf(challenge.type()),
                    challenge.status() == Challenge.Status.SUCCEEDED));
        }
    }
}
