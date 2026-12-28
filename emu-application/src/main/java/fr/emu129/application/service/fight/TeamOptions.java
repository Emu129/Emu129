package fr.emu129.application.service.fight;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiPredicate;

import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.TeamOption;
import fr.emu129.domain.fight.challenge.Challenge;
import fr.emu129.domain.fight.challenge.FightChallenges;

/**
 * Les boutons d'un combat : fermer son équipe, la réserver à son groupe, appeler à l'aide, montrer une case.
 *
 * <p>Toutes ces méthodes s'appellent avec le verrou du combat.
 */
final class TeamOptions {

    private final PresenceRegistry presence;
    private volatile BiPredicate<CharacterId, CharacterId> sameParty = (leader, newcomer) -> false;

    TeamOptions(PresenceRegistry presence) {
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    void recognizePartiesWith(BiPredicate<CharacterId, CharacterId> parties) {
        sameParty = Objects.requireNonNull(parties, "parties");
    }

    /** Pendant le placement, le meneur d'une équipe change une option ; sans effet pour les autres joueurs. */
    void toggle(RunningFight running, CharacterId characterId, TeamOption option) {
        if (running.fight().state() != Fight.State.PLACEMENT) {
            return;
        }
        running.fight().fighter(characterId.value()).map(Fighter::team)
                .filter(team -> running.leaderOf(team) == characterId.value())
                .ifPresent(team -> {
                    boolean enabled = running.toggleOption(team, option);
                    notifyTeam(running, team, new FightNotification.TeamOptionChanged(option, enabled));
                    if (running.flagsShown()) {
                        GameNotification flag = new FightFlagNotification.FlagOptionChanged(characterId.value(), option,
                                enabled);
                        presence.playersOn(running.map().id()).stream().filter(other -> !other.fighting())
                                .forEach(other -> other.connection().notify(flag));
                    }
                });
    }

    /** Les options en vigueur, pour un joueur qui découvre les épées. */
    void show(RunningFight running, OnlinePlayer player) {
        for (FightTeam team : List.of(FightTeam.CHALLENGERS, FightTeam.DEFENDERS)) {
            running.optionsOf(team).forEach(option -> player.connection().notify(
                    new FightFlagNotification.FlagOptionChanged(running.leaderOf(team), option, true)));
        }
    }

    boolean accepts(RunningFight running, FightTeam team, CharacterId newcomer) {
        if (running.optionsOf(team).contains(TeamOption.CLOSED)) {
            return false;
        }
        return !running.optionsOf(team).contains(TeamOption.PARTY_ONLY)
                || sameParty.test(new CharacterId(running.leaderOf(team)), newcomer);
    }

    /** Le joueur plante un drapeau sur une case ; son équipe le voit. */
    void showCell(RunningFight running, CharacterId characterId, int cellId) {
        if (cellId < 0 || cellId >= running.layout().cellCount()) {
            return;
        }
        running.fight().fighter(characterId.value()).ifPresent(fighter -> notifyTeam(running, fighter.team(),
                new FightNotification.CellPointed(characterId.value(), cellId)));
    }

    /** Remontre à ce joueur la cible d'un challenge en cours. */
    void showChallengeTarget(RunningFight running, CharacterId characterId, int challengeNumber) {
        for (Optional<FightChallenges> drawn : List.of(running.challenges(), running.trials())) {
            drawn.stream().flatMap(challenges -> challenges.challenges().stream()
                            .filter(challenge -> challenges.numberOf(challenge.type()) == challengeNumber))
                    .filter(challenge -> challenge.status() == Challenge.Status.RUNNING
                            && challenge.target().isPresent())
                    .flatMap(challenge -> running.fight().fighter(challenge.target().getAsLong()).stream())
                    .findFirst()
                    .ifPresent(target -> presence.find(characterId).ifPresent(player -> player.connection().notify(
                            new FightNotification.ChallengeTargetShown(target.id(), target.cellId()))));
        }
    }

    private void notifyTeam(RunningFight running, FightTeam team, GameNotification notification) {
        for (Fighter fighter : running.fight().fighters()) {
            if (fighter.isPlayer() && fighter.team() == team && !running.departed(fighter.id())) {
                presence.find(new CharacterId(fighter.id()))
                        .ifPresent(player -> player.connection().notify(notification));
            }
        }
    }
}
