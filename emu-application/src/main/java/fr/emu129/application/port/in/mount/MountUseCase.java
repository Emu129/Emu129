package fr.emu129.application.port.in.mount;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.out.ParkedMount;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.mount.ExperienceShare;
import fr.emu129.domain.mount.LaidObject;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.MountSheet;
import fr.emu129.domain.mount.MountStorageCounts;

/**
 * Dragodindes : les enclos (étable, certificats), la dragodinde équipée, la monter et en descendre, la
 * part d'expérience qu'on lui donne.
 */
public interface MountUseCase {

    /** Sa dragodinde équipée et la part d'expérience qu'il lui donne, à envoyer à l'entrée en jeu. */
    Status status(CharacterId characterId);

    /** Vrai s'il se tient à l'intérieur d'un enclos, et pas seulement sur sa carte. */
    boolean standsInPark(CharacterId characterId);

    /** Ouvre l'étable de l'enclos de sa carte : il y voit ses dragodindes. */
    ParkOpening openPark(CharacterId characterId);

    /** Il referme l'étable. */
    void leavePark(CharacterId characterId);

    /** Déplace une dragodinde entre l'étable ouverte, les certificats du sac et la monture équipée. */
    MoveResult move(CharacterId characterId, MountPlace from, MountPlace to, MountId mountId);

    /** Renomme une de ses dragodindes depuis l'étable ouverte ; false si elle n'est pas là. */
    boolean renameIn(CharacterId characterId, MountPlace place, MountId mountId, String name);

    /** Les dragodindes en liberté et les objets d'élevage de la carte où il se trouve ; rien hors d'un enclos. */
    ParkView lookAtPark(CharacterId characterId);

    /** Des dragodindes en liberté font quelques pas, dans tous les enclos. */
    int stirParkedMounts();

    /** Une de ses dragodindes en liberté sur sa carte répond à son attitude. */
    void callParkedMount(CharacterId characterId, int emoteId);

    /** La fiche d'une dragodinde en liberté sur sa carte : la sienne, ou celle d'un autre s'il en a le droit. */
    Optional<MountSheet> describeParked(CharacterId characterId, MountId mountId);

    /** Pose un objet d'élevage de son sac dans l'enclos, ou en récupère un ; faux si l'objet n'y sert pas. */
    boolean useBreedingItem(CharacterId characterId, long itemId, OptionalInt cellId);

    /** Reprend un objet d'élevage de l'enclos de sa guilde, depuis le menu de l'objet. */
    void removeLaidObject(CharacterId characterId, int cellId);

    /** Nourrit sa dragodinde équipée ; faux si elle ou l'aliment n'est pas là. */
    boolean feedEquipped(CharacterId characterId, long foodId, int quantity);

    /** Nourrit une de ses dragodindes depuis l'étable ouverte. */
    boolean feedIn(CharacterId characterId, MountPlace place, MountId mountId, long foodId, int quantity);

    /** Libère une de ses dragodindes depuis l'étable ouverte : elle disparaît, avec son certificat. */
    boolean freeIn(CharacterId characterId, MountPlace place, MountId mountId);

    /** Une dragodinde, pour la fiche qu'ouvre son certificat ; vide si elle n'existe plus. */
    Optional<MountSheet> describe(MountId mountId);

    /** Renomme sa dragodinde équipée. */
    boolean rename(CharacterId characterId, String name);

    /** Monte sur sa dragodinde équipée, ou en descend. */
    RideResult toggleRide(CharacterId characterId);

    /** Règle la part de son expérience de combat qu'il donne à sa dragodinde (0 à 90 %). */
    ExperienceShare changeExperienceShare(CharacterId characterId, int percent);

    /** Castre sa dragodinde équipée ; faux si elle l'est déjà. */
    boolean castrate(CharacterId characterId);

    /** Castre une de ses dragodindes depuis l'étable ouverte ; faux si elle l'est déjà. */
    boolean castrateIn(CharacterId characterId, MountPlace place, MountId mountId);

    /** Libère sa dragodinde équipée : elle disparaît. */
    boolean free(CharacterId characterId);

    record Status(Optional<MountSheet> equipped, ExperienceShare share) {
        public Status {
            Objects.requireNonNull(equipped, "equipped");
            Objects.requireNonNull(share, "share");
        }
    }

    record ParkView(List<ParkedMount> mounts, List<LaidObject> objects) {

        public static final ParkView EMPTY = new ParkView(List.of(), List.of());

        public ParkView {
            mounts = List.copyOf(mounts);
            objects = List.copyOf(objects);
        }
    }

    enum MoveResult {
        MOVED,
        /** Une dragodinde est déjà équipée. */
        ALREADY_EQUIPPED,
        /** Étable fermée ou pleine, dragodinde absente… */
        REFUSED
    }

    sealed interface ParkOpening {

        record Opened(MountPark park, List<MountSheet> stable, List<MountSheet> parked, List<MountSheet> certified,
                      MountStorageCounts counts) implements ParkOpening {
            public Opened {
                Objects.requireNonNull(park, "park");
                stable = List.copyOf(stable);
                parked = List.copyOf(parked);
                certified = List.copyOf(certified);
                Objects.requireNonNull(counts, "counts");
            }
        }

        record Refused(String reason) implements ParkOpening {
        }
    }

    enum RideResult {
        MOUNTED,
        DISMOUNTED,
        /** Sa dragodinde est trop jeune ou épuisée ; le joueur en est prévenu. */
        UNFIT,
        /** Pas de dragodinde équipée, niveau trop bas, en combat… */
        REFUSED
    }
}
