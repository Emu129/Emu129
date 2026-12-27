package fr.emu129.application.port.in.social;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.PlayerCharacter;

/** Le mariage de deux personnages : la cérémonie devant le prêtre, puis ce que la fenêtre des amis leur permet. */
public interface MarriageUseCase {

    /**
     * Répond au prêtre qui demande à ce personnage s'il veut épouser l'autre. Sans effet si le prêtre ne lui demande
     * rien.
     */
    void answerPriest(CharacterId characterId, boolean accepted);

    /** Son conjoint, tel que le montre la fenêtre des amis ; vide s'il n'est pas marié. */
    Optional<Spouse> spouseOf(CharacterId characterId);

    /** Rejoint son conjoint, s'il n'est pas trop loin. */
    Joining joinSpouse(CharacterId characterId);

    /** Suit son conjoint à la boussole, ou arrête de le suivre. */
    void followSpouse(CharacterId characterId, boolean following);

    /** Ce personnage arrive sur une carte : la boussole de son conjoint le suit. */
    void arrived(CharacterId characterId);

    /** Ce personnage quitte le jeu : la cérémonie en cours s'arrête. */
    void leaveGame(CharacterId characterId);

    /**
     * @param presence  où il est ; vide s'il n'est pas en jeu
     * @param followed  vrai si sa boussole le suit
     */
    record Spouse(PlayerCharacter character, Optional<Presence> presence, boolean followed) {
        public Spouse {
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(presence, "presence");
        }
    }

    record Presence(int mapId, boolean fighting) {
    }

    /** Ce qu'il advient de qui veut rejoindre son conjoint. */
    sealed interface Joining {

        record Joined() implements Joining {
        }

        record NotMarried() implements Joining {
        }

        /** Il porte trop pour bouger. */
        record Overloaded() implements Joining {
        }

        /** Le conjoint n'est pas en jeu. */
        record SpouseAway(Gender spouse) implements Joining {
        }

        /** Trop loin, en combat, mort, ou sur une carte que l'on ne rejoint pas ainsi. */
        record Impossible(Gender spouse) implements Joining {
        }
    }
}
