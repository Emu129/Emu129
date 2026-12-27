package fr.emu129.network.game;

import java.util.ArrayList;
import java.util.List;

import fr.emu129.application.port.in.house.GuildHouseUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.house.HouseRights;
import fr.emu129.domain.world.MapCoordinates;

/** Une guilde avec une maison, et ce que le joueur en a demandé. */
final class FakeGuildHouses implements GuildHouseUseCase {

    final List<String> calls = new ArrayList<>();

    @Override
    public void showShare(CharacterId characterId) {
        calls.add("query");
    }

    @Override
    public void share(CharacterId characterId) {
        calls.add("share");
    }

    @Override
    public void unshare(CharacterId characterId) {
        calls.add("unshare");
    }

    @Override
    public void grant(CharacterId characterId, HouseRights rights) {
        calls.add("grant " + rights.mask());
    }

    @Override
    public List<GuildHouse> housesOf(CharacterId characterId) {
        return List.of(new GuildHouse(68, "Bou-Tal", new MapCoordinates(4, -7, 1), List.of(24, 110),
                new HouseRights(10)));
    }

    @Override
    public void travel(CharacterId characterId, int houseId) {
        calls.add("travel " + houseId);
    }
}
