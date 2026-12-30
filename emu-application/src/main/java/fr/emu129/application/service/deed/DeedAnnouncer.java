package fr.emu129.application.service.deed;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.character.CharacterId;

/** Fait savoir ce qu'un personnage vient de faire à ceux qui suivent ses succès ; un bot n'en a pas. */
public final class DeedAnnouncer {

    private final List<BiConsumer<CharacterId, Deed>> listeners = new CopyOnWriteArrayList<>();

    public void listen(BiConsumer<CharacterId, Deed> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    public void announce(CharacterId characterId, Deed deed) {
        if (!characterId.isBot()) {
            listeners.forEach(listener -> listener.accept(characterId, deed));
        }
    }
}
