package fr.emu129.application.service.siege;

import fr.emu129.application.service.siege.SiegeBattles.Defender;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;

/**
 * Ce que ceux qui tiennent un percepteur ou un prisme apprennent de son combat. Chaque appel tient le verrou du combat.
 *
 * @param <K> numéro de ce que l'on attaque
 */
public interface SiegeWatch<K> {

    /** Ce joueur peut être appelé à défendre : il n'est pas en train d'échanger. */
    boolean isAvailable(CharacterId characterId);

    void attacked(K id);

    void attackerJoined(K id, PlayerCharacter attacker);

    void attackerLeft(K id, CharacterId attackerId);

    /** Il s'inscrit, ou change de place entre combattants et réservistes. */
    void defenderEnrolled(K id, Defender defender, boolean reservist);

    void defenderGone(K id, CharacterId defenderId);

    /** Les inscriptions sont closes : les défenseurs présents sont dans le combat. */
    void recruitmentEnded(K id);

    /** @param survived ce que l'on attaquait est toujours là */
    void battleEnded(K id, boolean survived);
}
