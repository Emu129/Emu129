package fr.emu129.application.service.hunt;

import java.util.List;
import java.util.Map;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.FightRewards;

/** Ce que rapportent les contrats de traque que règle une agression. */
@FunctionalInterface
public interface HuntSpoils {

    HuntSpoils NONE = (winners, losers) -> Map.of();

    /** Règle les contrats entre ces deux équipes et verse leur prix ; ce qu'a reçu chaque vainqueur payé. */
    Map<CharacterId, FightRewards.Reward> settle(List<CharacterId> winners, List<CharacterId> losers);
}
