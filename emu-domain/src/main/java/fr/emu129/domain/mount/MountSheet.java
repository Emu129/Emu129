package fr.emu129.domain.mount;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.Level;

/**
 * Une dragodinde telle que le joueur la consulte, avec les paliers d'expérience de son niveau.
 *
 * @param experienceCeiling expérience du niveau suivant, -1 au niveau maximal
 * @param usedPods          poids des objets qu'elle porte
 * @param pregnantHours     heure de gestation en cours, à partir de 1 ; zéro si elle n'est pas pleine
 */
public record MountSheet(Mount mount, long experienceFloor, long experienceCeiling, int usedPods,
                         int pregnantHours) {

    public MountSheet {
        Objects.requireNonNull(mount, "mount");
    }

    /** Elle ne porte rien. */
    public MountSheet(Mount mount, long experienceFloor, long experienceCeiling) {
        this(mount, experienceFloor, experienceCeiling, 0, 0);
    }

    public MountSheet carrying(int pods) {
        return new MountSheet(mount, experienceFloor, experienceCeiling, pods, pregnantHours);
    }

    /** Avec les heures de sa gestation à cet instant. */
    public MountSheet at(Instant now) {
        return new MountSheet(mount, experienceFloor, experienceCeiling, usedPods, mount.breeding().pregnancy()
                .map(pregnancy -> Math.max(0, Math.toIntExact(Duration.between(pregnancy.since(), now).toHours())) + 1)
                .orElse(0));
    }

    public static MountSheet of(Mount mount, ExperienceTable table) {
        long ceiling = mount.level() >= Mount.MAX_LEVEL ? -1 : table.ceilingOf(new Level(mount.level()));
        return new MountSheet(mount, table.floorOf(new Level(mount.level())), ceiling);
    }
}
