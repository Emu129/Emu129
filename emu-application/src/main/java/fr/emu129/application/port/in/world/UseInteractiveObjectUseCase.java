package fr.emu129.application.port.in.world;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.world.InteractiveObjectFrame;

/**
 * Se servir des objets du décor (GA500 cellule;compétence) : puits, sources, statues de classe… Les
 * zaaps et les maisons ont leur propre cas d'usage ({@link UseZaapUseCase}, HouseUseCase).
 */
public interface UseInteractiveObjectUseCase {

    InteractionResult use(CharacterId characterId, int cellId, int skillId);

    /**
     * Touche un objet du décor qui n'a pas de menu : un passage, une statue, un champignon qui cache un levier.
     *
     * @return {@link Reason#NO_SUCH_OBJECT} s'il ne s'y passe rien
     */
    InteractionResult touch(CharacterId characterId, int cellId);

    /** Les cellules de sa carte qui se traversent, ou non, autrement que ne le disent les données de la carte. */
    List<Passage> passagesAround(CharacterId characterId);

    /** Les objets de sa carte qui ne sont pas dans leur état normal (puits vides…). */
    List<ObjectFrame> objectsAround(CharacterId characterId);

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

    /** Le joueur est envoyé ailleurs (statue de classe, passage), parfois avec une cinématique. */
    record Teleported(TeleportResult.Teleported teleported, OptionalInt cinematicId) implements InteractionResult {
        public Teleported {
            Objects.requireNonNull(teleported, "teleported");
            Objects.requireNonNull(cinematicId, "cinematicId");
        }

        public Teleported(TeleportResult.Teleported teleported) {
            this(teleported, OptionalInt.empty());
        }
    }

    /** Une poubelle s'ouvre, dans la même fenêtre que le coffre en banque. */
    record ChestOpened(Bank content) implements InteractionResult {
        public ChestOpened {
            Objects.requireNonNull(content, "content");
        }
    }

    /** Un monstre sort de l'objet et attaque. */
    record FightRequested(SummonedMonster monster) implements InteractionResult {
        public FightRequested {
            Objects.requireNonNull(monster, "monster");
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
        /** Il manque au joueur un objet que le passage demande. */
        TOLL_REQUIRED,
        /** Compétence que le serveur ne sait pas encore faire. */
        NOT_SUPPORTED
    }

    record Passage(int cellId, boolean open) {
    }

    record ObjectFrame(int cellId, InteractiveObjectFrame frame) {
        public ObjectFrame {
            Objects.requireNonNull(frame, "frame");
        }
    }
}
