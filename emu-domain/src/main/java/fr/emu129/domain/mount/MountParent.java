package fr.emu129.domain.mount;

import java.util.Objects;
import java.util.Set;

/** Ce qu'un parent transmet à ses petits. */
public record MountParent(int race, Ancestry ancestry, Set<MountAbility> abilities) {

    public MountParent {
        Objects.requireNonNull(ancestry, "ancestry");
        abilities = Set.copyOf(abilities);
    }

    public static MountParent of(Mount mount) {
        return new MountParent(mount.model().id(), mount.breeding().ancestry(), mount.abilities());
    }

    boolean has(MountAbility ability) {
        return abilities.contains(ability);
    }
}
