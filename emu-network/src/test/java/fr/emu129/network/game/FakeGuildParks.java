package fr.emu129.network.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.in.mount.GuildParkUseCase;
import fr.emu129.application.port.out.ParkSign;
import fr.emu129.application.port.out.ParkedMount;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.world.Orientation;

/** Une guilde avec un enclos, et ce que le joueur en a demandé. */
final class FakeGuildParks implements GuildParkUseCase {

    static final MountPark PARK = new MountPark(1000, 300, 5, 320, 785_000, Map.of());

    final List<String> calls = new ArrayList<>();
    Optional<ParkSign> sign = Optional.empty();

    @Override
    public void welcome(CharacterId characterId) {
        calls.add("welcome");
    }

    @Override
    public Optional<ParkSign> signHere(CharacterId characterId) {
        return sign;
    }

    @Override
    public boolean handles(int skillId) {
        return skillId >= 176 && skillId <= 178;
    }

    @Override
    public void use(CharacterId characterId, int skillId) {
        calls.add("use " + skillId);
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
        calls.add("close");
    }

    @Override
    public List<GuildPark> parksOf(CharacterId characterId) {
        Mount mount = new Mount(new MountId(9), characterId, new MountModel(3, "Dragodinde Ebène", 7808, List.of()),
                "SansSelle", Gender.FEMALE, 1, 0, MountPlace.CERTIFICATE, OptionalInt.empty(), false)
                .parkedIn(PARK.mapId(), 320, characterId);
        return List.of(new GuildPark(PARK, List.of(new ParkedMount(mount, 320, Orientation.DEFAULT, "Bou-Tal")), 2));
    }

    @Override
    public void travel(CharacterId characterId, int mapId) {
        calls.add("travel " + mapId);
    }

    @Override
    public void leaveGame(CharacterId characterId) {
        calls.add("leave");
    }
}
