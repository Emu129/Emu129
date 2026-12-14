package fr.emu129.domain.fight;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.random.RandomGenerator;

import fr.emu129.domain.monster.MonsterLoot;

/**
 * Ce que gagnent les joueurs d'une équipe victorieuse contre des monstres : expérience, kamas et objets.
 *
 * <p>Expérience : celle des monstres vaincus, multipliée par le bonus de groupe (selon le nombre de joueurs)
 * et la sagesse de chacun, puis partagée selon le niveau de chacun. Kamas : un tirage par monstre, partagé
 * selon la prospection. Objets : un tirage par objet possible de chaque monstre, si la prospection de
 * l'équipe atteint son seuil ; la chance grandit avec la prospection de l'équipe, et l'objet va à un joueur
 * tiré selon sa prospection.
 */
public final class FightRewards {

    /** Bonus d'expérience selon le nombre de joueurs de l'équipe gagnante (1 à 8). */
    private static final double[] GROUP_BONUS = {1.0, 1.1, 1.5, 2.3, 3.1, 3.6, 4.2, 4.7};
    private static final double PERCENT = 100.0;

    private FightRewards() {
    }

    /**
     * @param winners   joueurs de l'équipe gagnante, morts compris
     * @param defeated  monstres vaincus et l'expérience que rapporte chacun
     * @param loot      ce que laisse chaque espèce, par numéro de monstre
     * @param rate      multiplicateur d'expérience du serveur (1 : officiel)
     * @return le gain de chaque joueur, par identifiant de combattant, dans l'ordre des gagnants
     */
    public static Map<Long, Reward> distribute(List<Fighter> winners, List<Defeated> defeated,
                                               Map<Integer, MonsterLoot> loot, double rate,
                                               RandomGenerator random) {
        Objects.requireNonNull(random, "random");
        Map<Long, Reward> rewards = new LinkedHashMap<>();
        if (winners.isEmpty()) {
            return rewards;
        }
        long monstersExperience = defeated.stream().mapToLong(Defeated::experience).sum();
        int levels = winners.stream().mapToInt(Fighter::level).sum();
        double groupBonus = GROUP_BONUS[Math.min(winners.size(), GROUP_BONUS.length) - 1];
        int teamProspection = winners.stream().mapToInt(FightRewards::prospection).sum();

        long kamas = 0;
        Map<Long, Map<Integer, Integer>> items = new LinkedHashMap<>();
        winners.forEach(winner -> items.put(winner.id(), new LinkedHashMap<>()));
        for (Defeated monster : defeated) {
            MonsterLoot found = loot.getOrDefault(monster.monsterId(), MonsterLoot.none(monster.monsterId()));
            kamas += between(found.minKamas(), found.maxKamas(), random);
            Map<Integer, Integer> dropped = new LinkedHashMap<>();
            for (MonsterLoot.Drop drop : found.drops()) {
                if (teamProspection < drop.threshold()
                        || drop.max() > 0 && dropped.getOrDefault(drop.itemTemplateId(), 0) >= drop.max()) {
                    continue;
                }
                double chance = drop.percent() * Math.max(teamProspection, 1) / PERCENT;
                if (random.nextDouble() * PERCENT < chance) {
                    dropped.merge(drop.itemTemplateId(), 1, Integer::sum);
                    long receiver = pickByProspection(winners, teamProspection, random);
                    items.get(receiver).merge(drop.itemTemplateId(), 1, Integer::sum);
                }
            }
        }
        long kamasLeft = kamas;
        for (int i = 0; i < winners.size(); i++) {
            Fighter winner = winners.get(i);
            double wisdom = (PERCENT + Math.max(0, winner.stats().wisdom())) / PERCENT;
            long experience = Math.round(monstersExperience * groupBonus * wisdom * rate * winner.level()
                    / Math.max(1, levels));
            long share = i == winners.size() - 1 ? kamasLeft
                    : teamProspection == 0 ? kamas / winners.size()
                    : kamas * prospection(winner) / teamProspection;
            kamasLeft -= share;
            rewards.put(winner.id(), new Reward(experience, share, items.get(winner.id())));
        }
        return rewards;
    }

    private static int prospection(Fighter fighter) {
        return Math.max(0, fighter.stats().prospection());
    }

    private static long pickByProspection(List<Fighter> winners, int teamProspection, RandomGenerator random) {
        if (teamProspection <= 0) {
            return winners.get(random.nextInt(winners.size())).id();
        }
        int ticket = random.nextInt(teamProspection);
        for (Fighter winner : winners) {
            ticket -= prospection(winner);
            if (ticket < 0) {
                return winner.id();
            }
        }
        return winners.getLast().id();
    }

    private static long between(long min, long max, RandomGenerator random) {
        return max > min ? min + random.nextLong(max - min + 1) : min;
    }

    /** Un monstre vaincu. */
    public record Defeated(int monsterId, long experience) {
    }

    /**
     * Le gain d'un joueur.
     *
     * @param items quantité de chaque objet, par numéro de modèle
     */
    public record Reward(long experience, long kamas, Map<Integer, Integer> items) {

        public static final Reward NONE = new Reward(0, 0, Map.of());

        public Reward {
            items = Map.copyOf(items);
        }

        /** Les objets dans un ordre stable, pour l'affichage. */
        public List<Map.Entry<Integer, Integer>> sortedItems() {
            List<Map.Entry<Integer, Integer>> sorted = new ArrayList<>(items.entrySet());
            sorted.sort(Map.Entry.comparingByKey());
            return sorted;
        }
    }
}
