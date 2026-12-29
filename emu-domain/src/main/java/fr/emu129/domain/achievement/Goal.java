package fr.emu129.domain.achievement;

import java.util.Map;
import java.util.Set;

/**
 * Ce que demande un objectif de succès. Sa progression va de zéro à {@link #target()} ; un objectif qui ne se compte
 * pas a une cible de un.
 */
public sealed interface Goal {

    default int target() {
        return 1;
    }

    /**
     * La progression après ce fait, sans plafond ; la même si le fait ne le concerne pas.
     *
     * @param progress progression avant
     */
    int after(int progress, Deed deed);

    private static int doneIf(boolean met, int progress) {
        return met ? Math.max(1, progress) : progress;
    }

    /** Vaincre un gardien de donjon en réussissant un challenge de succès. */
    record BossInTrial(Set<Integer> monsters, int trial) implements Goal {
        public BossInTrial {
            monsters = Set.copyOf(monsters);
        }

        @Override
        public int after(int progress, Deed deed) {
            return doneIf(deed instanceof Deed.MonstersDefeated fight && fight.trials().contains(trial)
                    && fight.beatOneOf(monsters), progress);
        }
    }

    /** Vaincre un gardien dans son donjon. */
    record BossInDungeon(Set<Integer> monsters, Set<Integer> subareas) implements Goal {
        public BossInDungeon {
            monsters = Set.copyOf(monsters);
            subareas = Set.copyOf(subareas);
        }

        @Override
        public int after(int progress, Deed deed) {
            return doneIf(deed instanceof Deed.MonstersDefeated fight && fight.beatOneOf(monsters)
                    && (subareas.isEmpty() || subareas.contains(fight.subareaId())), progress);
        }
    }

    /** Vaincre tant de monstres. @param monsters espèces comptées ; vide pour toutes */
    record DefeatMonsters(Set<Integer> monsters, int count) implements Goal {
        public DefeatMonsters {
            monsters = Set.copyOf(monsters);
        }

        @Override
        public int target() {
            return count;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.MonstersDefeated fight ? progress + counted(fight, monsters) : progress;
        }
    }

    /** Vaincre ce monstre en réussissant n'importe quel challenge. */
    record DefeatInChallenge(Set<Integer> monsters) implements Goal {
        public DefeatInChallenge {
            monsters = Set.copyOf(monsters);
        }

        @Override
        public int after(int progress, Deed deed) {
            return doneIf(deed instanceof Deed.MonstersDefeated fight && fight.challengeSucceeded()
                    && fight.beatOneOf(monsters), progress);
        }
    }

    /** Vaincre des monstres en portant un de ces objets. @param monsters espèces comptées ; vide pour toutes */
    record DefeatWearing(Set<Integer> items, Set<Integer> monsters, int count) implements Goal {
        public DefeatWearing {
            items = Set.copyOf(items);
            monsters = Set.copyOf(monsters);
        }

        @Override
        public int target() {
            return count;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.MonstersDefeated fight && items.stream().anyMatch(fight.worn()::contains)
                    ? progress + counted(fight, monsters) : progress;
        }
    }

    /** Réussir tant de challenges. */
    record SucceedChallenges(int count) implements Goal {
        @Override
        public int target() {
            return count;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.MonstersDefeated fight
                    ? progress + fight.challenges() + fight.trials().size() : progress;
        }
    }

    record EarnAchievement(int achievementId) implements Goal {
        @Override
        public int after(int progress, Deed deed) {
            return doneIf(deed instanceof Deed.AchievementEarned earned
                    && earned.achievementId() == achievementId, progress);
        }
    }

    record ReachPoints(int points) implements Goal {
        @Override
        public int after(int progress, Deed deed) {
            return doneIf(deed instanceof Deed.PointsReached reached && reached.points() >= points, progress);
        }
    }

    record FinishQuest(int questId) implements Goal {
        @Override
        public int after(int progress, Deed deed) {
            return doneIf(deed instanceof Deed.QuestFinished finished && finished.questId() == questId, progress);
        }
    }

    /** Terminer tant de fois une de ces quêtes. */
    record FinishQuests(Set<Integer> questIds, int count) implements Goal {
        public FinishQuests {
            questIds = Set.copyOf(questIds);
        }

        @Override
        public int target() {
            return count;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.QuestFinished finished && questIds.contains(finished.questId())
                    ? progress + 1 : progress;
        }
    }

    record ReachLevel(int level) implements Goal {
        @Override
        public int after(int progress, Deed deed) {
            return doneIf(deed instanceof Deed.LevelReached reached && reached.level() >= level, progress);
        }
    }

    record DiscoverMap(int mapId) implements Goal {
        @Override
        public int after(int progress, Deed deed) {
            return doneIf(deed instanceof Deed.MapDiscovered map && map.mapId() == mapId, progress);
        }
    }

    record DiscoverSubarea(int subareaId) implements Goal {
        @Override
        public int after(int progress, Deed deed) {
            return doneIf(deed instanceof Deed.MapDiscovered map && map.subareaId() == subareaId, progress);
        }
    }

    /** Avoir tant de métiers à ce niveau. Un métier oublié ne fait pas perdre la progression. */
    record PractiseJobs(int count, int level) implements Goal {
        @Override
        public int target() {
            return count;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.JobsPractised jobs
                    ? Math.max(progress, (int) jobs.levels().stream().filter(reached -> reached >= level).count())
                    : progress;
        }
    }

    record Harvest(int count) implements Goal {
        @Override
        public int target() {
            return count;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.ResourceHarvested ? progress + 1 : progress;
        }
    }

    /** @param forCustomer ne compter que ce qui est fabriqué pour un autre joueur */
    record Craft(int count, boolean forCustomer) implements Goal {
        @Override
        public int target() {
            return count;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.ItemCrafted crafted && (crafted.forCustomer() || !forCustomer)
                    ? progress + 1 : progress;
        }
    }

    record HireCrafter(int count) implements Goal {
        @Override
        public int target() {
            return count;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.CrafterHired ? progress + 1 : progress;
        }
    }

    record MergeRunes(int count) implements Goal {
        @Override
        public int target() {
            return count;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.RuneMerged ? progress + 1 : progress;
        }
    }

    record CrushRunes(int count) implements Goal {
        @Override
        public int target() {
            return count;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.RunesCrushed crushed ? progress + crushed.count() : progress;
        }
    }

    record ConsumeItems(Set<Integer> items, int count) implements Goal {
        public ConsumeItems {
            items = Set.copyOf(items);
        }

        @Override
        public int target() {
            return count;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.ItemConsumed consumed && items.contains(consumed.templateId())
                    ? progress + 1 : progress;
        }
    }

    record FreeMounts(int count) implements Goal {
        @Override
        public int target() {
            return count;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.MountFreed ? progress + 1 : progress;
        }
    }

    record CastrateMounts(int count) implements Goal {
        @Override
        public int target() {
            return count;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.MountCastrated ? progress + 1 : progress;
        }
    }

    record MateMounts(int count) implements Goal {
        @Override
        public int target() {
            return count;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.MountMated ? progress + 1 : progress;
        }
    }

    record BreedMounts(int count) implements Goal {
        @Override
        public int target() {
            return count;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.MountBorn ? progress + 1 : progress;
        }
    }

    /** Faire naître une dragodinde de cette race. */
    record BreedMount(int modelId) implements Goal {
        @Override
        public int target() {
            return 1;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.MountBorn born && born.modelId() == modelId ? 1 : progress;
        }
    }

    /** Capturer une dragodinde sauvage de cette race. */
    record CaptureMount(int modelId) implements Goal {
        @Override
        public int target() {
            return 1;
        }

        @Override
        public int after(int progress, Deed deed) {
            return deed instanceof Deed.MountCaptured captured && captured.modelId() == modelId ? 1 : progress;
        }
    }

    /**
     * Ce que notre jeu ne propose pas encore : alignements, missions du jour, protecteurs de ressources.
     *
     * @param type type de l'objectif dans le lang du client
     */
    record OutOfReach(int type, int target) implements Goal {
        @Override
        public int after(int progress, Deed deed) {
            return progress;
        }
    }

    private static int counted(Deed.MonstersDefeated fight, Set<Integer> monsters) {
        return fight.defeated().entrySet().stream()
                .filter(entry -> monsters.isEmpty() || monsters.contains(entry.getKey()))
                .mapToInt(Map.Entry::getValue).sum();
    }
}
