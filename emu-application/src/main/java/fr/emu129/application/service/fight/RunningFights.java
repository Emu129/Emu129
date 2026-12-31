package fr.emu129.application.service.fight;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Stream;

import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fighter;

/** Les combats en cours : qui se bat dans lequel, et qui en voit les nouvelles. */
final class RunningFights {

    private final PresenceRegistry presence;
    private final FightSpectators spectators;
    private final Map<CharacterId, RunningFight> byCharacter;
    private volatile FightFailures failures = (players, step, failure) -> { };

    RunningFights(PresenceRegistry presence, FightSpectators spectators,
                  Map<CharacterId, RunningFight> byCharacter) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.spectators = Objects.requireNonNull(spectators, "spectators");
        this.byCharacter = Objects.requireNonNull(byCharacter, "byCharacter");
    }

    void watchFailuresWith(FightFailures watcher) {
        failures = Objects.requireNonNull(watcher, "watcher");
    }

    /** Joue une étape de ce combat ; une erreur est notée, signalée, et n'empêche pas la suite. */
    boolean attempt(RunningFight running, String step, Runnable action) {
        return FightSteps.attempt(step, action, failure -> failures.failed(running.fight().fighters().stream()
                .filter(fighter -> fighter.isPlayer() && !running.fight().isSummon(fighter.id()))
                .map(fighter -> new CharacterId(fighter.id())).toList(), step, failure));
    }

    boolean engaged(CharacterId characterId) {
        return byCharacter.containsKey(characterId);
    }

    void enter(CharacterId characterId, RunningFight running) {
        byCharacter.put(characterId, running);
    }

    void leave(CharacterId characterId, RunningFight running) {
        byCharacter.remove(characterId, running);
    }

    Stream<RunningFight> running() {
        return byCharacter.values().stream().distinct();
    }

    void withFight(CharacterId characterId, Consumer<RunningFight> action) {
        RunningFight running = byCharacter.get(characterId);
        if (running == null) {
            return;
        }
        synchronized (running) {
            if (running.active()) {
                action.accept(running);
            }
        }
    }

    void notifyPlayers(RunningFight running, GameNotification notification) {
        for (Fighter fighter : running.fight().fighters()) {
            if (fighter.isPlayer() && !running.departed(fighter.id())) {
                presence.find(new CharacterId(fighter.id()))
                        .ifPresent(player -> player.connection().notify(notification));
            }
        }
        spectators.notifySpectators(running, notification);
    }

    /** Les joueurs de la carte qui ne sont pas en combat. */
    void notifyMap(RunningFight running, GameNotification notification) {
        presence.playersOn(running.map().id()).stream().filter(other -> !other.fighting())
                .forEach(other -> other.connection().notify(notification));
    }

    /**
     * Les joueurs de l'équipe de ce joueur, lui compris, ou les autres spectateurs s'il regarde un combat ; vide s'il
     * n'est dans aucun combat.
     */
    List<CharacterId> teammatesOf(CharacterId characterId) {
        List<CharacterId> teammates = new ArrayList<>(spectators.companionsOf(characterId));
        withFight(characterId, running -> running.fight().fighter(characterId.value()).ifPresent(self ->
                running.fight().fighters().stream()
                        .filter(fighter -> fighter.isPlayer() && fighter.team() == self.team()
                                && !running.departed(fighter.id()))
                        .forEach(fighter -> teammates.add(new CharacterId(fighter.id())))));
        return teammates;
    }

    static String nameOf(Fighter fighter) {
        return fighter.combatant() instanceof Combatant.Player player ? player.character().name().value()
                : String.valueOf(fighter.id());
    }
}
