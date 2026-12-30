package fr.emu129.domain.fight;

import java.util.List;
import java.util.Optional;

/**
 * Le Coffre animé d'un Enutrof : encore debout à la fin du combat, il prend sa part du butin pour celui qui l'a
 * invoqué. Sa prospection vaut 100, plus le niveau de son maître, plus le sort Prospection qu'il se lance.
 *
 * @param id          identifiant du coffre dans le combat
 * @param ownerId     celui qui l'a invoqué, et qui reçoit ce qu'il ramasse
 * @param prospection sa prospection à la fin du combat
 */
public record LivingChest(long id, long ownerId, int prospection) {

    /** Numéro du monstre que le sort Coffre animé invoque. */
    public static final int MONSTER_ID = 285;
    private static final int BASE_PROSPECTION = 100;

    /** Les coffres encore debout de ces combattants. */
    public static List<LivingChest> of(Fight fight, List<Fighter> owners) {
        return fight.fighters().stream().filter(Fighter::alive).filter(LivingChest::isChest)
                .flatMap(chest -> ownerOf(fight, chest, owners).map(owner -> new LivingChest(chest.id(), owner.id(),
                        Math.max(0, BASE_PROSPECTION + owner.level()
                                + fight.buffTotal(chest.id(), Statistic.PROSPECTION)))).stream())
                .toList();
    }

    private static boolean isChest(Fighter fighter) {
        return fighter.combatant() instanceof Combatant.Monster monster && monster.monster().id() == MONSTER_ID;
    }

    private static Optional<Fighter> ownerOf(Fight fight, Fighter chest, List<Fighter> owners) {
        return fight.summonerOf(chest.id())
                .flatMap(ownerId -> owners.stream().filter(owner -> owner.id() == ownerId).findFirst());
    }
}
