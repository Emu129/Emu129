package fr.emu129.application.service.community;

import java.util.Objects;
import java.util.function.BooleanSupplier;

import fr.emu129.application.port.in.community.CountPlayersUseCase;
import fr.emu129.application.port.out.PresenceRegistry;

/** Compte les joueurs présents en jeu, bots compris si l'administrateur le veut. */
public final class CountPlayersService implements CountPlayersUseCase {

    private final PresenceRegistry presence;
    private final BooleanSupplier countsBots;

    public CountPlayersService(PresenceRegistry presence, BooleanSupplier countsBots) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.countsBots = Objects.requireNonNull(countsBots, "countsBots");
    }

    @Override
    public int players() {
        boolean withBots = countsBots.getAsBoolean();
        return Math.toIntExact(presence.all().stream().filter(player -> !player.gameMaster())
                .filter(player -> withBots || !player.character().id().isBot()).count());
    }
}
