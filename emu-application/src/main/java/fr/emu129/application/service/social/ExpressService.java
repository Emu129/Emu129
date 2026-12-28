package fr.emu129.application.service.social;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.in.social.ExpressUseCase;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Lives;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.social.Emotes;
import fr.emu129.domain.world.Orientation;

/** Tout le monde sur la carte, le joueur compris, voit l'attitude, le smiley ou le changement de direction. */
public final class ExpressService implements ExpressUseCase {

    /** Le client en propose 15 dans la barre des smileys. */
    static final int MAX_SMILEY = 15;
    /** Attitude « s'asseoir » : la vie remonte deux fois plus vite. */
    static final int SIT_EMOTE = 1;

    private final PresenceRegistry presence;
    private final Lives lives;
    private final KnownEmotes emotes;
    /** Attitude en cours et l'endroit où elle a commencé : bouger y met fin. */
    private final Map<CharacterId, CurrentEmote> currentEmotes = new ConcurrentHashMap<>();

    public ExpressService(PresenceRegistry presence, Lives lives, KnownEmotes emotes) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.lives = Objects.requireNonNull(lives, "lives");
        this.emotes = Objects.requireNonNull(emotes, "emotes");
    }

    @Override
    public Emotes emotesOf(CharacterId characterId) {
        return emotes.of(characterId);
    }

    @Override
    public boolean useEmote(CharacterId characterId, int emoteId) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty() || !emotes.of(characterId).knows(emoteId)) {
            return false;
        }
        MapPosition position = player.get().character().position();
        CurrentEmote current = currentEmotes.get(characterId);
        OptionalInt played;
        if (current != null && current.emoteId() == emoteId && current.position().equals(position)) {
            currentEmotes.remove(characterId);
            played = OptionalInt.empty();
        } else {
            currentEmotes.put(characterId, new CurrentEmote(emoteId, position));
            played = OptionalInt.of(emoteId);
        }
        if (played.isPresent() && played.getAsInt() == SIT_EMOTE) {
            lives.sit(characterId, true);
        } else {
            lives.stand(characterId);
        }
        tellMap(player.get(), new ChatNotification.EmotePlayed(characterId, played));
        return true;
    }

    @Override
    public void showSmiley(CharacterId characterId, int smileyId) {
        if (smileyId < 1 || smileyId > MAX_SMILEY) {
            return;
        }
        presence.find(characterId).ifPresent(player ->
                tellMap(player, new ChatNotification.SmileyShown(characterId, smileyId)));
    }

    @Override
    public void turn(CharacterId characterId, int direction) {
        Optional<Orientation> orientation = Orientation.fromId(direction);
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (orientation.isEmpty() || player.isEmpty() || player.get().movement().isPresent()) {
            return;
        }
        presence.place(player.get().standingAt(player.get().character().position(), orientation.get()));
        tellMap(player.get(), new MapNotification.DirectionChanged(characterId, orientation.get()));
    }

    private void tellMap(OnlinePlayer player, GameNotification notification) {
        presence.playersOn(player.mapId()).forEach(onMap -> onMap.connection().notify(notification));
    }

    private record CurrentEmote(int emoteId, MapPosition position) {
    }
}
