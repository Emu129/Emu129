package fr.emu129.network.game;

import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.in.social.AvailabilityUseCase;
import fr.emu129.domain.character.CharacterId;

/** Un joueur qui change d'état à chaque demande, et ne connaît que « Bob », en combat à Amakna. */
final class FakeAvailability implements AvailabilityUseCase {

    private boolean away;
    private boolean invisible;

    @Override
    public boolean toggleAway(CharacterId characterId) {
        away = !away;
        return away;
    }

    @Override
    public boolean toggleInvisible(CharacterId characterId) {
        invisible = !invisible;
        return invisible;
    }

    @Override
    public boolean isAway(CharacterId characterId) {
        return away;
    }

    @Override
    public Optional<Whereabouts> whoIs(CharacterId characterId, String name) {
        return name.equals("Bob") ? Optional.of(new Whereabouts("Bobby", "Bob", true, OptionalInt.of(0)))
                : Optional.empty();
    }
}
