package fr.emu129.application.service.fight;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import fr.emu129.application.port.out.FightNotification;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;

/** Le bilan d'un combat : gains, honneur et tableau de fin. */
final class FightResults {

    private final RunningFights fights;
    private final ChallengeReferee referee;
    private final FightSpoils spoils;
    private final HonourSpoils honour;
    private final TaxCollectorSieges sieges;
    private final PrismSieges prismSieges;
    private final Clock clock;

    FightResults(RunningFights fights, ChallengeReferee referee, FightSpoils spoils, HonourSpoils honour,
                 TaxCollectorSieges sieges, PrismSieges prismSieges, Clock clock) {
        this.fights = Objects.requireNonNull(fights, "fights");
        this.referee = Objects.requireNonNull(referee, "referee");
        this.spoils = Objects.requireNonNull(spoils, "spoils");
        this.honour = Objects.requireNonNull(honour, "honour");
        this.sieges = Objects.requireNonNull(sieges, "sieges");
        this.prismSieges = Objects.requireNonNull(prismSieges, "prismSieges");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    void share(RunningFight running, FightTeam winner) {
        Fight fight = running.fight();
        referee.watch(running, challenges -> challenges.fightEnded(fight, winner));
        Map<Long, FightRewards.Reward> rewards = winner != FightTeam.CHALLENGERS ? Map.of()
                : switch (fight.type()) {
                    case PVM -> spoils.share(running);
                    case TAX_COLLECTOR -> sieges.plunder(running);
                    case CHALLENGE, AGGRESSION, PRISM -> Map.of();
                };
        Optional<FightNotification.FightResult> harvest = winner == FightTeam.CHALLENGERS
                && fight.type() == FightType.PVM && foughtByPlayers(fight)
                ? sieges.watch().flatMap(collectors -> spoils.harvest(running, collectors)) : Optional.empty();
        if (winner == FightTeam.DEFENDERS && fight.type() == FightType.PVM) {
            spoils.announceDefeat(fight);
        }
        if (fight.type() == FightType.CHALLENGE) {
            spoils.announceDuel(running, winner);
        }
        Map<Long, FightNotification.HonourResult> honours = Map.of();
        if (fight.type() == FightType.AGGRESSION) {
            rewards = spoils.settleHunts(running, winner);
            running.extraEnergyLoss(honour.extraEnergyLoss(running, winner));
            honours = honour.share(running, winner);
        }
        if (fight.type() == FightType.PRISM) {
            honours = prismSieges.share(running, winner);
        }
        Map<Long, FightNotification.HonourResult> shown = honours;
        Map<Long, FightRewards.Reward> shared = rewards;
        List<FightNotification.FightResult> results = listed(fight, rewards.keySet()).stream()
                .map(fighter -> spoils.result(fighter, fighter.team() == winner,
                        shared.getOrDefault(fighter.id(), FightRewards.Reward.NONE),
                        Optional.ofNullable(shown.get(fighter.id()))))
                .toList();
        fights.notifyPlayers(running, new FightNotification.FightEnded(
                Duration.between(running.startedAt(), clock.instant()).toMillis(), running.starBonus(),
                fight.round(), running.initiatorId(), fight.type(), results, harvest, running.rewarded()));
    }

    /** Entre bots seulement, le percepteur de la carte ne récolte rien : sa guilde n'y est pour rien. */
    private static boolean foughtByPlayers(Fight fight) {
        return fight.fighters().stream().anyMatch(fighter -> fighter.isPlayer() && !fight.isSummon(fighter.id())
                && !new CharacterId(fighter.id()).isBot());
    }

    /** Une ligne par combattant ; d'une invocation, seule celle qui a pris part au butin en a une, sous son maître. */
    private static List<Fighter> listed(Fight fight, Set<Long> rewarded) {
        List<Fighter> looting = fight.fighters().stream()
                .filter(fighter -> fight.isSummon(fighter.id()) && rewarded.contains(fighter.id())).toList();
        return fight.fighters().stream().filter(fighter -> !fight.isSummon(fighter.id()))
                .flatMap(fighter -> Stream.concat(Stream.of(fighter), looting.stream()
                        .filter(summon -> fight.summonerOf(summon.id()).orElseThrow() == fighter.id())))
                .toList();
    }
}
