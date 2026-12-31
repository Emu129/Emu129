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
import java.util.stream.Stream;

import fr.emu129.domain.guild.GuildExperienceShare;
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
 * Seul le résultat final est arrondi, à l'entier supérieur (EMU129-445) : des monstres qui donnent de l'expérience en
 * rapportent toujours au moins 1.
 *
 * <p>Kamas : un tirage par monstre, partagé selon la prospection. Objets : un tirage par objet possible de chaque
 * monstre, si la prospection de l'équipe (augmentée du même bonus des étoiles et des challenges) atteint son seuil ; la
 * chance grandit avec cette prospection, et l'objet va à un joueur tiré selon sa prospection. La viande et les objets de
 * quête sont personnels : chaque gagnant qui remplit la condition tente sa chance.
 *
 * <p>Un Coffre animé ({@link LivingChest}) prend part aux kamas et aux objets avec sa propre prospection, sans rien
 * changer à l'expérience.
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
    /** Ce que les calculs à virgule ajoutent au plus à un nombre entier : 1210,0000000002 reste 1210. */
    private static final double ROUNDING_NOISE = 1e-6;
    private static final double PERCENT = 100.0;
    private static final int HUNDRED = 100;

    private FightRewards() {
    }

    /** Le même partage, quand personne ne remplit de condition particulière. */
    public static Map<Long, Reward> distribute(List<Fighter> winners, List<Defeated> defeated,
                                               Map<Integer, MonsterLoot> loot, FightRates rates,
                                               int experienceBonus, RandomGenerator random) {
        return distribute(winners, List.of(), defeated, loot, rates, experienceBonus, (winner, drop) -> false,
                winner -> 0, random);
    }

    /**
     * @param winners   joueurs de l'équipe gagnante, morts compris
     * @param chests    coffres animés qui prennent leur part des kamas et des objets, mais pas de l'expérience
     * @param defeated  monstres vaincus et l'expérience que rapporte chacun
     * @param loot      ce que laisse chaque espèce, par numéro de monstre
     * @param rates     multiplicateurs du serveur
     * @param experienceBonus bonus en pour cent des étoiles du groupe et des challenges réussis : il s'applique à
     *                        l'expérience et à la prospection de l'équipe pour le butin (seuils et chances)
     * @param entitled        vrai si ce gagnant remplit la condition de ce butin personnel
     * @param zoneBonus       ce que la zone ajoute à l'expérience et à la prospection de ce gagnant, en pour cent ;
     *                        négatif si elle lui est hostile
     * @return le gain de chaque joueur puis de chaque coffre, par identifiant de combattant
     */
    public static Map<Long, Reward> distribute(List<Fighter> winners, List<LivingChest> chests, List<Defeated> defeated,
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
        double groupExperience = monstersExperience * groupBonus(winners) * levelsBalance(levels, monstersLevels);
        int levelsCap = (int) (STRONGEST_MONSTER_FACTOR * strongestMonster);
        double bonus = 1 + Math.max(0, experienceBonus) / PERCENT;
        Map<Long, Integer> prospections = new HashMap<>();
        winners.forEach(winner -> prospections.put(winner.id(),
                (int) with(zoneBonus.applyAsInt(winner), Math.max(0, winner.stats().prospection()))));
        chests.forEach(chest -> prospections.put(chest.id(), chest.prospection()));
        List<Long> looters = Stream.concat(winners.stream().map(Fighter::id), chests.stream().map(LivingChest::id))
                .toList();
        int teamProspection = prospections.values().stream().mapToInt(Integer::intValue).sum();
        // Les étoiles et les challenges grossissent aussi la prospection de l'équipe pour le butin.
        int dropProspection = (int) (teamProspection * bonus);

        long kamas = 0;
        Map<Long, Map<Integer, Integer>> items = new LinkedHashMap<>();
        looters.forEach(looter -> items.put(looter, new LinkedHashMap<>()));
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
                    long receiver = pickByProspection(looters, prospections, teamProspection, random);
                    items.get(receiver).merge(drop.itemTemplateId(), 1, Integer::sum);
                }
            }
        }
        Map<Long, Long> purses = shareKamas((long) (kamas * rates.kamas()), looters, prospections, teamProspection);
        for (Fighter winner : winners) {
            double share = groupExperience * Math.min(winner.level(), levelsCap) / levels;
            double withWisdom = share * (1 + Math.max(0, winner.stats().wisdom()) / PERCENT);
            double inZone = withWisdom * bonus * rates.experience() * (1 + zoneBonus.applyAsInt(winner) / PERCENT);
            rewards.put(winner.id(), new Reward(roundUp(inZone), purses.get(winner.id()),
                    items.get(winner.id())));
        }
        chests.forEach(chest -> rewards.put(chest.id(),
                new Reward(0, purses.get(chest.id()), items.get(chest.id()))));
        return rewards;
    }

    /** Chacun reçoit selon sa prospection ; le dernier prend ce que les arrondis ont laissé. */
    private static Map<Long, Long> shareKamas(long kamas, List<Long> looters, Map<Long, Integer> prospections,
                                              int teamProspection) {
        Map<Long, Long> shares = new HashMap<>();
        long left = kamas;
        for (Long looter : looters) {
            long share = teamProspection == 0 ? kamas / looters.size()
                    : kamas * prospections.get(looter) / teamProspection;
            shares.put(looter, share);
            left -= share;
        }
        shares.merge(looters.getLast(), left, Long::sum);
        return shares;
    }

    private static void tryPersonalDrop(MonsterLoot.Drop drop, double chance, Map<Integer, Integer> won,
                                        RandomGenerator random) {
        boolean alreadyWon = drop.condition().isUnique()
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

    private static long roundUp(double experience) {
        return (long) Math.max(0, Math.ceil(experience - ROUNDING_NOISE));
    }

    private static long with(int percent, long amount) {
        return Math.max(0, amount * (HUNDRED + percent) / HUNDRED);
    }

    private static long pickByProspection(List<Long> looters, Map<Long, Integer> prospections, int teamProspection,
                                          RandomGenerator random) {
        if (teamProspection <= 0) {
            return looters.get(random.nextInt(looters.size()));
        }
        int ticket = random.nextInt(teamProspection);
        for (Long looter : looters) {
            ticket -= prospections.get(looter);
            if (ticket < 0) {
                return looter;
            }
        }
        return looters.getLast();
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

        /** Le même gain, avec cette part de l'expérience, en pour cent. */
        public Reward learning(int percent) {
            return percent == HUNDRED ? this
                    : new Reward(experience * percent / HUNDRED, mountExperience, guildExperience, kamas, items);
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
