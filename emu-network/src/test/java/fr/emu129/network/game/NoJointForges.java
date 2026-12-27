package fr.emu129.network.game;

import fr.emu129.application.port.in.exchange.JointForgeUseCase;
import fr.emu129.domain.character.CharacterId;

/** Personne ne forgemage pour un autre. */
final class NoJointForges implements JointForgeUseCase {

    @Override
    public void changeBag(CharacterId characterId, long itemId, int quantity, boolean added) {
        // Pas de sac.
    }

    @Override
    public void lockBag(CharacterId characterId, boolean locked) {
        // Pas de sac.
    }

    @Override
    public void moveOnBench(CharacterId characterId, long itemId, int quantity, boolean placed) {
        // Pas d'établi.
    }

    @Override
    public void forgeOnce(CharacterId characterId) {
        // Pas d'établi.
    }

    @Override
    public void forgeAll(CharacterId characterId, boolean started) {
        // Pas d'établi.
    }
}
