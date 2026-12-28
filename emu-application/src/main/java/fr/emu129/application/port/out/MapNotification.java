package fr.emu129.application.port.out;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.item.GroundItem;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.scene.MapActor;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.InteractiveObjectFrame;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.ReadableDocument;

/** Ce qui change sur la carte du joueur : personnages, habitants, objets, passages. */
public sealed interface MapNotification extends GameNotification {

    /** Un personnage apparaît sur la carte. */
    record PlayerAppeared(MapActor actor) implements MapNotification {
        public PlayerAppeared {
            Objects.requireNonNull(actor, "actor");
        }
    }

    /** Un personnage commence à se déplacer sur la carte. */
    record PlayerMoving(CharacterId characterId, MovementPath path) implements MapNotification {
        public PlayerMoving {
            Objects.requireNonNull(characterId, "characterId");
            Objects.requireNonNull(path, "path");
        }
    }

    /** Un groupe de monstres se promène sur la carte. */
    record MonsterGroupMoving(int actorId, MovementPath path) implements MapNotification {
        public MonsterGroupMoving {
            Objects.requireNonNull(path, "path");
        }
    }

    /** Des PNJ ou des groupes de monstres apparaissent sur la carte. */
    record InhabitantsAppeared(List<Npc> npcs, List<MonsterGroup> monsterGroups) implements MapNotification {
        public InhabitantsAppeared {
            npcs = List.copyOf(npcs);
            monsterGroups = List.copyOf(monsterGroups);
        }
    }

    /** Un PNJ ou un groupe de monstres quitte la carte. */
    record InhabitantRemoved(int actorId) implements MapNotification {
    }

    /** Un personnage quitte la carte. */
    record PlayerDisappeared(CharacterId characterId) implements MapNotification {
        public PlayerDisappeared {
            Objects.requireNonNull(characterId, "characterId");
        }
    }

    /**
     * Un personnage se sert d'un objet du décor (puiser, couper…) : il s'anime pendant durationMillis.
     *
     * @param animation animation du personnage, numérotée comme dans le client ; vide : celle de l'outil qu'il
     *                  porte (récoltes)
     */
    record InteractiveObjectUsed(CharacterId characterId, int cellId, int durationMillis, OptionalInt animation)
            implements MapNotification {
        public InteractiveObjectUsed {
            Objects.requireNonNull(characterId, "characterId");
            Objects.requireNonNull(animation, "animation");
        }

        public InteractiveObjectUsed(CharacterId characterId, int cellId, int durationMillis, int animation) {
            this(characterId, cellId, durationMillis, OptionalInt.of(animation));
        }
    }

    /** Un objet du décor change d'image (puits qui se vide, se remplit) ; usable : on peut cliquer dessus. */
    record InteractiveObjectChanged(int cellId, InteractiveObjectFrame frame, boolean usable)
            implements MapNotification {
        public InteractiveObjectChanged {
            Objects.requireNonNull(frame, "frame");
        }
    }

    /** Des portes de la carte s'ouvrent ou se ferment : ces cellules se traversent (open), ou ne se traversent plus. */
    record PassagesChanged(List<Integer> cellIds, boolean open) implements MapNotification {
        public PassagesChanged {
            cellIds = List.copyOf(cellIds);
        }
    }

    /** Un personnage se tourne. */
    record DirectionChanged(CharacterId characterId, Orientation orientation) implements MapNotification {
        public DirectionChanged {
            Objects.requireNonNull(characterId, "characterId");
            Objects.requireNonNull(orientation, "orientation");
        }
    }

    /** L'action est interdite sur la carte où se trouve le joueur (potion de rappel en donjon…). */
    record ForbiddenOnMap() implements MapNotification {
    }

    /** Un personnage de la carte lance une fée d'artifice sur une cellule. */
    record FireworkLaunched(CharacterId characterId, int cellId, int gfx, int size) implements MapNotification {
        public FireworkLaunched {
            Objects.requireNonNull(characterId, "characterId");
        }
    }

    /** Un personnage de la carte change d'objets visibles. */
    record AccessoriesChanged(CharacterId characterId, Accessories accessories) implements MapNotification {
        public AccessoriesChanged {
            Objects.requireNonNull(characterId, "characterId");
            Objects.requireNonNull(accessories, "accessories");
        }
    }

    /** Un personnage de la carte change d'allure (MORPH, SIZE) : tous le redessinent. */
    record AppearanceChanged(MapActor actor) implements MapNotification {
        public AppearanceChanged {
            Objects.requireNonNull(actor, "actor");
        }
    }

    /**
     * Un personnage de la carte change de nom ou de titre : tous le retirent puis l'ajoutent de nouveau, car le
     * client ne relit ni l'un ni l'autre sur un personnage déjà affiché.
     */
    record PlayerRedrawn(MapActor actor) implements MapNotification {
        public PlayerRedrawn {
            Objects.requireNonNull(actor, "actor");
        }
    }

    /**
     * Le client du joueur recharge son personnage comme à la sélection (ASK, sorts, panoplies…), puis recrée son
     * contexte de jeu : c'est le seul moyen de lui faire relire son propre nom.
     */
    record CharacterReloaded() implements MapNotification {
    }

    /** Le joueur se retrouve sur une autre carte (maître du jeu, potion, maison…) : son client doit la charger. */
    record TeleportedAway(CharacterId characterId, GameMap map) implements MapNotification {
        public TeleportedAway {
            Objects.requireNonNull(characterId, "characterId");
            Objects.requireNonNull(map, "map");
        }
    }

    /** Le joueur vient de mémoriser le zaap de la carte. */
    record ZaapDiscovered() implements MapNotification {
    }

    /** Un livre, un avis ou un panneau s'ouvre à l'écran. */
    record DocumentOpened(ReadableDocument document) implements MapNotification {
        public DocumentOpened {
            Objects.requireNonNull(document, "document");
        }
    }

    /** Un joueur de la carte est passé en mode marchand. */
    record MerchantAppeared(MapActor merchant) implements MapNotification {
        public MerchantAppeared {
            Objects.requireNonNull(merchant, "merchant");
        }
    }

    /** Des objets sont posés au sol. */
    record GroundItemsShown(List<GroundItem> items) implements MapNotification {
        public GroundItemsShown {
            items = List.copyOf(items);
        }
    }

    /** Ce qui était au sol sur cette cellule n'y est plus. */
    record GroundItemGone(int cellId) implements MapNotification {
    }
}
