package fr.emu129.domain.bot;

import java.util.Objects;

/** Ce que valent les étals des bots marchands. */
public enum BotStallMode {

    OFF("Aucun étal"),
    /** On regarde, on n'achète pas : l'économie n'en est pas changée. */
    SHOWCASE("Vitrine, rien ne s'achète"),
    /** Le butin du marchand part vraiment, et ses kamas lui restent. */
    SELLING("Vraie vente");

    private final String label;

    BotStallMode(String label) {
        this.label = Objects.requireNonNull(label, "label");
    }

    public String label() {
        return label;
    }
}
