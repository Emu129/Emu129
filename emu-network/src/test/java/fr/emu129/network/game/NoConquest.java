package fr.emu129.network.game;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.in.conquest.ConquestUseCase;
import fr.emu129.application.port.in.conquest.WorldSheet;
import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.conquest.Prism;

/** Un monde sans prisme, où aucune zone n'a de camp : chaque test change ce qu'il vérifie. */
class NoConquest implements ConquestUseCase {

    @Override
    public Map<Integer, Alignment> enterGame(CharacterId characterId) {
        return Map.of();
    }

    @Override
    public void leaveGame(CharacterId characterId) {
    }

    @Override
    public List<Prism> prismsAround(CharacterId characterId) {
        return List.of();
    }

    @Override
    public Bonuses bonusesOf(CharacterId characterId) {
        return new Bonuses(0, 0, 0);
    }

    @Override
    public Balance balanceOf(CharacterId characterId) {
        return new Balance(0, 0);
    }

    @Override
    public WorldSheet watchWorld(CharacterId characterId) {
        return new WorldSheet(0, 0, 0, List.of(), List.of());
    }

    @Override
    public void stopWatchingWorld(CharacterId characterId) {
    }

    @Override
    public void watchPrism(CharacterId characterId) {
    }

    @Override
    public void stopWatchingPrism(CharacterId characterId) {
    }

    @Override
    public void defend(CharacterId characterId) {
    }

    @Override
    public void stopDefending(CharacterId characterId) {
    }

    @Override
    public void exchangePlaces(CharacterId characterId, CharacterId otherId) {
    }

    @Override
    public boolean attack(CharacterId characterId, long actorId) {
        return false;
    }

    @Override
    public Optional<PrismMenu> openTravel(CharacterId characterId, long actorId) {
        return Optional.empty();
    }

    @Override
    public Optional<TeleportResult.Teleported> travel(CharacterId characterId, int destinationMapId) {
        return Optional.empty();
    }
}
