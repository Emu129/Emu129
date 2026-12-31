package fr.emu129.application.service.bot;

import java.util.List;
import java.util.Optional;

import fr.emu129.application.port.out.FightNotification;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.fight.Fighter;

/** Ce qu'un combat contre des monstres peut rapporter, à grands traits : de quoi repérer un gain absurde. */
final class BotGains {

    /** Aucun combat ne fait gagner tant de niveaux d'un coup, même quand le serveur multiplie l'expérience. */
    private static final int MAX_LEVELS = 20;
    /** Très au-dessus de ce que laisse un monstre, multiplicateurs du serveur compris. */
    private static final long MAX_KAMAS_PER_LEVEL = 1_000;
    private static final int MAX_COPIES = 100;

    private BotGains() {
    }

    /** Ce qui ne va pas dans le gain de ce combattant ; vide s'il est plausible. */
    static Optional<String> problemWith(FightNotification.FightResult result, List<FightNotification.FightResult> all) {
        FightRewards.Reward reward = result.reward();
        long level = result.experienceCeiling() - result.experienceFloor();
        if (reward.experience() < 0 || reward.kamas() < 0) {
            return Optional.of("gain négatif : " + describe(reward));
        }
        if (!result.winner() && (reward.experience() > 0 || reward.kamas() > 0 || !reward.items().isEmpty())) {
            return Optional.of("un perdant a gagné " + describe(reward));
        }
        if (level > 0 && reward.experience() > level * MAX_LEVELS) {
            return Optional.of("plus de " + MAX_LEVELS + " niveaux d'expérience en un combat : " + describe(reward));
        }
        if (reward.kamas() > MAX_KAMAS_PER_LEVEL * monsterLevels(all)) {
            return Optional.of("bien trop de kamas : " + describe(reward));
        }
        return reward.items().entrySet().stream().filter(item -> item.getValue() > MAX_COPIES).findFirst()
                .map(item -> item.getValue() + " exemplaires de l'objet " + item.getKey() + " en un combat");
    }

    /** Il aurait dû apprendre quelque chose : il a gagné, il peut encore progresser, et ces monstres étaient à sa mesure. */
    static boolean lacksExperience(FightNotification.FightResult result, List<FightNotification.FightResult> all) {
        int strongest = all.stream().map(FightNotification.FightResult::fighter).filter(BotGains::isMonster)
                .mapToInt(Fighter::level).max().orElse(0);
        return result.winner() && result.reward().experience() == 0 && !result.experienceLocked()
                && result.experienceCeiling() > result.experienceFloor() && strongest * 2 >= result.fighter().level();
    }

    private static long monsterLevels(List<FightNotification.FightResult> all) {
        return all.stream().map(FightNotification.FightResult::fighter).filter(BotGains::isMonster)
                .mapToLong(Fighter::level).sum();
    }

    static boolean isMonster(Fighter fighter) {
        return fighter.combatant() instanceof Combatant.Monster;
    }

    static String describe(FightRewards.Reward reward) {
        int items = reward.items().values().stream().mapToInt(Integer::intValue).sum();
        return reward.experience() + " points d'expérience, " + reward.kamas() + " kamas, " + items + " objets";
    }
}
