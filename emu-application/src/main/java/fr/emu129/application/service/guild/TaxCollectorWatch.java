package fr.emu129.application.service.guild;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import fr.emu129.application.service.siege.SiegeWatch;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.guild.TaxCollectorId;

/** Ce que les percepteurs apprennent des combats. Chaque appel tient le verrou du combat. */
public interface TaxCollectorWatch extends SiegeWatch<TaxCollectorId> {

    /** Ce qu'un percepteur prend sur un combat de sa carte. */
    record Harvest(Fighter collector, FightRewards.Reward reward) {
    }

    /** Le percepteur de cette carte, s'il y en a un, récolte sur un combat gagné contre des monstres. */
    Optional<Harvest> harvest(int mapId, Function<Fighter, FightRewards.Reward> share);

    /** Les vainqueurs se partagent ce qu'il avait récolté. */
    Map<CharacterId, FightRewards.Reward> plunder(TaxCollectorId id, List<CharacterId> attackers);
}
