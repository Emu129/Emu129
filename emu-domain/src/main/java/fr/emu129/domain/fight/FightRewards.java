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
 * <p>Expérience, formule des serveurs 1.29 : la somme de l'expérience des monstres vaincus (fois le taux du
 * serveur), multipliée par
 * <ul>
 *   <li>le rapport des niveaux : 1 + niveaux des monstres / niveaux des gagnants, plafonné à 1,3 ;</li>
 *   <li>le bonus de groupe, selon le nombre de gagnants dont le niveau dépasse le tiers du plus haut ;</li>
 *   <li>la part du joueur : 1 + son niveau / niveaux des gagnants ;</li>
 *   <li>la sagesse : 1 + sagesse / 100 ;</li>
 *   <li>le bonus en pour cent des étoiles du groupe et des challenges réussis : 1 + bonus / 100.</li>
 * </ul>
 * Le résultat est tronqué. Kamas : un tirage par monstre, partagé
 * selon la prospection. Objets : un tirage par objet possible de chaque monstre, si la prospection de
 * l'équipe (augmentée du même bonus des étoiles et des challenges) atteint son seuil ; la chance grandit avec
 * cette prospection, et l'objet va à un joueur tiré selon sa prospection.
 */
public final class FightRewards {

    /** Bonus d'expérience selon le nombre de gagnants qui comptent (1 à 8 et plus). */
    private static final double[] GROUP_BONUS = {1.0, 1.1, 1.3, 2.2, 2.5, 2.8, 3.1, 3.5};
    /** Plafond du rapport entre les niveaux des monstres et ceux des gagnants. */
    private static final double MAX_LEVELS_RATE = 1.3;
    /** Un gagnant compte pour le bonus de groupe si son niveau dépasse le plus haut niveau divisé par ce nombre. */
    private static final int GROUP_LEVEL_DIVISOR = 3;
    private static final double PERCENT = 100.0;

    private FightRewards() {
    }

    /**
     * @param winners   joueurs de l'équipe gagnante, morts compris
     * @param defeated  monstres vaincus et l'expérience que rapporte chacun
     * @param loot      ce que laisse chaque espèce, par numéro de monstre
     * @param rate      multiplicateur d'expérience du serveur (1 : officiel)
     * @param experienceBonus bonus en pour cent des étoiles du groupe et des challenges réussis : il s'applique à
     *                        l'expérience et à la prospection de l'équipe pour le butin (seuils et chances)
     * @return le gain de chaque joueur, par identifiant de combattant, dans l'ordre des gagnants
     */
    public static Map<Long, Reward> distribute(List<Fighter> winners, List<Defeated> defeated,
                                               Map<Integer, MonsterLoot> loot, double rate,
                                               int experienceBonus, RandomGenerator random) {
        Objects.requireNonNull(random, "random");
        Map<Long, Reward> rewards = new LinkedHashMap<>();
        if (winners.isEmpty()) {
            return rewards;
        }
        long monstersExperience = (long) (defeated.stream().mapToLong(Defeated::experience).sum() * rate);
        int levels = Math.max(1, winners.stream().mapToInt(Fighter::level).sum());
        int monstersLevels = defeated.stream().mapToInt(Defeated::level).sum();
        double levelsRate = Math.min(MAX_LEVELS_RATE, 1 + (double) monstersLevels / levels);
        double groupBonus = groupBonus(winners);
        double bonus = 1 + Math.max(0, experienceBonus) / PERCENT;
        int teamProspection = winners.stream().mapToInt(FightRewards::prospection).sum();
        // Les étoiles et les challenges grossissent aussi la prospection de l'équipe pour le butin.
        int dropProspection = (int) (teamProspection * bonus);

        long kamas = 0;
        Map<Long, Map<Integer, Integer>> items = new LinkedHashMap<>();
        winners.forEach(winner -> items.put(winner.id(), new LinkedHashMap<>()));
        for (Defeated monster : defeated) {
            MonsterLoot found = loot.getOrDefault(monster.monsterId(), MonsterLoot.none(monster.monsterId()));
            kamas += between(found.minKamas(), found.maxKamas(), random);
            Map<Integer, Integer> dropped = new LinkedHashMap<>();
            for (MonsterLoot.Drop drop : found.drops()) {
                if (dropProspection < drop.threshold()
                        || drop.max() > 0 && dropped.getOrDefault(drop.itemTemplateId(), 0) >= drop.max()) {
                    continue;
                }
                double chance = drop.percent() * Math.max(dropProspection, 1) / PERCENT;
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
            double share = 1 + (double) winner.level() / levels;
            long experience = (long) (monstersExperience * levelsRate * groupBonus * share * wisdom * bonus);
            long kamasShare = i == winners.size() - 1 ? kamasLeft
                    : teamProspection == 0 ? kamas / winners.size()
                    : kamas * prospection(winner) / teamProspection;
            kamasLeft -= kamasShare;
            rewards.put(winner.id(), new Reward(Math.max(0, experience), kamasShare, items.get(winner.id())));
        }
        return rewards;
    }

    /** Seuls les gagnants dont le niveau dépasse le tiers du plus haut niveau comptent pour le bonus de groupe. */
    private static double groupBonus(List<Fighter> winners) {
        int threshold = winners.stream().mapToInt(Fighter::level).max().orElse(0) / GROUP_LEVEL_DIVISOR;
        long counted = winners.stream().filter(winner -> winner.level() > threshold).count();
        return GROUP_BONUS[(int) Math.min(Math.max(counted, 1), GROUP_BONUS.length) - 1];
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

    /** Un monstre vaincu, son niveau et l'expérience de base qu'il rapporte. */
    public record Defeated(int monsterId, int level, long experience) {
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
