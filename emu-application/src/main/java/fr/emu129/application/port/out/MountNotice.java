package fr.emu129.application.port.out;

import java.util.Objects;

import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.MountSheet;
import fr.emu129.domain.mount.MountStorageCounts;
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

    /** Une de ses dragodindes arrive dans ce lieu de l'étable ouverte (étable ou certificats), ou y change. */
    record Arrived(MountPlace place, MountSheet mount) implements MountNotice {
        public Arrived {
            Objects.requireNonNull(place, "place");
            Objects.requireNonNull(mount, "mount");
        }
    }

    /** Une dragodinde quitte ce lieu de l'étable ouverte. */
    record Left(MountPlace place, MountId mountId) implements MountNotice {
        public Left {
            Objects.requireNonNull(place, "place");
            Objects.requireNonNull(mountId, "mountId");
        }
    }

    /** Le nombre de dragodindes dans chaque lieu a changé. */
    record StorageCounted(MountStorageCounts counts) implements MountNotice {
        public StorageCounted {
            Objects.requireNonNull(counts, "counts");
        }
    }

    /** Ce que porte sa dragodinde équipée a changé. */
    record LoadChanged(int usedPods, int maxPods) implements MountNotice {
    }

    /** Sa dragodinde équipée ne peut pas porter l'objet qu'il lui confie. */
    record BagFull() implements MountNotice {
    }

    /** Sa dragodinde équipée doit être déchargée avant de le quitter. */
    record BagNotEmpty() implements MountNotice {
    }

    /** Un joueur de la carte monte ou descend : tous le redessinent. */
    record RiderChanged(MapActor actor) implements MountNotice {
        public RiderChanged {
            Objects.requireNonNull(actor, "actor");
        }
    }
}
