package fr.emu129.application.service.house;

import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.HouseDoor;

/** La fenêtre de vente ou de code qu'un joueur a sous les yeux, et la carte où il l'a ouverte. */
sealed interface PendingWindow {

    int mapId();

    /** Il lit l'écriteau de la maison. */
    record Sale(int mapId, int houseId) implements PendingWindow {
    }

    /** Il cherche le code de cette porte. */
    record DoorUnlocking(HouseDoor door) implements PendingWindow {
        @Override
        public int mapId() {
            return door.door().mapId();
        }
    }

    /** Il choisit le code de sa maison. */
    record DoorLocking(int mapId, int houseId) implements PendingWindow {
    }

    /** Il cherche le code de ce coffre. */
    record ChestUnlocking(MapPosition chest) implements PendingWindow {
        @Override
        public int mapId() {
            return chest.mapId();
        }
    }

    /** Il choisit le code de ce coffre. */
    record ChestLocking(MapPosition chest) implements PendingWindow {
        @Override
        public int mapId() {
            return chest.mapId();
        }
    }
}
