package fr.emu129.application.service.guild;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import fr.emu129.application.service.guild.TaxCollectorBattles.Defender;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.guild.TaxCollectorId;

/** Ce que les percepteurs apprennent des combats. Chaque appel tient le verrou du combat. */
public interface TaxCollectorWatch {

    /** Ce qu'un percepteur prend sur un combat de sa carte. */
    record Harvest(Fighter collector, FightRewards.Reward reward) {
    }

    /** Le percepteur de cette carte, s'il y en a un, récolte sur un combat gagné contre des monstres. */
    Optional<Harvest> harvest(int mapId, Function<Fighter, FightRewards.Reward> share);

    /** Ce joueur peut être appelé à défendre : il n'est pas en train d'échanger. */
    boolean isAvailable(CharacterId characterId);

    void attacked(TaxCollectorId id);

    void attackerJoined(TaxCollectorId id, PlayerCharacter attacker);

    void attackerLeft(TaxCollectorId id, CharacterId attackerId);

    void defenderEnrolled(TaxCollectorId id, Defender defender);

    void defenderGone(TaxCollectorId id, CharacterId defenderId);

    /** Les inscriptions sont closes : les défenseurs présents sont dans le combat. */
    void recruitmentEnded(TaxCollectorId id);

    /** Les vainqueurs se partagent ce qu'il avait récolté. */
    Map<CharacterId, FightRewards.Reward> plunder(TaxCollectorId id, List<CharacterId> attackers);

    /** @param survived il reste sur sa carte ; sinon, il en disparaît */
    void battleEnded(TaxCollectorId id, boolean survived);
}
