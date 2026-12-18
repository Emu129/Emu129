package fr.emu129.application.port.in.mount;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.mount.ExperienceShare;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountSheet;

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

    /**
     * Déplace une dragodinde dans l'étable ouverte.
     *
     * @param id l'objet certificat pour {@link ParkMove#CERTIFICATE_TO_STABLE}, la dragodinde sinon
     * @return false si le déplacement est refusé
     */
    boolean moveInPark(CharacterId characterId, ParkMove move, long id);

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

    /** Les déplacements de l'étable, tels que le client les demande (Er). */
    enum ParkMove {
        /** C : un certificat du sac va à l'étable ; un certificat vierge donne une dragodinde neuve. */
        CERTIFICATE_TO_STABLE,
        /** c : une dragodinde de l'étable est rangée dans un certificat. */
        STABLE_TO_CERTIFICATE,
        /** g : une dragodinde de l'étable est équipée. */
        STABLE_TO_EQUIPPED,
        /** p : la dragodinde équipée va à l'étable. */
        EQUIPPED_TO_STABLE
    }

    sealed interface ParkOpening {

        record Opened(MountPark park, List<MountSheet> stable) implements ParkOpening {
            public Opened {
                Objects.requireNonNull(park, "park");
                stable = List.copyOf(stable);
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
