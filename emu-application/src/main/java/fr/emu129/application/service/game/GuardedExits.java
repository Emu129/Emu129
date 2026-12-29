package fr.emu129.application.service.game;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.MapPosition;

/** Les sorties de carte que gardent les modules : qui n'y passe pas sait pourquoi. */
public final class GuardedExits implements MoveService.Passages {

    private final ExtensionWorld world;
    private final PresenceRegistry presence;

    public GuardedExits(ExtensionWorld world, PresenceRegistry presence) {
        this.world = Objects.requireNonNull(world, "world");
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    @Override
    public boolean mayPass(CharacterId characterId, MapPosition from, MapPosition to) {
        Optional<String> refusal = world.guardOf(from).flatMap(guard -> guard.refusal(characterId));
        refusal.ifPresent(reason -> presence.find(characterId).ifPresent(player ->
                player.connection().notify(new ChatNotification.Information(reason))));
        return refusal.isEmpty();
    }
}
