package fr.emu129.domain.world;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Title;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.mount.MountLook;

/**
 * Un personnage tel que les autres le voient sur la carte : qui il est, sur quelle cellule, tourné vers où,
 * ce qu'il porte de visible, la race de la dragodinde qu'il chevauche (vide s'il est à pied) et l'allure que lui
 * a donnée un maître du jeu, et le titre qu'il porte.
 */
public record MapActor(PlayerCharacter character, Orientation orientation, Accessories accessories,
                       Optional<MountLook> mount, Appearance appearance, Optional<Title> title) {

    public MapActor {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(orientation, "orientation");
        Objects.requireNonNull(accessories, "accessories");
        Objects.requireNonNull(mount, "mount");
        Objects.requireNonNull(appearance, "appearance");
        Objects.requireNonNull(title, "title");
    }

    /** Sans titre. */
    public MapActor(PlayerCharacter character, Orientation orientation, Accessories accessories,
                    Optional<MountLook> mount, Appearance appearance) {
        this(character, orientation, accessories, mount, appearance, Optional.empty());
    }

    public MapActor(PlayerCharacter character, Orientation orientation, Accessories accessories,
                    Optional<MountLook> mount) {
        this(character, orientation, accessories, mount, Appearance.NORMAL);
    }

    public MapActor(PlayerCharacter character, Orientation orientation, Accessories accessories) {
        this(character, orientation, accessories, Optional.empty());
    }

    public MapActor(PlayerCharacter character, Orientation orientation) {
        this(character, orientation, Accessories.NONE);
    }

    public int cellId() {
        return character.position().cellId();
    }
}
