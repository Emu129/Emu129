package fr.emu129.domain.world;

import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.domain.monster.SummonedMonster;

/** Ce que déclenche un objet du décor sans menu, quand un joueur vient le toucher. */
public sealed interface SceneryTouch {

    /**
     * Il emmène ailleurs.
     *
     * @param passage     où il mène, et ce qu'il prend au joueur pour le laisser passer
     * @param cinematicId cinématique que joue le client pendant le trajet
     */
    record Travel(Teleporter passage, OptionalInt cinematicId) implements SceneryTouch {
        public Travel {
            Objects.requireNonNull(passage, "passage");
            Objects.requireNonNull(cinematicId, "cinematicId");
        }
    }

    /** Il ramène le joueur à sa position de sauvegarde. */
    record ReturnToSavedPosition() implements SceneryTouch {
    }

    /** Un socle apprend une attitude à qui le touche. */
    record TeachEmote(int emoteId) implements SceneryTouch {
        public TeachEmote {
            if (emoteId <= 0) {
                throw new IllegalArgumentException("Invalid emote: " + emoteId);
            }
        }
    }

    /** Un monstre en sort et attaque. */
    record Fight(SummonedMonster monster) implements SceneryTouch {
        public Fight {
            Objects.requireNonNull(monster, "monster");
        }
    }
}
