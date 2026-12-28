package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.mount.ExperienceShare;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPlace;

/** Dragodindes des personnages, dans la sauvegarde ; leurs races viennent de la base monde. */
public interface MountRepository {

    /** Aucune dragodinde : pour les cas d'usage qui n'en ont pas besoin. */
    MountRepository NONE = new MountRepository() {
        @Override
        public Optional<Mount> findById(MountId id) {
            return Optional.empty();
        }

        @Override
        public Optional<Mount> findEquipped(CharacterId owner) {
            return Optional.empty();
        }

        @Override
        public List<Mount> findStabled(CharacterId owner, int parkMapId) {
            return List.of();
        }

        @Override
        public List<Mount> findParked(int parkMapId) {
            return List.of();
        }

        @Override
        public List<Mount> findLeftInParks(CharacterId owner) {
            return List.of();
        }

        @Override
        public Set<Integer> findParksInUse() {
            return Set.of();
        }

        @Override
        public Mount create(CharacterId owner, MountModel model, Gender gender, MountPlace place) {
            throw new UnsupportedOperationException("No mount storage");
        }

        @Override
        public void update(Mount mount) {
            throw new UnsupportedOperationException("No mount storage");
        }

        @Override
        public void delete(MountId id) {
            throw new UnsupportedOperationException("No mount storage");
        }

        @Override
        public ExperienceShare experienceShare(CharacterId owner) {
            return ExperienceShare.NONE;
        }

        @Override
        public void saveExperienceShare(CharacterId owner, ExperienceShare share) {
            throw new UnsupportedOperationException("No mount storage");
        }
    };

    Optional<Mount> findById(MountId id);

    /** La dragodinde que le personnage a équipée, s'il en a une. */
    Optional<Mount> findEquipped(CharacterId owner);

    /** Ses dragodindes à l'étable de cet enclos. */
    List<Mount> findStabled(CharacterId owner, int parkMapId);

    /** Toutes les dragodindes en liberté dans cet enclos, quel que soit leur propriétaire. */
    List<Mount> findParked(int parkMapId);

    /** Toutes ses dragodindes à l'étable ou en liberté, quel que soit l'enclos. */
    List<Mount> findLeftInParks(CharacterId owner);

    /** Les enclos où des dragodindes sont en liberté. */
    Set<Integer> findParksInUse();

    /** Une dragodinde neuve, niveau 1, au nom par défaut, à cet endroit (hors étable et enclos). */
    Mount create(CharacterId owner, MountModel model, Gender gender, MountPlace place);

    void update(Mount mount);

    void delete(MountId id);

    /** Part de son expérience de combat qu'il donne à sa dragodinde. */
    ExperienceShare experienceShare(CharacterId owner);

    void saveExperienceShare(CharacterId owner, ExperienceShare share);
}
