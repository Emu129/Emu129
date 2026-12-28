package fr.emu129.application.port.out;

import java.util.List;
import java.util.Objects;

import fr.emu129.domain.mount.LaidObject;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.MountSheet;
import fr.emu129.domain.mount.MountStorageCounts;
import fr.emu129.domain.mount.ParkSale;
import fr.emu129.domain.world.MapActor;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;

/** Ce qui change autour des dragodindes, porté par {@link CharacterNotification.MountChanged}. */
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

    /** Un message du jeu sur ses dragodindes, dans son chat. */
    record Told(MountMessage message, List<String> parameters) implements MountNotice {
        public Told {
            Objects.requireNonNull(message, "message");
            parameters = List.copyOf(parameters);
        }

        public Told(MountMessage message, String... parameters) {
            this(message, List.of(parameters));
        }
    }

    /** Une dragodinde apparaît en liberté dans l'enclos de la carte. */
    record ParkedMountShown(ParkedMount mount) implements MountNotice {
        public ParkedMountShown {
            Objects.requireNonNull(mount, "mount");
        }
    }

    /** Une dragodinde quitte l'enclos de la carte. */
    record ParkedMountGone(MountId mountId) implements MountNotice {
        public ParkedMountGone {
            Objects.requireNonNull(mountId, "mountId");
        }
    }

    record ParkedMountMoving(MountId mountId, MovementPath path) implements MountNotice {
        public ParkedMountMoving {
            Objects.requireNonNull(mountId, "mountId");
            Objects.requireNonNull(path, "path");
        }
    }

    /** Une dragodinde en liberté prend une attitude. */
    record ParkedMountEmoting(MountId mountId, int emoteId) implements MountNotice {
        public ParkedMountEmoting {
            Objects.requireNonNull(mountId, "mountId");
        }
    }

    record ParkedMountTurned(MountId mountId, Orientation orientation) implements MountNotice {
        public ParkedMountTurned {
            Objects.requireNonNull(mountId, "mountId");
            Objects.requireNonNull(orientation, "orientation");
        }
    }

    /** Des objets d'élevage de l'enclos apparaissent, ou leur usure change. */
    record LaidObjectsShown(List<LaidObject> objects) implements MountNotice {
        public LaidObjectsShown {
            objects = List.copyOf(objects);
        }
    }

    /** Une dragodinde se sert de l'objet d'élevage de cette cellule : il s'anime. */
    record LaidObjectUsed(int cellId) implements MountNotice {
    }

    record LaidObjectRemoved(int cellId) implements MountNotice {
    }

    /** L'enclos de la carte change de guilde ou de prix. */
    record ParkSignShown(ParkSign sign) implements MountNotice {
        public ParkSignShown {
            Objects.requireNonNull(sign, "sign");
        }
    }

    /** La fenêtre de vente de l'enclos s'ouvre : sa guilde y fixe le prix, une autre y achète. */
    record ParkSaleOpened(int mapId, long price) implements MountNotice {
    }

    record ParkSaleClosed() implements MountNotice {
    }

    /** Un enclos de sa guilde a été vendu ; le prix est à la banque. */
    record ParkSold(ParkSale sale) implements MountNotice {
        public ParkSold {
            Objects.requireNonNull(sale, "sale");
        }
    }

    /** Un joueur de la carte monte ou descend : tous le redessinent. */
    record RiderChanged(MapActor actor) implements MountNotice {
        public RiderChanged {
            Objects.requireNonNull(actor, "actor");
        }
    }
}
