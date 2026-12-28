package fr.emu129.application.port.in.social;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.domain.character.CharacterId;

/** Se dire absent ou invisible, jusqu'à la déconnexion, et demander où se trouve un joueur. */
public interface AvailabilityUseCase {

    /** Se dit absent, ou de retour s'il l'était. @return s'il est désormais absent */
    boolean toggleAway(CharacterId characterId);

    /** Devient invisible pour ceux qui ne sont pas ses amis, ou redevient visible. @return s'il est invisible */
    boolean toggleInvisible(CharacterId characterId);

    boolean isAway(CharacterId characterId);

    /**
     * @param name personnage, ou pseudo d'un compte précédé de « * » ; vide pour soi-même
     * @return vide si ce joueur n'est pas en jeu, ou s'il est invisible à celui qui demande
     */
    Optional<Whereabouts> whoIs(CharacterId characterId, String name);

    /** @param areaId zone où il se trouve, connue pour soi et pour ses amis réciproques seulement */
    record Whereabouts(String accountNickname, String characterName, boolean fighting, OptionalInt areaId) {

        public Whereabouts {
            Objects.requireNonNull(accountNickname, "accountNickname");
            Objects.requireNonNull(characterName, "characterName");
            Objects.requireNonNull(areaId, "areaId");
        }
    }
}
