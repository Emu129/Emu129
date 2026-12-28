package fr.emu129.application.service.fight;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;

/** Les épées des combats en placement, que voient les joueurs de la carte. */
final class FightFlags {

    private final PresenceRegistry presence;
    private final RunningFights fights;
    private final HonourSpoils honour;
    private final TeamOptions teamOptions;
    private final FightSpectators spectators;

    FightFlags(PresenceRegistry presence, RunningFights fights, HonourSpoils honour, TeamOptions teamOptions,
               FightSpectators spectators) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.fights = Objects.requireNonNull(fights, "fights");
        this.honour = Objects.requireNonNull(honour, "honour");
        this.teamOptions = Objects.requireNonNull(teamOptions, "teamOptions");
        this.spectators = Objects.requireNonNull(spectators, "spectators");
    }

    int showFightsOnMap(CharacterId characterId) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return 0;
        }
        List<RunningFight> onMap = fights.running()
                .filter(running -> running.fight().mapId() == player.get().mapId())
                .toList();
        int count = 0;
        for (RunningFight running : onMap) {
            synchronized (running) {
                if (running.active()) {
                    count++;
                    if (running.flagsShown()) {
                        player.get().connection().notify(flagsOf(running));
                        teamOptions.show(running, player.get());
                        if (running.closedToSpectators()) {
                            spectators.showClosure(running, player.get());
                        }
                    }
                }
            }
        }
        return count;
    }

    GameNotification flagsOf(RunningFight running) {
        Fight fight = running.fight();
        List<FightFlagNotification.FightFlag> flags = new ArrayList<>();
        for (FightTeam team : List.of(FightTeam.CHALLENGERS, FightTeam.DEFENDERS)) {
            List<Fighter> members = fight.fighters().stream()
                    .filter(fighter -> fighter.team() == team && !fight.isSummon(fighter.id())).toList();
            flags.add(new FightFlagNotification.FightFlag(running.leaderOf(team), running.flagCellOf(team),
                    team == FightTeam.DEFENDERS && fight.type() == FightType.PVM,
                    fight.type() == FightType.AGGRESSION
                            || fight.type() == FightType.PRISM && team == FightTeam.CHALLENGERS
                            ? Optional.of(honour.alignmentOf(new CharacterId(running.leaderOf(team))))
                            : Optional.empty(),
                    members));
        }
        return new FightFlagNotification.FightFlagShown(fight.id(), fight.type(), flags);
    }

    void removeFlags(RunningFight running) {
        if (running.flagsShown()) {
            running.removeFlags();
            fights.notifyMap(running, new FightFlagNotification.FightFlagRemoved(running.fight().id()));
        }
    }
}
