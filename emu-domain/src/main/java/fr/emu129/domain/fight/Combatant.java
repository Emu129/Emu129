package fr.emu129.domain.fight;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.guild.TaxCollectorName;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.mount.MountLook;

/** Qui se cache derrière un combattant : ce qu'il faut au client pour le dessiner. */
public sealed interface Combatant {

    /** Son apparence de base, celle qu'il retrouve quand un sort qui le change s'arrête. */
    default int gfxId() {
        return switch (this) {
            case Player player -> player.skin();
            case Monster monster -> monster.monster().gfxId();
            case Collector collector -> TaxCollector.GFX;
        };
    }

    /** Son nom ; vide pour un percepteur, que le client nomme lui-même. */
    default String shownName() {
        return switch (this) {
            case Player player -> player.character().name().value();
            case Monster monster -> monster.monster().name();
            case Collector _ -> "";
        };
    }

    /**
     * Un personnage de joueur, avec les objets visibles qu'il porte.
     *
     * @param mount  dragodinde qu'il chevauche ; vide s'il combat à pied
     * @param weapon arme portée ; vide s'il frappe à mains nues
     * @param look   dessin de l'incarnation que lui donne son arme ; vide pour le sien
     * @param role   le monstre qu'il incarne le temps d'un combat, avec ses sorts ; vide s'il reste lui-même
     * @param colors couleurs qu'on lui voit : les siennes, sauf s'il a attrapé la rosissure
     */
    record Player(PlayerCharacter character, Accessories accessories, Optional<MountLook> mount,
                  Optional<Weapon> weapon, Gear gear, OptionalInt look, Optional<SummonedMonster> role,
                  Colors colors)
            implements Combatant {
        public Player {
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(accessories, "accessories");
            Objects.requireNonNull(mount, "mount");
            Objects.requireNonNull(weapon, "weapon");
            Objects.requireNonNull(gear, "gear");
            Objects.requireNonNull(look, "look");
            Objects.requireNonNull(role, "role");
            Objects.requireNonNull(colors, "colors");
        }

        public Player(PlayerCharacter character, Accessories accessories, Optional<MountLook> mount,
                      Optional<Weapon> weapon, Gear gear, OptionalInt look) {
            this(character, accessories, mount, weapon, gear, look, Optional.empty(), character.colors());
        }

        /** Sous ses propres traits. */
        public Player(PlayerCharacter character, Accessories accessories, Optional<MountLook> mount,
                      Optional<Weapon> weapon, Gear gear) {
            this(character, accessories, mount, weapon, gear, OptionalInt.empty());
        }

        public Player(PlayerCharacter character, Accessories accessories, Optional<MountLook> mount,
                      Optional<Weapon> weapon) {
            this(character, accessories, mount, weapon, Gear.NONE);
        }

        public Player(PlayerCharacter character, Accessories accessories, Optional<MountLook> mount) {
            this(character, accessories, mount, Optional.empty());
        }

        public Player(PlayerCharacter character, Accessories accessories) {
            this(character, accessories, Optional.empty());
        }

        /** Le même joueur dans la peau de ce monstre : à pied, et sans rien de ce qu'il porte. */
        public Player playing(SummonedMonster monster, int gfxId) {
            return new Player(character, Accessories.NONE, Optional.empty(), Optional.empty(), Gear.NONE,
                    OptionalInt.of(gfxId), Optional.of(monster), colors);
        }

        /** Le même joueur, vu dans ces couleurs. */
        public Player tinted(Colors shown) {
            return new Player(character, accessories, mount, weapon, gear, look, role, shown);
        }

        /** Son dessin. */
        public int skin() {
            return look.orElse(character.skin());
        }

        public boolean riding() {
            return mount.isPresent();
        }
    }

    /** Un percepteur de guilde : il combat seul, comme un monstre. */
    record Collector(TaxCollectorName name) implements Combatant {
        public Collector {
            Objects.requireNonNull(name, "name");
        }
    }

    /** Un monstre, à l'un de ses grades. */
    record Monster(MonsterTemplate monster, int grade) implements Combatant {
        public Monster {
            Objects.requireNonNull(monster, "monster");
        }
    }
}
