package fr.emu129.application.port.out;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.mount.MountPark;

/**
 * Ce qu'on lit à la barrière d'un enclos.
 *
 * @param guild     sa guilde ; vide s'il est public ou sans propriétaire
 * @param salePrice prix demandé ; 0 s'il n'est pas à vendre
 */
public record ParkSign(MountPark park, Optional<GuildIdentity> guild, long salePrice) {

    public ParkSign {
        Objects.requireNonNull(park, "park");
        Objects.requireNonNull(guild, "guild");
    }
}
