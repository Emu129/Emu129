package fr.emu129.application.service.fight;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapPosition;

/** La fin d'un combat : bilan, retour de chacun et retour des monstres. */
final class FightEnding {

    private final PresenceRegistry presence;
    private final MapPopulations populations;
    private final Optional<Dungeons> dungeons;
    private final RunningFights fights;
    private final FightFlags flags;
    private final FightSpectators spectators;
    private final FightResults results;
    private final FightLosses losses;
    private final MapReturn mapReturn;
    private final FightScheduler scheduler;
    private final List<Consumer<CharacterId>> returnListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<CharacterId>> roleListeners = new CopyOnWriteArrayList<>();

    FightEnding(PresenceRegistry presence, MapPopulations populations, Optional<Dungeons> dungeons,
                RunningFights fights, FightFlags flags, FightSpectators spectators, FightResults results,
                FightLosses losses, MapReturn mapReturn, FightScheduler scheduler) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.dungeons = Objects.requireNonNull(dungeons, "dungeons");
        this.fights = Objects.requireNonNull(fights, "fights");
        this.flags = Objects.requireNonNull(flags, "flags");
        this.spectators = Objects.requireNonNull(spectators, "spectators");
        this.results = Objects.requireNonNull(results, "results");
        this.losses = Objects.requireNonNull(losses, "losses");
        this.mapReturn = Objects.requireNonNull(mapReturn, "mapReturn");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    /** Prévient listener des joueurs qui sortent d'un rôle et retrouvent leurs propres sorts. */
    void onRoleLeft(Consumer<CharacterId> listener) {
        roleListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    void onBackOnMap(Consumer<CharacterId> listener) {
        returnListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    void finishWith(RunningFight running, FightTeam winner) {
        fights.attempt(running, "results", () -> results.share(running, winner));
        close(running, Optional.of(winner));
    }

    /**
     * Fin du combat : chacun retrouve la carte. Un perdant d'un combat contre des monstres ou d'une agression revient
     * à son point de sauvegarde ; après un défi, chacun garde la vie qu'il avait avant. Les vainqueurs d'une salle de
     * donjon passent dans la salle suivante.
     *
     * @param winner l'équipe gagnante ; vide si les joueurs ont fui (ils ont perdu)
     */
    void close(RunningFight running, Optional<FightTeam> winner) {
        Fight fight = running.fight();
        fight.finish();
        running.deactivate();
        fights.attempt(running, "flags", () -> flags.removeFlags(running));
        // Victoire dans une salle de donjon : les vainqueurs passent ensemble à la salle suivante.
        Optional<MapPosition> nextRoom = fight.type() == FightType.PVM
                && winner.filter(team -> team == FightTeam.CHALLENGERS).isPresent()
                ? dungeons.flatMap(found -> found.nextRoomAfterVictory(running.map().id()))
                : Optional.empty();
        for (Fighter fighter : fight.fighters()) {
            if (fighter.isPlayer() && !fight.isSummon(fighter.id()) && !running.departed(fighter.id())) {
                fights.leave(new CharacterId(fighter.id()), running);
                fights.attempt(running, "return of fighter " + fighter.id(),
                        () -> sendBack(running, fighter, winner,
                                nextRoom.or(() -> originOf(running, fighter.id())), nextRoom.isPresent()));
                if (RoleSpells.playsARole(fighter)) {
                    roleListeners.forEach(listener -> fights.attempt(running, "own spells of fighter " + fighter.id(),
                            () -> listener.accept(new CharacterId(fighter.id()))));
                }
                losses.fought(fight, new CharacterId(fighter.id()));
                returnListeners.forEach(listener -> fights.attempt(running, "way out of fighter " + fighter.id(),
                        () -> listener.accept(new CharacterId(fighter.id()))));
            }
        }
        spectators.dismiss(running, winner.isEmpty());
        spectators.showFightCount(running.map().id());
        running.siege().ifPresent(siege -> siege.ended(winner));
        fight.group().ifPresent(group -> {
            if (winner.filter(team -> team == FightTeam.CHALLENGERS).isEmpty()) {
                populations.returnFromFight(running.map(), group)
                        .ifPresent(returned -> showGroup(running.map(), returned));
            } else {
                scheduler.schedule(populations.returnDelayOf(running.map(), group, FightService.RESPAWN_TIME),
                        () -> populations.respawn(running.map(), group)
                                .ifPresent(respawned -> showGroup(running.map(), respawned)));
            }
        });
    }

    /**
     * D'où vient le défenseur d'un percepteur ou d'un prisme, ou celui qui jouait une
     * scène ; vide pour tous les autres, déjà sur leur carte.
     */
    static Optional<MapPosition> originOf(RunningFight running, long fighterId) {
        return running.siege().flatMap(siege -> siege.originOf(fighterId)).or(running::wayBack);
    }

    /**
     * @param destination où va un vainqueur ; vide s'il reste sur la carte du combat
     * @param dungeonRoom cette destination est la salle suivante du donjon
     */
    private void sendBack(RunningFight running, Fighter fighter, Optional<FightTeam> winner,
                          Optional<MapPosition> destination, boolean dungeonRoom) {
        Fight fight = running.fight();
        CharacterId id = new CharacterId(fighter.id());
        boolean lost = winner.map(team -> team != fighter.team()).orElse(true);
        // Dans une scène, la vie du combat était celle d'un autre.
        boolean keepsLife = fight.type() != FightType.CHALLENGE && running.wayBack().isEmpty();
        if (lost && keepsLife) {
            // Défaite (ou fuite) : de l'énergie perdue, puis le point de sauvegarde ou la tombe.
            losses.lost(fight, id);
            MapPosition sentTo = losses.suffer(fight, fighter,
                    winner.isPresent() ? running.extraEnergyLoss() : 0);
            presence.find(id).ifPresentOrElse(
                    player -> mapReturn.rejoinMap(player, fighter, Optional.of(sentTo), true),
                    () -> mapReturn.keepLife(id, fighter));
        } else {
            destination.filter(room -> dungeonRoom).ifPresent(room -> dungeons.orElseThrow().enter(id, room));
            presence.find(id).ifPresent(player -> mapReturn.rejoinMap(player, fighter, destination, keepsLife));
        }
    }

    private void showGroup(GameMap map, MonsterGroup group) {
        GameNotification appeared = new MapNotification.InhabitantsAppeared(List.of(), List.of(group));
        presence.playersOn(map.id()).forEach(other -> other.connection().notify(appeared));
    }
}
