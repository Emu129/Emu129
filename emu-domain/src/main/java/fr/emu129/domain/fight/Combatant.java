package fr.emu129.domain.fight;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.mount.MountLook;

/** Qui se cache derrière un combattant : ce qu'il faut au client pour le dessiner. */
public sealed interface Combatant {

    /** Son apparence de base, celle qu'il retrouve quand un sort qui le change s'arrête. */
    default int gfxId() {
        return switch (this) {
            case Player player -> player.character().skin();
            case Monster monster -> monster.monster().gfxId();
        };
    }

    /**
     * Un personnage de joueur, avec les objets visibles qu'il porte.
     *
     * @param mount dragodinde qu'il chevauche ; vide s'il combat à pied
     */
    record Player(PlayerCharacter character, Accessories accessories, Optional<MountLook> mount) implements Combatant {
        public Player {
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(accessories, "accessories");
            Objects.requireNonNull(mount, "mount");
        }

        public Player(PlayerCharacter character, Accessories accessories) {
            this(character, accessories, Optional.empty());
        }

        public boolean riding() {
            return mount.isPresent();
        }
    }

    /** Un monstre, à l'un de ses grades. */
    record Monster(MonsterTemplate monster, int grade) implements Combatant {
        public Monster {
            Objects.requireNonNull(monster, "monster");
        }
    }
}
