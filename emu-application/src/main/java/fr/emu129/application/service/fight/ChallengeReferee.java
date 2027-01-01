package fr.emu129.application.service.fight;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.challenge.Challenge;
import fr.emu129.domain.fight.challenge.ChallengeDiscipline;
import fr.emu129.domain.fight.challenge.ChallengeUpdate;
import fr.emu129.domain.fight.challenge.FightChallenges;

/** Propose les challenges d'un combat, les suit et annonce leur issue. */
final class ChallengeReferee {

    /** Challenges tirés pour un combat contre des monstres. */
    static final int CHALLENGES_PER_FIGHT = 1;
    /** Challenges tirés pour un combat contre des monstres dans un donjon. */
    static final int CHALLENGES_IN_DUNGEON = 2;

    private final RunningFights fights;
    private final Optional<Dungeons> dungeons;
    private final RandomGenerator random;
    private volatile FightService.TrialSource trialSource = (monsterId, players) -> Map.of();

    /** @param dungeons vide sans donjons */
    ChallengeReferee(RunningFights fights, Optional<Dungeons> dungeons, RandomGenerator random) {
        this.fights = Objects.requireNonNull(fights, "fights");
        this.dungeons = Objects.requireNonNull(dungeons, "dungeons");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** Les challenges que demandent des succès, contre un gardien de donjon. */
    void onGuardianFought(FightService.TrialSource source) {
        trialSource = Objects.requireNonNull(source, "source");
    }

    /** Tire les challenges d'un combat contre des monstres et les montre aux joueurs. */
    void draw(RunningFight running) {
        boolean inDungeon = dungeons.filter(all -> all.contains(running.map().id())).isPresent();
        FightChallenges challenges = FightChallenges.draw(running.fight(),
                inDungeon ? CHALLENGES_IN_DUNGEON : CHALLENGES_PER_FIGHT, random);
        running.challenges(challenges);
        for (Challenge challenge : challenges.challenges()) {
            fights.notifyPlayers(running, new FightNotification.ChallengeShown(challenge));
            showTarget(running, challenge);
        }
        proposeTrials(running);
    }

    private void showTarget(RunningFight running, Challenge challenge) {
        challenge.target().ifPresent(target -> running.fight().fighter(target).ifPresent(found -> fights.notifyPlayers(
                running, new FightNotification.ChallengeTargetShown(found.id(), found.cellId()))));
    }

    /** Contre un gardien de donjon, propose aussi les challenges des succès qu'un des joueurs n'a pas encore. */
    private void proposeTrials(RunningFight running) {
        Fight fight = running.fight();
        Set<CharacterId> players = fight.fighters().stream()
                .filter(fighter -> fighter.isPlayer() && !fight.isSummon(fighter.id()))
                .map(fighter -> new CharacterId(fighter.id())).collect(Collectors.toSet());
        for (Fighter fighter : fight.fighters()) {
            if (!(fighter.combatant() instanceof Combatant.Monster monster) || fight.isSummon(fighter.id())) {
                continue;
            }
            Map<Integer, Integer> achievements = trialSource.trialsAgainst(monster.monster().id(), players);
            if (achievements.isEmpty()) {
                continue;
            }
            FightChallenges trials = FightChallenges.trials(fight, achievements.keySet(), fighter.id(), random);
            running.trials(trials, achievements);
            for (Challenge trial : trials.challenges()) {
                int number = trials.numberOf(trial.type());
                fights.notifyPlayers(running, new FightNotification.TrialShown(number, trial.target(),
                        achievements.get(number)));
                showTarget(running, trial);
            }
            return;
        }
    }

    /** Ce qu'un bot, ou une de ses invocations, s'interdit pour réussir les challenges ; rien pour tous les autres. */
    ChallengeDiscipline disciplineOf(RunningFight running, long fighterId) {
        long owner = fighterId;
        for (Optional<Long> summoner = running.fight().summonerOf(owner); summoner.isPresent();
             summoner = running.fight().summonerOf(owner)) {
            owner = summoner.get();
        }
        if (!running.fight().fighter(owner).map(Fighter::isPlayer).orElse(false)
                || !new CharacterId(owner).isBot()) {
            return ChallengeDiscipline.NONE;
        }
        return ChallengeDiscipline.of(running.fight(), running.grid(), fighterId,
                Stream.of(running.challenges(), running.trials()).flatMap(Optional::stream).toList());
    }

    /** Fait suivre ce qui se passe par les challenges, ceux de succès compris. */
    void watch(RunningFight running, Function<FightChallenges, List<ChallengeUpdate>> event) {
        running.challenges().ifPresent(found -> showChallenges(running, found, event.apply(found)));
        running.trials().ifPresent(found -> showChallenges(running, found, event.apply(found)));
    }

    /** Les joueurs voient les challenges réussis ou ratés, et les nouvelles cibles. */
    private void showChallenges(RunningFight running, FightChallenges challenges, List<ChallengeUpdate> updates) {
        for (ChallengeUpdate update : updates) {
            fights.notifyPlayers(running, switch (update) {
                case ChallengeUpdate.TargetDesignated target ->
                        new FightNotification.ChallengeTargetShown(target.fighterId(), target.cellId());
                case ChallengeUpdate.Succeeded succeeded ->
                        new FightNotification.ChallengeResolved(challenges.numberOf(succeeded.type()), true);
                case ChallengeUpdate.Failed failed ->
                        new FightNotification.ChallengeResolved(challenges.numberOf(failed.type()), false);
            });
        }
    }
}
