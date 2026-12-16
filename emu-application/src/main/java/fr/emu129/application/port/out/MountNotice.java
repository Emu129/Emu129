package fr.emu129.application.port.out;

import java.util.Objects;

import fr.emu129.domain.mount.MountSheet;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.world.MapActor;

/** Ce qui change autour des dragodindes, porté par {@link GameNotification.MountChanged}. */
public sealed interface MountNotice {

    /** Sa dragodinde équipée, nouvelle ou changée (niveau, nom…). */
    record Equipped(MountSheet mount) implements MountNotice {
        public Equipped {
            Objects.requireNonNull(mount, "mount");
        }
    }

    /** Il n'a plus de dragodinde équipée. */
    record Unequipped() implements MountNotice {
    }

    /** Il monte sur sa dragodinde ou en descend. */
    record RidingChanged(boolean riding) implements MountNotice {
    }

    record Renamed(String name) implements MountNotice {
        public Renamed {
            Objects.requireNonNull(name, "name");
        }
    }

    record ExperienceShareChanged(int percent) implements MountNotice {
    }

    /** Une de ses dragodindes arrive à l'étable ouverte. */
    record StableAdded(MountSheet mount) implements MountNotice {
        public StableAdded {
            Objects.requireNonNull(mount, "mount");
        }
    }

    /** Une dragodinde quitte l'étable ouverte. */
    record StableRemoved(MountId mountId) implements MountNotice {
        public StableRemoved {
            Objects.requireNonNull(mountId, "mountId");
        }
    }

    /** Un joueur de la carte monte ou descend : tous le redessinent. */
    record RiderChanged(MapActor actor) implements MountNotice {
        public RiderChanged {
            Objects.requireNonNull(actor, "actor");
        }
    }
}
