package fr.emu129.domain.mount;

/**
 * La dragodinde chevauchée telle que les autres joueurs la voient : sa race et, si elle est caméléone, le fait
 * qu'elle prend les couleurs de son cavalier.
 */
public record MountLook(int modelId, boolean chameleon) {

    public MountLook {
        if (modelId <= 0) {
            throw new IllegalArgumentException("Invalid mount model " + modelId);
        }
    }

    public static MountLook of(Mount mount) {
        return new MountLook(mount.model().id(), mount.has(MountAbility.CHAMELEON));
    }
}
