package fr.emu129.application.fake;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.MountRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.mount.ExperienceShare;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPlace;

public final class InMemoryMountRepository implements MountRepository {

    private final Map<MountId, Mount> mounts = new TreeMap<>((a, b) -> Long.compare(a.value(), b.value()));
    private final Map<CharacterId, ExperienceShare> shares = new HashMap<>();
    private long nextId = 1;

    @Override
    public Optional<Mount> findById(MountId id) {
        return Optional.ofNullable(mounts.get(id));
    }

    @Override
    public Optional<Mount> findEquipped(CharacterId owner) {
        return mounts.values().stream()
                .filter(mount -> mount.owner().equals(owner) && mount.place() == MountPlace.EQUIPPED)
                .findFirst();
    }

    @Override
    public List<Mount> findStabled(CharacterId owner, int parkMapId) {
        return mounts.values().stream()
                .filter(mount -> mount.owner().equals(owner) && mount.isStabledIn(parkMapId))
                .toList();
    }

    @Override
    public List<Mount> findParked(int parkMapId) {
        return mounts.values().stream().filter(mount -> mount.isParkedIn(parkMapId)).toList();
    }

    @Override
    public List<Mount> findLeftInParks(CharacterId owner) {
        return mounts.values().stream()
                .filter(mount -> mount.owner().equals(owner) && mount.parkMapId().isPresent()).toList();
    }

    @Override
    public Set<Integer> findParksInUse() {
        return mounts.values().stream().filter(mount -> mount.place() == MountPlace.PARK)
                .map(mount -> mount.parkMapId().orElseThrow()).collect(Collectors.toSet());
    }

    @Override
    public Mount create(CharacterId owner, MountModel model, Gender gender, MountPlace place) {
        Mount mount = new Mount(new MountId(nextId++), owner, model, Mount.DEFAULT_NAME, gender, 1, 0, place,
                OptionalInt.empty(), false);
        mounts.put(mount.id(), mount);
        return mount;
    }

    @Override
    public void update(Mount mount) {
        mounts.put(mount.id(), mount);
    }

    @Override
    public void delete(MountId id) {
        mounts.remove(id);
    }

    @Override
    public ExperienceShare experienceShare(CharacterId owner) {
        return shares.getOrDefault(owner, ExperienceShare.NONE);
    }

    @Override
    public void saveExperienceShare(CharacterId owner, ExperienceShare share) {
        shares.put(owner, share);
    }

    public List<Mount> all() {
        return List.copyOf(mounts.values());
    }
}
