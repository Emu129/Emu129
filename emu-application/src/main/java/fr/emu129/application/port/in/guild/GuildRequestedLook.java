package fr.emu129.application.port.in.guild;

import java.util.Objects;

/** Le nom et le blason choisis dans la fenêtre de création, pas encore vérifiés. */
public record GuildRequestedLook(String name, int background, int backgroundColor, int symbol, int symbolColor) {

    public GuildRequestedLook {
        Objects.requireNonNull(name, "name");
    }
}
