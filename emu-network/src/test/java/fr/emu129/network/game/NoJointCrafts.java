package fr.emu129.network.game;

import fr.emu129.application.port.in.exchange.JointCraftUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.exchange.CraftPayment;

/** Personne ne travaille à deux : tout revient aux autres commerces. */
final class NoJointCrafts implements JointCraftUseCase {

    @Override
    public void setPublic(CharacterId characterId, boolean enabled) {
        // Personne à prévenir.
    }

    @Override
    public void discover(CharacterId characterId) {
        // Aucun artisan.
    }

    @Override
    public void refresh(CharacterId characterId) {
        // Aucun atelier.
    }

    @Override
    public Request request(CharacterId characterId, long targetId, int skillId, boolean asCrafter) {
        return Request.TOO_FAR;
    }

    @Override
    public boolean accept(CharacterId characterId) {
        return false;
    }

    @Override
    public boolean offerItem(CharacterId characterId, long itemId, int quantity) {
        return false;
    }

    @Override
    public boolean withdrawItem(CharacterId characterId, long itemId, int quantity) {
        return false;
    }

    @Override
    public boolean payWithItem(CharacterId characterId, CraftPayment payment, long itemId, int quantity,
                               boolean added) {
        return false;
    }

    @Override
    public boolean payWithKamas(CharacterId characterId, CraftPayment payment, long amount) {
        return false;
    }

    @Override
    public boolean setQuantity(CharacterId characterId, int quantity) {
        return false;
    }

    @Override
    public void changeOptions(CharacterId characterId, int index, int conditions, int minSlots) {
        // Pas d'artisan dans ce test.
    }

    @Override
    public void showCrafters(CharacterId characterId, int jobId) {
        // Pas d'artisan dans ce test.
    }

    @Override
    public boolean sign(CharacterId characterId, boolean signed) {
        return false;
    }

    @Override
    public boolean stop(CharacterId characterId) {
        return false;
    }

    @Override
    public boolean toggleReady(CharacterId characterId) {
        return false;
    }
}
