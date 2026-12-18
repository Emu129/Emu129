package fr.emu129.domain.mount;

import java.util.Objects;

import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.Level;

/**
 * Une dragodinde telle que le joueur la consulte, avec les paliers d'expérience de son niveau.
 *
 * @param experienceCeiling expérience du niveau suivant, -1 au niveau maximal
 */
public record MountSheet(Mount mount, long experienceFloor, long experienceCeiling) {

    public MountSheet {
        Objects.requireNonNull(mount, "mount");
    }

    public static MountSheet of(Mount mount, ExperienceTable table) {
        long ceiling = mount.level() >= Mount.MAX_LEVEL ? -1 : table.ceilingOf(new Level(mount.level()));
        return new MountSheet(mount, table.floorOf(new Level(mount.level())), ceiling);
    }
}
