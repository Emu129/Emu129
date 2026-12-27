package fr.emu129.domain.guild;

import java.util.Objects;

/** Ce que tous voient de la guilde d'un personnage : son nom et son blason. */
public record GuildIdentity(GuildId id, GuildName name, GuildEmblem emblem) {

    public GuildIdentity {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(emblem, "emblem");
    }
}
