package fr.emu129.application.port.out;

import java.util.Objects;

import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.world.Orientation;

/** Une dragodinde en liberté dans un enclos, telle que la voient les joueurs de la carte. */
public record ParkedMount(Mount mount, int cellId, Orientation orientation, String ownerName) {

    public ParkedMount {
        Objects.requireNonNull(mount, "mount");
        Objects.requireNonNull(orientation, "orientation");
        Objects.requireNonNull(ownerName, "ownerName");
    }
}
