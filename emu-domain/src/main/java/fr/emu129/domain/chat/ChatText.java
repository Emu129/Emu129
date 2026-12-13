package fr.emu129.domain.chat;

import java.util.Optional;

/** Texte d'un message de discussion, débarrassé des balises comme le faisait le serveur officiel. */
public record ChatText(String value) {

    public static final int MAX_LENGTH = 512;

    public ChatText {
        if (value == null || value.isBlank() || value.length() > MAX_LENGTH
                || value.indexOf('<') >= 0 || value.indexOf('>') >= 0) {
            throw new IllegalArgumentException("Invalid chat text");
        }
    }

    /** Retire les chevrons ; vide si rien de lisible ne reste ou si le message est trop long. */
    public static Optional<ChatText> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String cleaned = raw.replace("<", "").replace(">", "");
        if (cleaned.isBlank() || cleaned.length() > MAX_LENGTH) {
            return Optional.empty();
        }
        return Optional.of(new ChatText(cleaned));
    }
}
