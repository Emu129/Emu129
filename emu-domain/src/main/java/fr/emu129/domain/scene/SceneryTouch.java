package fr.emu129.domain.scene;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.world.MapPosition;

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

    /** Une bougie spectrale qu'on éteint : elle laisse une relique, une seule à la fois, et ramène à l'entrée. */
    record RelicCandle(int relicTemplateId, MapPosition destination) implements SceneryTouch {
        public RelicCandle {
            Objects.requireNonNull(destination, "destination");
        }
    }

    /**
     * Un lieu qu'une quête demande d'observer ou de toucher, et qui peut accorder un don.
     *
     * @param objectiveId objectif de quête qu'il remplit ; vide pour aucun
     * @param giftIds     dons dont il accorde un seul, au hasard ; vide pour aucun
     */
    record Shrine(OptionalInt objectiveId, List<Integer> giftIds) implements SceneryTouch {
        public Shrine {
            Objects.requireNonNull(objectiveId, "objectiveId");
            giftIds = List.copyOf(giftIds);
        }
    }

    /** Un monstre en sort et attaque. */
    record Fight(SummonedMonster monster) implements SceneryTouch {
        public Fight {
            Objects.requireNonNull(monster, "monster");
        }
    }
}
