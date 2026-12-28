package fr.emu129.network.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.in.mount.MountUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.mount.ExperienceShare;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.MountSheet;
import fr.emu129.domain.mount.MountStorageCounts;

/** Dragodindes pour les tests de session : renvoie ce qu'on lui a donné et note les appels. */
final class FakeMountUseCase implements MountUseCase {

    final List<String> calls = new ArrayList<>();
    Optional<MountSheet> equipped = Optional.empty();
    Optional<MountPark> park = Optional.empty();
    List<MountSheet> stable = List.of();
    List<MountSheet> parked = List.of();
    List<MountSheet> certified = List.of();
    ParkView view = ParkView.EMPTY;
    MountStorageCounts counts = new MountStorageCounts(0, 0, 5, 0, 0, 0);
    MoveResult move = MoveResult.MOVED;
    RideResult ride = RideResult.REFUSED;
    ExperienceShare share = ExperienceShare.NONE;
    /** Ce que répond l'élevage aux demandes qui peuvent être refusées. */
    boolean accepts = true;
    boolean inPark;
    boolean breedingItem;

    @Override
    public Status status(CharacterId characterId) {
        return new Status(equipped, share);
    }

    @Override
    public boolean standsInPark(CharacterId characterId) {
        return inPark;
    }

    @Override
    public ParkOpening openPark(CharacterId characterId) {
        return park.<ParkOpening>map(found -> new ParkOpening.Opened(found, stable, parked, certified, counts))
                .orElseGet(() -> new ParkOpening.Refused("no park"));
    }

    @Override
    public void leavePark(CharacterId characterId) {
        calls.add("leave");
    }

    @Override
    public MoveResult move(CharacterId characterId, MountPlace from, MountPlace to, MountId mountId) {
        calls.add(from + " > " + to + " " + mountId.value());
        return move;
    }

    @Override
    public boolean renameIn(CharacterId characterId, MountPlace place, MountId mountId, String name) {
        calls.add("rename in " + place + " " + mountId.value() + " " + name);
        return accepts;
    }

    @Override
    public boolean freeIn(CharacterId characterId, MountPlace place, MountId mountId) {
        calls.add("free in " + place + " " + mountId.value());
        return accepts;
    }

    @Override
    public ParkView lookAtPark(CharacterId characterId) {
        return view;
    }

    @Override
    public int stirParkedMounts() {
        return 0;
    }

    @Override
    public void callParkedMount(CharacterId characterId, int emoteId) {
        calls.add("call " + emoteId);
    }

    @Override
    public Optional<MountSheet> describeParked(CharacterId characterId, MountId mountId) {
        return parked.stream().filter(sheet -> sheet.mount().id().equals(mountId)).findFirst();
    }

    @Override
    public boolean useBreedingItem(CharacterId characterId, long itemId, OptionalInt cellId) {
        return breedingItem;
    }

    @Override
    public boolean feedEquipped(CharacterId characterId, long foodId, int quantity) {
        calls.add("feed " + foodId + " x" + quantity);
        return accepts;
    }

    @Override
    public boolean feedIn(CharacterId characterId, MountPlace place, MountId mountId, long foodId, int quantity) {
        calls.add("feed in " + place + " " + mountId.value() + " " + foodId + " x" + quantity);
        return accepts;
    }

    @Override
    public boolean castrate(CharacterId characterId) {
        calls.add("castrate");
        return accepts;
    }

    @Override
    public boolean castrateIn(CharacterId characterId, MountPlace place, MountId mountId) {
        calls.add("castrate in " + place + " " + mountId.value());
        return accepts;
    }

    @Override
    public Optional<MountSheet> describe(MountId mountId) {
        return equipped.filter(sheet -> sheet.mount().id().equals(mountId));
    }

    @Override
    public boolean rename(CharacterId characterId, String name) {
        calls.add("rename " + name);
        return true;
    }

    @Override
    public RideResult toggleRide(CharacterId characterId) {
        calls.add("ride");
        return ride;
    }

    @Override
    public ExperienceShare changeExperienceShare(CharacterId characterId, int percent) {
        calls.add("share " + percent);
        return ExperienceShare.clamped(percent);
    }

    @Override
    public void removeLaidObject(CharacterId characterId, int cellId) {
        calls.add("remove " + cellId);
    }

    @Override
    public boolean free(CharacterId characterId) {
        calls.add("free");
        return true;
    }
}
