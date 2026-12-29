package fr.emu129.application.service.game;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

import fr.emu129.application.port.in.game.ExtensionPacketUseCase;
import fr.emu129.application.port.out.ExtensionNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;

/**
 * Les messages des modules de gameplay. Chacun réserve le début des siens ; le serveur garde toujours pour lui ceux
 * qu'il connaît.
 */
public final class ExtensionPackets implements ExtensionPacketUseCase {

    private final PresenceRegistry presence;
    private final Map<String, BiConsumer<PlayerCharacter, String>> listeners = new LinkedHashMap<>();

    public ExtensionPackets(PresenceRegistry presence) {
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    /**
     * Réserve les demandes qui commencent ainsi.
     *
     * @param listener reçoit le personnage et ce qui suit le préfixe
     * @throws IllegalArgumentException si une demande pourrait aussi revenir à un autre module
     */
    public synchronized void reserve(String prefix, BiConsumer<PlayerCharacter, String> listener) {
        Objects.requireNonNull(listener, "listener");
        if (prefix.isBlank()) {
            throw new IllegalArgumentException("A packet prefix is required");
        }
        listeners.keySet().stream().filter(taken -> taken.startsWith(prefix) || prefix.startsWith(taken)).findFirst()
                .ifPresent(taken -> {
                    throw new IllegalArgumentException("Packet prefix " + prefix + " overlaps " + taken);
                });
        listeners.put(prefix, listener);
    }

    /** Envoie un message à ce joueur ; sans effet s'il n'est pas en jeu. */
    public void send(CharacterId receiverId, String packet) {
        ExtensionNotification notification = new ExtensionNotification(packet);
        presence.find(receiverId).ifPresent(player -> player.connection().notify(notification));
    }

    @Override
    public boolean receive(CharacterId senderId, String packet) {
        Optional<OnlinePlayer> sender = presence.find(senderId);
        Optional<Map.Entry<String, BiConsumer<PlayerCharacter, String>>> reserved = reservationOf(packet);
        if (sender.isEmpty() || reserved.isEmpty()) {
            return false;
        }
        reserved.get().getValue().accept(sender.get().character(),
                packet.substring(reserved.get().getKey().length()));
        return true;
    }

    private synchronized Optional<Map.Entry<String, BiConsumer<PlayerCharacter, String>>> reservationOf(String packet) {
        return listeners.entrySet().stream().filter(entry -> packet.startsWith(entry.getKey())).findFirst()
                .map(entry -> Map.entry(entry.getKey(), entry.getValue()));
    }
}
