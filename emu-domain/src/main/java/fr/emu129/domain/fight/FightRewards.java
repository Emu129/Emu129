package fr.emu129.domain.fight;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.ToIntFunction;
import java.util.random.RandomGenerator;

import fr.emu129.domain.guild.GuildExperienceShare;
import fr.emu129.domain.monster.DropCondition;
import fr.emu129.domain.monster.MonsterLoot;

/**
 * Ce que gagnent les joueurs d'une équipe victorieuse contre des monstres : expérience, kamas et objets.
 *
 * <p>Expérience, formule officielle (documentée par le wiki Dofus et reprise par les émulateurs Dofus 2) :
 * <ol>
 *   <li>l'XP de base des monstres vaincus est multipliée par le coefficient de groupe (selon le nombre de
 *       gagnants dont le niveau atteint le tiers du plus haut) et par l'équilibre des niveaux : 1 si la somme
 *       des niveaux des monstres est entre (niveaux des joueurs − 5) et (niveaux des joueurs + 10) ; sinon
 *       niveaux des monstres / niveaux des joueurs (joueurs trop forts) ou (niveaux des joueurs + 10) /
 *       niveaux des monstres (monstres trop forts) ;</li>
 *   <li>chaque gagnant en reçoit la part min(son niveau, 2,5 × niveau du plus fort monstre) / niveaux des
 *       joueurs : seul face à un groupe équilibré, il touche toute l'XP de base ;</li>
 *   <li>puis sa sagesse (1 + sagesse / 100), le bonus des étoiles et des challenges (1 + bonus / 100) et le
 *       taux du serveur.</li>
 * </ol>
 * Chaque étape est tronquée. Kamas : un tirage par monstre, partagé
 * selon la prospection. Objets : un tirage par objet possible de chaque monstre, si la prospection de
 * l'équipe (augmentée du même bonus des étoiles et des challenges) atteint son seuil ; la chance grandit avec
 * cette prospection, et l'objet va à un joueur tiré selon sa prospection. La viande et les objets de quête sont
 * personnels : chaque gagnant qui remplit la condition tente sa chance.
 */
public final class FightRewards {

    /** Coefficient d'expérience selon le nombre de gagnants qui comptent (1 à 8 et plus). */
    private static final double[] GROUP_BONUS = {1.0, 1.1, 1.5, 2.3, 3.1, 3.6, 4.2, 4.7};
    /** Un gagnant compte pour le coefficient de groupe si son niveau atteint le plus haut divisé par ce nombre. */
    private static final int GROUP_LEVEL_DIVISOR = 3;
    /** Les joueurs sont trop forts quand leurs niveaux dépassent ceux des monstres de plus que cet écart. */
    private static final int STRONGER_PLAYERS_MARGIN = 5;
    /** Les monstres sont trop forts quand leurs niveaux dépassent ceux des joueurs de plus que cet écart. */
    private static final int STRONGER_MONSTERS_MARGIN = 10;
    /** La part d'un joueur ne compte pas plus de niveaux que ce multiple du niveau du plus fort monstre. */
    private static final double STRONGEST_MONSTER_FACTOR = 2.5;
    private static final double PERCENT = 100.0;
    private static final int HUNDRED = 100;

    private FightRewards() {
    }

    /** Le même partage, quand personne ne remplit de condition particulière. */
    public static Map<Long, Reward> distribute(List<Fighter> winners, List<Defeated> defeated,
                                               Map<Integer, MonsterLoot> loot, FightRates rates,
                                               int experienceBonus, RandomGenerator random) {
        return distribute(winners, defeated, loot, rates, experienceBonus, (winner, drop) -> false, winner -> 0,
                random);
    }

    /**
     * @param winners   joueurs de l'équipe gagnante, morts compris
     * @param defeated  monstres vaincus et l'expérience que rapporte chacun
     * @param loot      ce que laisse chaque espèce, par numéro de monstre
     * @param rates     multiplicateurs du serveur
     * @param experienceBonus bonus en pour cent des étoiles du groupe et des challenges réussis : il s'applique à
     *                        l'expérience et à la prospection de l'équipe pour le butin (seuils et chances)
     * @param entitled        vrai si ce gagnant remplit la condition de ce butin personnel
     * @param zoneBonus       ce que la zone ajoute à l'expérience et à la prospection de ce gagnant, en pour cent ;
     *                        négatif si elle lui est hostile
     * @return le gain de chaque joueur, par identifiant de combattant, dans l'ordre des gagnants
     */
    public static Map<Long, Reward> distribute(List<Fighter> winners, List<Defeated> defeated,
                                               Map<Integer, MonsterLoot> loot, FightRates rates, int experienceBonus,
                                               BiPredicate<Fighter, MonsterLoot.Drop> entitled,
                                               ToIntFunction<Fighter> zoneBonus, RandomGenerator random) {
        Objects.requireNonNull(random, "random");
        Map<Long, Reward> rewards = new LinkedHashMap<>();
        if (winners.isEmpty()) {
            return rewards;
        }
        long monstersExperience = defeated.stream().mapToLong(Defeated::experience).sum();
        int levels = Math.max(1, winners.stream().mapToInt(Fighter::level).sum());
        int monstersLevels = defeated.stream().mapToInt(Defeated::level).sum();
        int strongestMonster = defeated.stream().mapToInt(Defeated::level).max().orElse(0);
        long groupExperience = (long) (monstersExperience * groupBonus(winners)
                * levelsBalance(levels, monstersLevels));
        int levelsCap = (int) (STRONGEST_MONSTER_FACTOR * strongestMonster);
        double bonus = 1 + Math.max(0, experienceBonus) / PERCENT;
        Map<Long, Integer> prospections = new HashMap<>();
        winners.forEach(winner -> prospections.put(winner.id(),
                (int) with(zoneBonus.applyAsInt(winner), Math.max(0, winner.stats().prospection()))));
        int teamProspection = prospections.values().stream().mapToInt(Integer::intValue).sum();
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
                double chance = drop.percent() * Math.max(dropProspection, 1) / PERCENT * rates.drops();
                if (drop.condition().isPersonal()) {
                    winners.stream().filter(winner -> entitled.test(winner, drop))
                            .forEach(winner -> tryPersonalDrop(drop, chance, items.get(winner.id()), random));
                    continue;
                }
                if (random.nextDouble() * PERCENT < chance) {
                    dropped.merge(drop.itemTemplateId(), 1, Integer::sum);
                    long receiver = pickByProspection(winners, prospections, teamProspection, random);
                    items.get(receiver).merge(drop.itemTemplateId(), 1, Integer::sum);
                }
            }
        }
        kamas = (long) (kamas * rates.kamas());
        long kamasLeft = kamas;
        for (int i = 0; i < winners.size(); i++) {
            Fighter winner = winners.get(i);
            long share = groupExperience * Math.min(winner.level(), levelsCap) / levels;
            long withWisdom = share * (HUNDRED + Math.max(0, winner.stats().wisdom())) / HUNDRED;
            long experience = with(zoneBonus.applyAsInt(winner), (long) (withWisdom * bonus * rates.experience()));
            long kamasShare = i == winners.size() - 1 ? kamasLeft
                    : teamProspection == 0 ? kamas / winners.size()
                    : kamas * prospections.get(winner.id()) / teamProspection;
            kamasLeft -= kamasShare;
            rewards.put(winner.id(), new Reward(Math.max(0, experience), kamasShare, items.get(winner.id())));
        }
        return rewards;
    }

    private static void tryPersonalDrop(MonsterLoot.Drop drop, double chance, Map<Integer, Integer> won,
                                        RandomGenerator random) {
        boolean alreadyWon = drop.condition() instanceof DropCondition.FirstCopy
                && won.containsKey(drop.itemTemplateId());
        if (!alreadyWon && random.nextDouble() * PERCENT < chance) {
            won.merge(drop.itemTemplateId(), 1, Integer::sum);
        }
    }

    /** Seuls les gagnants dont le niveau atteint le tiers du plus haut niveau comptent pour le coefficient. */
    private static double groupBonus(List<Fighter> winners) {
        int threshold = winners.stream().mapToInt(Fighter::level).max().orElse(0) / GROUP_LEVEL_DIVISOR;
        long counted = winners.stream().filter(winner -> winner.level() >= threshold).count();
        return GROUP_BONUS[(int) Math.min(Math.max(counted, 1), GROUP_BONUS.length) - 1];
    }

    /** 1 pour un combat équilibré, moins quand les joueurs ou les monstres sont bien plus forts. */
    private static double levelsBalance(int playersLevels, int monstersLevels) {
        if (playersLevels - STRONGER_PLAYERS_MARGIN > monstersLevels) {
            return (double) monstersLevels / playersLevels;
        }
        if (playersLevels + STRONGER_MONSTERS_MARGIN < monstersLevels) {
            return (double) (playersLevels + STRONGER_MONSTERS_MARGIN) / monstersLevels;
        }
        return 1;
    }

    private static long with(int percent, long amount) {
        return Math.max(0, amount * (HUNDRED + percent) / HUNDRED);
    }

    private static long pickByProspection(List<Fighter> winners, Map<Long, Integer> prospections, int teamProspection,
                                          RandomGenerator random) {
        if (teamProspection <= 0) {
            return winners.get(random.nextInt(winners.size())).id();
        }
        int ticket = random.nextInt(teamProspection);
        for (Fighter winner : winners) {
            ticket -= prospections.get(winner.id());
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
     * @param mountExperience part de l'expérience prise par la dragodinde qu'il chevauche
     * @param guildExperience ce que sa guilde reçoit de lui
     * @param items           quantité de chaque objet, par numéro de modèle
     */
    public record Reward(long experience, long mountExperience, long guildExperience, long kamas,
                         Map<Integer, Integer> items) {

        public static final Reward NONE = new Reward(0, 0, Map.of());

        /** Un gain sans part pour la monture. */
        public Reward(long experience, long kamas, Map<Integer, Integer> items) {
            this(experience, 0, 0, kamas, items);
        }

        /** Un gain sans part pour la guilde. */
        public Reward(long experience, long mountExperience, long kamas, Map<Integer, Integer> items) {
            this(experience, mountExperience, 0, kamas, items);
        }

        public Reward {
            items = Map.copyOf(items);
        }

        /** Le même gain, pour un joueur qui a verrouillé son expérience. */
        public Reward withoutExperience() {
            return new Reward(0, mountExperience, guildExperience, kamas, items);
        }

        /** Le même gain, pour un cavalier : il garde une part de l'expérience, sa monture prend le reste. */
        public Reward sharedWithMount(long kept) {
            return new Reward(kept, experience - kept, guildExperience, kamas, items);
        }

        /** Le même gain, pour un membre d'une guilde : il garde une part de l'expérience, sa guilde en reçoit une. */
        public Reward sharedWithGuild(GuildExperienceShare share) {
            return new Reward(share.kept(), mountExperience, share.toGuild(), kamas, items);
        }

        /** Le même gain, avec un objet de plus. */
        public Reward with(int templateId) {
            Map<Integer, Integer> more = new HashMap<>(items);
            more.merge(templateId, 1, Integer::sum);
            return new Reward(experience, mountExperience, guildExperience, kamas, more);
        }

        /** Les objets dans un ordre stable, pour l'affichage. */
        public List<Map.Entry<Integer, Integer>> sortedItems() {
            List<Map.Entry<Integer, Integer>> sorted = new ArrayList<>(items.entrySet());
            sorted.sort(Map.Entry.comparingByKey());
            return sorted;
        }
    }
}
