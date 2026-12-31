package fr.emu129.application.service.fight;

import java.util.List;

import fr.emu129.domain.character.CharacterId;

/** Qui veut savoir qu'une étape d'un combat a échoué. Le combat continue sans elle. */
@FunctionalInterface
public interface FightFailures {

    /** @param players ceux qui se battaient, bots compris */
    void failed(List<CharacterId> players, String step, RuntimeException failure);
}
