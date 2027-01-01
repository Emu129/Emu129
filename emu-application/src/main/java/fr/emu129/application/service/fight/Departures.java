package fr.emu129.application.service.fight;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.world.MapPosition;

/** Les joueurs qui quittent un combat, par choix ou par déconnexion, et ceux qui y reviennent. */
final class Departures {

    private final PresenceRegistry presence;
    private final RunningFights fights;
    private final FightSpectators spectators;
    private final FightTurns turns;
    private final FightEnding ending;
    private final FightLosses losses;
    private final MapReturn mapReturn;
    private final FightSpoils spoils;
    private final HonourSpoils honour;
    private final PrismSieges prismSieges;

    Departures(PresenceRegistry presence, RunningFights fights, FightSpectators spectators, FightTurns turns,
               FightEnding ending, FightLosses losses, MapReturn mapReturn, FightSpoils spoils, HonourSpoils honour,
               PrismSieges prismSieges) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.fights = Objects.requireNonNull(fights, "fights");
        this.spectators = Objects.requireNonNull(spectators, "spectators");
        this.turns = Objects.requireNonNull(turns, "turns");
        this.ending = Objects.requireNonNull(ending, "ending");
        this.losses = Objects.requireNonNull(losses, "losses");
        this.mapReturn = Objects.requireNonNull(mapReturn, "mapReturn");
        this.spoils = Objects.requireNonNull(spoils, "spoils");
        this.honour = Objects.requireNonNull(honour, "honour");
        this.prismSieges = Objects.requireNonNull(prismSieges, "prismSieges");
    }

    void disconnect(CharacterId characterId) {
        fights.withFight(characterId, running -> {
            if (turns.concludeNow(running)) {
                return;
            }
            Fight fight = running.fight();
            if (fight.state() != Fight.State.ACTIVE) {
                if (fight.type() == FightType.PVM && otherPlayers(running, characterId.value()) > 0) {
                    leavePlacement(running, characterId);
                } else if (canLoseAlone(fight)) {
                    quitTeam(running, characterId);
                } else {
                    ending.close(running, Optional.empty());
                }
                return;
            }
            running.disconnect(characterId.value());
            fights.notifyPlayers(running, new FightNotification.FighterDisconnected(characterId.value(),
                    RunningFights.nameOf(fight.fighter(characterId.value()).orElseThrow()), FightTurns.MAX_MISSED_TURNS));
            if (fight.isTurnOf(characterId.value())) {
                turns.handOver(running);
            }
        });
    }

    boolean rejoin(CharacterId characterId) {
        boolean[] rejoined = new boolean[1];
        fights.withFight(characterId, running -> {
            Optional<OnlinePlayer> player = presence.find(characterId);
            if (player.isEmpty() || !running.reconnect(characterId.value())) {
                return;
            }
            rejoined[0] = true;
            presence.place(player.get().inFight(true));
            GameNotification gone = new MapNotification.PlayerDisappeared(characterId);
            presence.playersOn(running.map().id()).stream()
                    .filter(other -> !other.character().id().equals(characterId))
                    .forEach(other -> other.connection().notify(gone));
            Fighter fighter = running.fight().fighter(characterId.value()).orElseThrow();
            player.get().connection().notify(new FightNotification.FightJoined(fighter.team(),
                    running.fight().places(), 0, running.fight().type()));
            RoleSpells.show(fighter, player.get());
            fights.notifyPlayers(running, new FightNotification.FighterBack(RunningFights.nameOf(fighter)));
        });
        return rejoined[0];
    }

    void flee(CharacterId characterId) {
        spectators.leave(characterId);
        fights.withFight(characterId, running -> {
            if (turns.concludeNow(running)) {
                return;
            }
            Fight fight = running.fight();
            if (canLoseAlone(fight)) {
                quitTeam(running, characterId);
                return;
            }
            if (fight.type() != FightType.PVM) {
                // En défi, fuir (même pendant le placement), c'est perdre : l'autre équipe gagne.
                fight.kill(characterId.value());
                fight.forbidRevival(characterId.value());
                Optional<FightTeam> winner = fight.winner();
                if (winner.isPresent()) {
                    ending.finishWith(running, winner.get());
                } else if (fight.state() == Fight.State.ACTIVE) {
                    turns.afterAction(running, characterId.value(), false, FightTurns.DEATH_TIME);
                }
                return;
            }
            if (otherPlayers(running, characterId.value()) > 0) {
                // Des coéquipiers restent : seul celui qui fuit s'en va, le combat continue sans lui.
                if (fight.state() == Fight.State.PLACEMENT) {
                    leavePlacement(running, characterId);
                } else {
                    abandon(running, characterId);
                }
                return;
            }
            Optional<OnlinePlayer> player = presence.find(characterId);
            player.ifPresent(found -> found.connection().notify(new FightNotification.FightLeft()));
            if (fight.state() == Fight.State.ACTIVE) {
                spoils.announceDefeat(fight);
            }
            // Il a perdu, même s'il fuit pendant le placement : il tombe, et revient donc avec un seul point de vie.
            fight.kill(characterId.value());
            ending.close(running, Optional.empty());
        });
    }

    void expel(CharacterId leaderId, long fighterId) {
        fights.withFight(leaderId, running -> {
            Fight fight = running.fight();
            if (fight.state() != Fight.State.PLACEMENT || fighterId == leaderId.value()) {
                return;
            }
            fight.fighter(fighterId)
                    .filter(target -> target.isPlayer() && running.leaderOf(target.team()) == leaderId.value())
                    .ifPresent(target -> {
                        running.expel(fighterId);
                        leavePlacement(running, new CharacterId(fighterId));
                    });
        });
    }

    /** Les combats où l'on peut quitter une équipe qui se bat encore contre d'autres joueurs. */
    private static boolean canLoseAlone(Fight fight) {
        return fight.type() == FightType.AGGRESSION || fight.type() == FightType.TAX_COLLECTOR
                || fight.type() == FightType.PRISM;
    }

    /**
     * Quitte une agression, ou l'attaque d'un percepteur ou d'un prisme. S'il laisse des coéquipiers, le combat
     * continue sans lui : il ne perd rien pendant le placement, et perd comme un vaincu ensuite. Seul de son équipe, il
     * fait gagner l'autre.
     */
    private void quitTeam(RunningFight running, CharacterId characterId) {
        Fight fight = running.fight();
        FightTeam team = fight.fighter(characterId.value()).orElseThrow().team();
        boolean leavesTeammates = fight.fighters().stream()
                .anyMatch(fighter -> fighter.team() == team && fighter.alive() && fighter.id() != characterId.value()
                        && !fight.isSummon(fighter.id()) && !running.departed(fighter.id()));
        if (!leavesTeammates) {
            fight.kill(characterId.value());
            fight.forbidRevival(characterId.value());
            ending.finishWith(running, team.opponent());
        } else if (fight.state() == Fight.State.PLACEMENT) {
            leavePlacement(running, characterId);
        } else {
            abandon(running, characterId);
        }
    }

    /** Les autres joueurs encore dans le combat (et debout, une fois le combat commencé). */
    private long otherPlayers(RunningFight running, long fighterId) {
        Fight fight = running.fight();
        return fight.fighters().stream()
                .filter(fighter -> fighter.isPlayer() && fighter.id() != fighterId && !running.departed(fighter.id()))
                .filter(fighter -> fight.state() == Fight.State.PLACEMENT || fighter.alive())
                .count();
    }

    /** Pendant le placement : le joueur sort du combat sans rien perdre et revient sur la carte. */
    private void leavePlacement(RunningFight running, CharacterId characterId) {
        Fight fight = running.fight();
        Optional<Fighter> fighter = fight.fighter(characterId.value());
        if (fighter.isEmpty() || !fight.withdraw(characterId.value())) {
            return;
        }
        fights.leave(characterId, running);
        fights.notifyPlayers(running, new MapNotification.PlayerDisappeared(characterId));
        fights.notifyMap(running, new FightFlagNotification.FightTeamChanged(running.leaderOf(fighter.get().team()), List.of(),
                List.of(characterId.value())));
        presence.find(characterId).ifPresent(player -> {
            player.connection().notify(new FightNotification.FightLeft());
            mapReturn.rejoinMap(player, fighter.get(), FightEnding.originOf(running, characterId.value()), false);
        });
        running.siege().ifPresent(siege -> siege.left(fighter.get()));
        turns.beginIfReady(running);
    }

    /** En plein combat : le joueur tombe, quitte le combat et retourne à son point de sauvegarde. */
    private void abandon(RunningFight running, CharacterId characterId) {
        Fight fight = running.fight();
        long id = characterId.value();
        boolean hisTurn = fight.isTurnOf(id);
        fight.kill(id);
        fight.forbidRevival(id);
        Fighter fighter = fight.fighter(id).orElseThrow();
        fights.notifyPlayers(running, new FightNotification.FighterFled(id, RunningFights.nameOf(fighter)));
        running.depart(id);
        fights.leave(characterId, running);
        honour.concede(running, fighter);
        prismSieges.concede(running, fighter);
        losses.lost(running.fight(), characterId);
        losses.fought(running.fight(), characterId);
        MapPosition sentTo = losses.giveUp(fight, fighter);
        presence.find(characterId).ifPresentOrElse(player -> {
            player.connection().notify(new FightNotification.FightLeft());
            mapReturn.rejoinMap(player, fighter, Optional.of(sentTo), true);
        }, () -> mapReturn.keepLife(characterId, fighter));
        if (hisTurn) {
            turns.afterAction(running, id, false, FightTurns.DEATH_TIME);
        } else {
            fight.winner().ifPresent(winner -> ending.finishWith(running, winner));
        }
    }
}
