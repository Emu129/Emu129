package fr.emu129.application.port.out;

import java.util.Objects;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.chat.ChatText;
import fr.emu129.domain.world.MapActor;

/** Ce qu'un joueur en jeu doit apprendre de ce qui se passe autour de lui. */
public sealed interface GameNotification {

    /** Un personnage apparaît sur la carte. */
    record PlayerAppeared(MapActor actor) implements GameNotification {
        public PlayerAppeared {
            Objects.requireNonNull(actor, "actor");
        }
    }

    /** Un personnage quitte la carte. */
    record PlayerDisappeared(CharacterId characterId) implements GameNotification {
        public PlayerDisappeared {
            Objects.requireNonNull(characterId, "characterId");
        }
    }

    /**
     * Un message de discussion.
     *
     * @param attachments objets liés au message, transmis tels quels par le client
     */
    record ChatMessageReceived(ChatChannel channel, PlayerCharacter speaker, ChatText text, String attachments)
            implements GameNotification {
        public ChatMessageReceived {
            Objects.requireNonNull(channel, "channel");
            Objects.requireNonNull(speaker, "speaker");
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(attachments, "attachments");
        }
    }
}
