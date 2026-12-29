package fr.emu129.application.service.community;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

import fr.emu129.application.port.out.CommunitySource;
import fr.emu129.domain.character.CharacterId;

/** Une sauvegarde en mémoire, qui retient les pages masquées. */
final class FakeCommunitySource implements CommunitySource {

    final Set<CharacterId> hidden = new HashSet<>();
    private final Supplier<Snapshot> snapshot;

    FakeCommunitySource(Supplier<Snapshot> snapshot) {
        this.snapshot = snapshot;
    }

    @Override
    public Snapshot load() {
        return snapshot.get();
    }

    @Override
    public void hideProfile(CharacterId character, boolean hide) {
        if (hide) {
            hidden.add(character);
        } else {
            hidden.remove(character);
        }
    }
}
