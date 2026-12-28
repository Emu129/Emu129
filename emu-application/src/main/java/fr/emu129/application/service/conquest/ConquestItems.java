package fr.emu129.application.service.conquest;

import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;

/** Les objets de la conquête : prisme, rappel prismatique et potions de village. Le joueur apprend tout refus. */
public interface ConquestItems {

    /** Un monde sans conquête : ces objets ne servent à rien. */
    ConquestItems NONE = new ConquestItems() {
        @Override
        public boolean place(CharacterId characterId) {
            return false;
        }

        @Override
        public Optional<MapPosition> nearestPrismOf(CharacterId characterId) {
            return Optional.empty();
        }

        @Override
        public Optional<MapPosition> arrivalIn(CharacterId characterId, int villageId) {
            return Optional.empty();
        }
    };

    /** Pose un prisme là où il se tient ; faux s'il ne le peut pas. */
    boolean place(CharacterId characterId);

    /** Le prisme de son camp le plus proche, sur la même terre s'il y en a un. */
    Optional<MapPosition> nearestPrismOf(CharacterId characterId);

    /** Où mène la potion d'un village, si son camp le tient. */
    Optional<MapPosition> arrivalIn(CharacterId characterId, int villageId);
}
