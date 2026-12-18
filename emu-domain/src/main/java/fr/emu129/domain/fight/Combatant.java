package fr.emu129.domain.fight;

import java.util.Objects;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.monster.MonsterTemplate;

/** Qui se cache derrière un combattant : ce qu'il faut au client pour le dessiner. */
public sealed interface Combatant {

    /** Son apparence de base, celle qu'il retrouve quand un sort qui le change s'arrête. */
    default int gfxId() {
        return switch (this) {
            case Player player -> player.character().skin();
            case Monster monster -> monster.monster().gfxId();
        };
    }

    /** Un personnage de joueur, avec les objets visibles qu'il porte. */
    record Player(PlayerCharacter character, Accessories accessories) implements Combatant {
        public Player {
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(accessories, "accessories");
        }
    }

    /** Un monstre, à l'un de ses grades. */
    record Monster(MonsterTemplate monster, int grade) implements Combatant {
        public Monster {
            Objects.requireNonNull(monster, "monster");
        }
    }
}
