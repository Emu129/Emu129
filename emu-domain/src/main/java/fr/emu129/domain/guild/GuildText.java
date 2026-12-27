package fr.emu129.domain.guild;

import java.time.Instant;
import java.util.Objects;

/** Un texte partagé par la guilde (message du jour, informations) : qui l'a écrit, et quand. */
public record GuildText(String text, String author, Instant writtenAt) {

    public static final int MAX_NOTE_LENGTH = 255;
    public static final int MAX_INFORMATION_LENGTH = 3000;
    public static final GuildText EMPTY = new GuildText("", "", Instant.EPOCH);

    public GuildText {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(author, "author");
        Objects.requireNonNull(writtenAt, "writtenAt");
    }

    /**
     * Le texte d'un membre, coupé à la bonne longueur. Le client l'affiche en HTML : seules les balises qu'il annonce
     * (gras, italique, souligné, liste) restent. Un saut de ligne voyage sous la forme \r.
     */
    public static GuildText written(String raw, int maxLength, String author, Instant at) {
        String shortened = raw.length() > maxLength ? raw.substring(0, maxLength) : raw;
        String cleaned = shortened.replaceAll("[\\p{Cntrl}&&[^\\r]]", "")
                .replaceAll("<(?!/?(?:b|i|u|li)>)[^>]*>?", "");
        return new GuildText(cleaned, author, at);
    }
}
