package fr.emu129.application.port.in.mount;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.mount.ExperienceShare;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.MountSheet;
import fr.emu129.domain.mount.MountStorageCounts;

/**
 * Dragodindes : l'enclos public (étable, certificats), la dragodinde équipée, la monter et en descendre, la
 * part d'expérience qu'on lui donne.
 */
public interface MountUseCase {

    /** Sa dragodinde équipée et la part d'expérience qu'il lui donne, à envoyer à l'entrée en jeu. */
    Status status(CharacterId characterId);

    /** L'enclos public de la carte où il se trouve. */
    Optional<MountPark> parkHere(CharacterId characterId);

    /** Ouvre l'étable de l'enclos de sa carte : il y voit ses dragodindes. */
    ParkOpening openPark(CharacterId characterId);

    /** Il referme l'étable. */
    void leavePark(CharacterId characterId);

    /** Déplace une dragodinde entre l'étable ouverte, les certificats du sac et la monture équipée. */
    MoveResult move(CharacterId characterId, MountPlace from, MountPlace to, MountId mountId);

    /** Renomme une de ses dragodindes depuis l'étable ouverte ; false si elle n'est pas là. */
    boolean renameIn(CharacterId characterId, MountPlace place, MountId mountId, String name);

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

    /** Libère sa dragodinde équipée : elle disparaît. */
    boolean free(CharacterId characterId);

    record Status(Optional<MountSheet> equipped, ExperienceShare share) {
        public Status {
            Objects.requireNonNull(equipped, "equipped");
            Objects.requireNonNull(share, "share");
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

        record Opened(MountPark park, List<MountSheet> stable, List<MountSheet> certified,
                      MountStorageCounts counts) implements ParkOpening {
            public Opened {
                Objects.requireNonNull(park, "park");
                stable = List.copyOf(stable);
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
        /** Pas de dragodinde équipée, niveau trop bas, en combat… */
        REFUSED
    }
}
