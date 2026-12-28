package fr.emu129.network.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import fr.emu129.application.port.in.house.HouseUseCase;
import fr.emu129.application.port.out.HouseEvent;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;

/** Deux maisons sur la carte, dont une à vendre ; retient ce que le client a demandé. */
class FakeHouses implements HouseUseCase {

    final List<String> calls = new ArrayList<>();

    @Override
    public List<HouseEvent> estateOf(AccountId accountId) {
        return List.of(new HouseEvent.HouseOwned(68, true, false));
    }

    @Override
    public void welcome(CharacterId characterId) {
        calls.add("welcome");
    }

    @Override
    public List<HouseEvent.SignShown> signsAround(CharacterId characterId) {
        return List.of(new HouseEvent.SignShown(68, Optional.of("Admin"), false, Optional.empty()),
                new HouseEvent.SignShown(69, Optional.empty(), true, Optional.empty()));
    }

    @Override
    public boolean handles(int skillId) {
        return skillId == 84;
    }

    @Override
    public void use(CharacterId characterId, int cellId, int skillId) {
        calls.add("use " + cellId + ';' + skillId);
    }

    @Override
    public void useIndoors(CharacterId characterId, int skillId) {
        calls.add("indoors " + skillId);
    }

    @Override
    public void buy(CharacterId characterId, long price) {
        calls.add("buy " + price);
    }

    @Override
    public void setPrice(CharacterId characterId, long price) {
        calls.add("price " + price);
    }

    @Override
    public void closeSaleWindow(CharacterId characterId) {
        calls.add("close sale");
    }

    @Override
    public void enterCode(CharacterId characterId, String code) {
        calls.add("code " + code);
    }

    @Override
    public void closeCodeWindow(CharacterId characterId) {
        calls.add("close code");
    }

    @Override
    public void kickOut(CharacterId characterId, long targetId) {
        calls.add("kick " + targetId);
    }

    @Override
    public void leaveGame(CharacterId characterId) {
        calls.add("leave");
    }
}
