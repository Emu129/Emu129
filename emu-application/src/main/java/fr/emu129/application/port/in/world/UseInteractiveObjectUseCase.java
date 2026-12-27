package fr.emu129.application.port.in.world;

import java.util.List;
import java.util.Objects;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.InteractiveObjectFrame;

/**
 * Se servir des objets du décor (GA500 cellule;compétence) : puits, sources, portes de maisons, statues de
 * classe… Les zaaps ont leur propre cas d'usage ({@link UseZaapUseCase}).
 */
public interface UseInteractiveObjectUseCase {

    InteractionResult use(CharacterId characterId, int cellId, int skillId);

    /** Ce que le joueur doit savoir des objets de sa carte en y arrivant. */
    ObjectsOnMap objectsAround(CharacterId characterId);

    sealed interface InteractionResult {
    }

    /** L'action a commencé ; elle se termine toute seule au bout de durationMillis. */
    record Started(int durationMillis) implements InteractionResult {
    }

    /** La fenêtre de fabrication d'un atelier s'ouvre, avec ce nombre de cases. */
    record WorkshopOpened(int skillId, int slots) implements InteractionResult {
    }

    /** La liste des artisans s'ouvre, pour ces métiers. */
    record CrafterBookOpened(List<Integer> jobIds) implements InteractionResult {
        public CrafterBookOpened {
            jobIds = List.copyOf(jobIds);
        }
    }

    /** Le joueur a retrouvé toute sa vie (source de jouvence, marmite). */
    record Healed(int points) implements InteractionResult {
    }

    /** Le joueur est envoyé ailleurs (entrer dans une maison, statue de classe). */
    record Teleported(TeleportResult.Teleported teleported) implements InteractionResult {
        public Teleported {
            Objects.requireNonNull(teleported, "teleported");
        }
    }

    record Refused(Reason reason) implements InteractionResult {
        public Refused {
            Objects.requireNonNull(reason, "reason");
        }
    }

    enum Reason {
        NOT_IN_GAME,
        /** Pas d'objet sur la cellule, ou la compétence ne s'exerce pas sur cet objet. */
        NO_SUCH_OBJECT,
        /** Compétence d'un métier que le personnage n'exerce pas, ou pas à un niveau suffisant. */
        JOB_REQUIRED,
        /** Il exerce le métier mais n'en porte pas l'outil. */
        TOOL_REQUIRED,
        /** L'objet sert déjà, ou il est vide. */
        OBJECT_BUSY,
        /** Réservé aux personnages débutants. */
        LEVEL_TOO_HIGH,
        /** Plus accessible au-delà du niveau 15. */
        INCARNAM_CLOSED,
        /** Maison dont l'intérieur n'est pas relié au reste du monde. */
        HOUSE_CLOSED,
        /** Compétence que le serveur ne sait pas encore faire. */
        NOT_SUPPORTED
    }

    /**
     * @param frames  objets qui ne sont pas dans leur état normal (puits vides…)
     * @param houseIds maisons dont une porte est sur la carte
     */
    record ObjectsOnMap(List<ObjectFrame> frames, List<Integer> houseIds) {

        public static final ObjectsOnMap NOTHING = new ObjectsOnMap(List.of(), List.of());

        public ObjectsOnMap {
            frames = List.copyOf(frames);
            houseIds = List.copyOf(houseIds);
        }
    }

    record ObjectFrame(int cellId, InteractiveObjectFrame frame) {
        public ObjectFrame {
            Objects.requireNonNull(frame, "frame");
        }
    }
}
