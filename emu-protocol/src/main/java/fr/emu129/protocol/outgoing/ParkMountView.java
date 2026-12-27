package fr.emu129.protocol.outgoing;

import java.util.Objects;

/** Une dragodinde en liberté dans l'enclos de la carte, dans GM. */
public record ParkMountView(int cellId, int orientation, long id, String name, int scale, String ownerName, int level,
                            int modelId) implements ActorView {

    static final int PARK_MOUNT_TYPE = -9;
    /** Sprite des dragodindes ; la race lui donne ses couleurs. */
    static final int GFX = 7002;

    public ParkMountView {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(ownerName, "ownerName");
    }

    /** cellule;orientation;0;id;nom;-9;apparence^taille;propriétaire;niveau;race. */
    @Override
    public void appendTo(StringBuilder entry) {
        entry.append(cellId).append(';').append(orientation).append(";0;").append(id)
                .append(';').append(name)
                .append(';').append(PARK_MOUNT_TYPE)
                .append(';').append(GFX).append('^').append(scale)
                .append(';').append(ownerName)
                .append(';').append(level)
                .append(';').append(modelId);
    }
}
