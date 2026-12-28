package fr.emu129.domain.house;

import java.util.Objects;

import fr.emu129.domain.guild.GuildId;

/** Une maison partagée par son propriétaire avec sa guilde. */
public record GuildShare(GuildId guildId, HouseRights rights) {

    public GuildShare {
        Objects.requireNonNull(guildId, "guildId");
        Objects.requireNonNull(rights, "rights");
    }
}
