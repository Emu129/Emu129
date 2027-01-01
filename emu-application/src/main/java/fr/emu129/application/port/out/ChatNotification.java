package fr.emu129.application.port.out;

import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.chat.ChatText;
import fr.emu129.domain.chat.Dice;
import fr.emu129.domain.social.Emotes;

/** Ce qui se dit et se montre : tchat, annonces, dés, émotes et smileys. */
public sealed interface ChatNotification extends GameNotification {

    /**
     * Un message de discussion.
     *
     * @param attachments objets liés au message, transmis tels quels par le client
     */
    record ChatMessageReceived(ChatChannel channel, PlayerCharacter speaker, ChatText text, String attachments)
            implements ChatNotification {
        public ChatMessageReceived {
            Objects.requireNonNull(channel, "channel");
            Objects.requireNonNull(speaker, "speaker");
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(attachments, "attachments");
        }
    }

    /** Un joueur a lancé des dés sur un canal. */
    record DiceRolled(ChatChannel channel, PlayerCharacter roller, Dice dice, int total)
            implements ChatNotification {
        public DiceRolled {
            Objects.requireNonNull(channel, "channel");
            Objects.requireNonNull(roller, "roller");
            Objects.requireNonNull(dice, "dice");
        }
    }

    /** Les attitudes que le joueur peut prendre désormais. */
    record EmotesChanged(Emotes emotes) implements ChatNotification {
        public EmotesChanged {
            Objects.requireNonNull(emotes, "emotes");
        }
    }

    /** Il vient d'apprendre cette attitude : le client l'annonce dans le chat. */
    record EmoteLearned(int emoteId) implements ChatNotification {
    }

    /** Un personnage joue une attitude ; sans attitude, il reprend sa pose normale. */
    record EmotePlayed(CharacterId characterId, OptionalInt emoteId) implements ChatNotification {
        public EmotePlayed {
            Objects.requireNonNull(characterId, "characterId");
            Objects.requireNonNull(emoteId, "emoteId");
        }
    }

    /** Un smiley apparaît au-dessus d'un personnage. */
    record SmileyShown(CharacterId characterId, int smileyId) implements ChatNotification {
        public SmileyShown {
            Objects.requireNonNull(characterId, "characterId");
        }
    }

    /** Message du serveur au seul joueur, dans son tchat. */
    record Information(String text) implements ChatNotification {
        public Information {
            Objects.requireNonNull(text, "text");
        }
    }

    /** Annonce d'un maître du jeu, affichée à tous les joueurs en jeu. */
    record Announcement(String text) implements ChatNotification {
        public Announcement {
            Objects.requireNonNull(text, "text");
        }
    }

    /**
     * Un maître du jeu le déconnecte : son client le dit une fois la connexion fermée.
     *
     * @param reason motif, vide s'il n'en a pas donné
     */
    record Kicked(String gameMasterName, String reason) implements ChatNotification {
        public Kicked {
            Objects.requireNonNull(gameMasterName, "gameMasterName");
            Objects.requireNonNull(reason, "reason");
        }
    }

    /** Message d'un maître du jeu à ce seul joueur, au nom de la modération. */
    record ModeratorMessage(String moderatorName, ChatText text) implements ChatNotification {
        public ModeratorMessage {
            Objects.requireNonNull(moderatorName, "moderatorName");
            Objects.requireNonNull(text, "text");
        }
    }

    /** Le même message, montré au maître du jeu qui vient de l'envoyer. */
    record ModeratorMessageSent(String recipientName, ChatText text) implements ChatNotification {
        public ModeratorMessageSent {
            Objects.requireNonNull(recipientName, "recipientName");
            Objects.requireNonNull(text, "text");
        }
    }

    /** Un ami vient d'entrer en jeu. */
    record FriendArrived(String accountNickname, String characterName) implements ChatNotification {
        public FriendArrived {
            Objects.requireNonNull(accountNickname, "accountNickname");
            Objects.requireNonNull(characterName, "characterName");
        }
    }
}
