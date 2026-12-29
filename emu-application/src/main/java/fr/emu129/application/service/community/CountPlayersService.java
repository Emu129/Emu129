package fr.emu129.application.service.community;

import java.util.Objects;

import fr.emu129.application.port.in.community.CountPlayersUseCase;
import fr.emu129.application.port.out.PresenceRegistry;

/** Compte les joueurs présents en jeu. */
public final class CountPlayersService implements CountPlayersUseCase {

    private final PresenceRegistry presence;

    public CountPlayersService(PresenceRegistry presence) {
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    @Override
    public int players() {
        return Math.toIntExact(presence.all().stream().filter(player -> !player.gameMaster()).count());
    }
}
