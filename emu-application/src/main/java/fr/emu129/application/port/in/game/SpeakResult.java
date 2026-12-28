package fr.emu129.application.port.in.game;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.chat.ChatText;

public sealed interface SpeakResult {

    record Sent(int listeners) implements SpeakResult {
    }

    /** Message privé remis : l'auteur le voit s'afficher « à destinataire ». */
    record Whispered(PlayerCharacter recipient, ChatText text, String attachments) implements SpeakResult {
    }

    /** Aucun joueur en jeu ne porte ce nom. */
    record RecipientNotFound(String name) implements SpeakResult {
    }

    /** Le destinataire est absent, ou invisible et pas ami de l'auteur : il ne reçoit rien. */
    record RecipientUnreachable(String name) implements SpeakResult {
    }

    /** Canal fermé à ce joueur : pas de groupe, pas de guilde, pas maître du jeu… */
    record Unavailable(String reason) implements SpeakResult {
    }

    /** Une annonce de commerce ou de recrutement trop proche de la précédente. */
    record TooSoon(long secondsLeft) implements SpeakResult {
    }

    /** Le même message que le précédent. */
    record Repeated() implements SpeakResult {
    }

    /** Message vide, trop long, ou joueur hors jeu. */
    record Rejected(String reason) implements SpeakResult {
    }

    /** Intercepté par un plugin. */
    record Vetoed(String reason) implements SpeakResult {
    }
}
