package fr.emu129.application.port.out;

import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.chat.ChatText;
import fr.emu129.domain.world.MapActor;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;

/** Ce qu'un joueur en jeu doit apprendre de ce qui se passe autour de lui. */
public sealed interface GameNotification {

    /** Un personnage apparaît sur la carte. */
    record PlayerAppeared(MapActor actor) implements GameNotification {
        public PlayerAppeared {
            Objects.requireNonNull(actor, "actor");
        }
    }

    /** Un personnage commence à se déplacer sur la carte. */
    record PlayerMoving(CharacterId characterId, MovementPath path) implements GameNotification {
        public PlayerMoving {
            Objects.requireNonNull(characterId, "characterId");
            Objects.requireNonNull(path, "path");
        }
    }

    /** Un groupe de monstres se promène sur la carte. */
    record MonsterGroupMoving(int actorId, MovementPath path) implements GameNotification {
        public MonsterGroupMoving {
            Objects.requireNonNull(path, "path");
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

    /** Un personnage joue une attitude ; sans attitude, il reprend sa pose normale. */
    record EmotePlayed(CharacterId characterId, OptionalInt emoteId) implements GameNotification {
        public EmotePlayed {
            Objects.requireNonNull(characterId, "characterId");
            Objects.requireNonNull(emoteId, "emoteId");
        }
    }

    /** Un smiley apparaît au-dessus d'un personnage. */
    record SmileyShown(CharacterId characterId, int smileyId) implements GameNotification {
        public SmileyShown {
            Objects.requireNonNull(characterId, "characterId");
        }
    }

    /** Un personnage se tourne. */
    record DirectionChanged(CharacterId characterId, Orientation orientation) implements GameNotification {
        public DirectionChanged {
            Objects.requireNonNull(characterId, "characterId");
            Objects.requireNonNull(orientation, "orientation");
        }
    }
}
