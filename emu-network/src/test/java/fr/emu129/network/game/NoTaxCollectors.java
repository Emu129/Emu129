package fr.emu129.network.game;

import java.util.List;
import java.util.Optional;

import fr.emu129.application.port.in.guild.TaxCollectorGoods;
import fr.emu129.application.port.in.guild.TaxCollectorUseCase;
import fr.emu129.domain.character.CharacterId;

/** Aucun percepteur posé, et aucun que l'on puisse poser : chaque test change ce qu'il vérifie. */
class NoTaxCollectors implements TaxCollectorUseCase {

    @Override
    public Hiring hire(CharacterId characterId) {
        return new Hiring(Hiring.Outcome.NOT_ALLOWED, 0);
    }

    @Override
    public Removal remove(CharacterId characterId, long actorId) {
        return Removal.BUSY;
    }

    @Override
    public Optional<Roster> watch(CharacterId characterId) {
        return Optional.empty();
    }

    @Override
    public void stopWatching(CharacterId characterId) {
    }

    @Override
    public List<Appearance> collectorsAround(CharacterId characterId) {
        return List.of();
    }

    @Override
    public Optional<Presentation> talkTo(CharacterId characterId, long actorId) {
        return Optional.empty();
    }

    @Override
    public Optional<TaxCollectorGoods> collect(CharacterId characterId, long actorId) {
        return Optional.empty();
    }

    @Override
    public boolean withdrawItem(CharacterId characterId, long itemId, int quantity) {
        return false;
    }

    @Override
    public boolean withdrawKamas(CharacterId characterId, long amount) {
        return false;
    }

    @Override
    public boolean closeCollection(CharacterId characterId) {
        return false;
    }

    @Override
    public Attack attack(CharacterId characterId, long actorId) {
        return Attack.REFUSED;
    }

    @Override
    public Defence defend(CharacterId characterId, long collectorId, Optional<CharacterId> replaced) {
        return Defence.REFUSED;
    }

    @Override
    public void stopDefending(CharacterId characterId) {
    }

    @Override
    public void leaveGame(CharacterId characterId) {
    }
}
