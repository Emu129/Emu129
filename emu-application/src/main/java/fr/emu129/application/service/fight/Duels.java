package fr.emu129.application.service.fight;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.world.GameMap;

/** Les combats entre deux joueurs : défis et agressions. */
final class Duels {

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final HonourSpoils honour;
    private final Knights knights;
    private final FighterFactory fighterFactory;
    private final RunningFights fights;
    private final FightOpenings openings;
    private final FightFlags flags;
    private final FightSpectators spectators;
    /** Défis en attente de réponse : qui défie qui. */
    private final Map<CharacterId, CharacterId> challenges = new ConcurrentHashMap<>();

    Duels(PresenceRegistry presence, MapRepository maps, HonourSpoils honour, Knights knights,
          FighterFactory fighterFactory, RunningFights fights, FightOpenings openings, FightFlags flags,
          FightSpectators spectators) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.honour = Objects.requireNonNull(honour, "honour");
        this.knights = Objects.requireNonNull(knights, "knights");
        this.fighterFactory = Objects.requireNonNull(fighterFactory, "fighterFactory");
        this.fights = Objects.requireNonNull(fights, "fights");
        this.openings = Objects.requireNonNull(openings, "openings");
        this.flags = Objects.requireNonNull(flags, "flags");
        this.spectators = Objects.requireNonNull(spectators, "spectators");
    }

    boolean challenge(CharacterId characterId, CharacterId targetId) {
        Optional<OnlinePlayer[]> pair = opponents(characterId, targetId);
        if (pair.isEmpty() || challenges.containsKey(characterId) || challenges.containsValue(targetId)) {
            return false;
        }
        challenges.put(characterId, targetId);
        GameNotification proposed = new FightFlagNotification.ChallengeProposed(characterId.value(), targetId.value());
        presence.playersOn(pair.get()[0].mapId()).forEach(other -> other.connection().notify(proposed));
        return true;
    }

    void answerChallenge(CharacterId characterId, CharacterId otherId, boolean accept) {
        boolean answered = challenges.remove(otherId, characterId);
        boolean cancelled = !answered && challenges.remove(characterId, otherId);
        if (!answered && !cancelled) {
            return;
        }
        CharacterId challenger = answered ? otherId : characterId;
        CharacterId target = answered ? characterId : otherId;
        boolean accepted = answered && accept;
        Optional<OnlinePlayer[]> pair = opponents(challenger, target);
        GameNotification answer = new FightFlagNotification.ChallengeAnswered(challenger.value(), target.value(),
                accepted && pair.isPresent());
        presence.find(challenger).ifPresent(player -> presence.playersOn(player.mapId())
                .forEach(other -> other.connection().notify(answer)));
        if (accepted) {
            pair.ifPresent(players -> startBetweenPlayers(FightType.CHALLENGE, players[0], players[1], false));
        }
    }

    /** Un joueur qui part n'a plus de demande de défi en attente, ni faite ni reçue ; l'autre joueur le voit. */
    void cancelChallengesOf(CharacterId characterId) {
        challenges.forEach((challenger, target) -> {
            if (challenger.equals(characterId) || target.equals(characterId)) {
                answerChallenge(target, challenger, false);
            }
        });
    }

    boolean aggress(CharacterId characterId, CharacterId targetId) {
        Optional<OnlinePlayer[]> pair = opponents(characterId, targetId);
        if (pair.isEmpty() || characterId.isBot() || targetId.isBot() || !honour.canAttack(characterId, targetId)
                || !maps.findCapabilities(pair.get()[0].mapId()).allowsAggression()) {
            return false;
        }
        GameNotification aggressed = new FightFlagNotification.PlayerAggressed(characterId.value(), targetId.value());
        presence.playersOn(pair.get()[0].mapId()).forEach(other -> other.connection().notify(aggressed));
        boolean honourAtStake = honour.provoke(characterId, targetId);
        // Relus : les ailes de l'agresseur viennent peut-être de se déployer.
        opponents(characterId, targetId).ifPresent(players ->
                startBetweenPlayers(FightType.AGGRESSION, players[0], players[1], honourAtStake));
        return true;
    }

    /** Les deux joueurs, s'ils sont sur la même carte, à l'arrêt et hors combat. */
    private Optional<OnlinePlayer[]> opponents(CharacterId firstId, CharacterId secondId) {
        if (firstId.equals(secondId)) {
            return Optional.empty();
        }
        Optional<OnlinePlayer> first = presence.find(firstId).filter(openings::free);
        Optional<OnlinePlayer> second = presence.find(secondId).filter(openings::free);
        if (first.isEmpty() || second.isEmpty() || first.get().mapId() != second.get().mapId()) {
            return Optional.empty();
        }
        return Optional.of(new OnlinePlayer[] {first.get(), second.get()});
    }

    /**
     * Combat entre deux joueurs : celui qui attaque d'un côté, l'autre en face. Pendant le placement d'une agression,
     * d'autres joueurs peuvent leur prêter main-forte.
     */
    private void startBetweenPlayers(FightType type, OnlinePlayer attacker, OnlinePlayer target,
                                     boolean honourAtStake) {
        Optional<GameMap> map = maps.findById(attacker.mapId());
        if (map.isEmpty()) {
            return;
        }
        Optional<FightPlaces> chosen = openings.placesBetween(map.get(), attacker.cellId(), target.cellId());
        if (chosen.isEmpty()) {
            return;
        }
        FightPlaces places = chosen.get();
        List<Integer> defenderCells = openings.shuffled(places.defenders());
        List<Fighter> fighters = new ArrayList<>(List.of(
                fighterFactory.playerFighter(attacker, openings.shuffled(places.challengers()).getFirst(), type),
                fighterFactory.playerFighter(target, defenderCells.getFirst(), type).inTeam(FightTeam.DEFENDERS)));
        if (type == FightType.AGGRESSION && honour.alignmentOf(target.character().id()) == Alignment.NEUTRAL) {
            knights.rescue(attacker, defenderCells.subList(1, defenderCells.size())).ifPresent(fighters::add);
        }
        RunningFight running = openings.open(map.get(), type, places, fighters, attacker.character().id());
        Fight fight = running.fight();
        running.honourAtStake(honourAtStake);
        synchronized (running) {
            for (OnlinePlayer player : List.of(attacker, target)) {
                openings.enlist(running, player);
            }
            for (Fighter fighter : fighters.stream().filter(Fighter::isPlayer).toList()) {
                presence.find(new CharacterId(fighter.id())).ifPresent(player -> {
                    player.connection().notify(new FightNotification.FightJoined(fighter.team(), places,
                            (int) FightService.PLACEMENT_TIME.toMillis(), type));
                    player.connection().notify(new FightNotification.FightersShown(fight.fighters()));
                });
            }
            spectators.showFightCount(map.get().id());
            if (type == FightType.AGGRESSION) {
                running.plantFlags(attacker.cellId(), target.character().id().value(), target.cellId());
                fights.notifyMap(running, flags.flagsOf(running));
            }
        }
        openings.awaitPlacement(running);
    }
}
