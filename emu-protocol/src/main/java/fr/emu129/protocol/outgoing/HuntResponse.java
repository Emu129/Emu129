package fr.emu129.protocol.outgoing;

import java.util.Objects;
import java.util.Optional;

/** Les traques : qui le joueur chasse, et où en est sa recherche d'une cible. */
public sealed interface HuntResponse extends ServerMessage {

    /** États de la recherche, avec les noms que le client attend. */
    enum Status {
        NOT_IN_MATCHMAKING, WAITING_FOR_TARGET, WAITING_FOR_START_CONFIRMATION,
        WAITING_FOR_START_CONFIRMATION_TIMEOUT, PLAYER_LEFT_MATCHMAKING, HUNT_STARTED
    }

    /** L'issue de sa traque précédente, que rappelle l'annonce d'une nouvelle cible ; dans l'ordre du client. */
    enum LastResult { NONE, WON, LOST }

    /** GIhI personnage : le menu d'agression du client marque ce joueur « (Traque) » ; vide s'il ne chasse personne. */
    record Target(Optional<Long> characterId) implements HuntResponse {

        public Target {
            Objects.requireNonNull(characterId, "characterId");
        }

        @Override
        public String encode() {
            return "GIhI" + characterId.map(String::valueOf).orElse("");
        }
    }

    /** GIhS avant|après|issue précédente : le tchat du client annonce le changement. */
    record SearchChanged(Status before, Status after, LastResult lastResult) implements HuntResponse {

        public SearchChanged {
            Objects.requireNonNull(before, "before");
            Objects.requireNonNull(after, "after");
            Objects.requireNonNull(lastResult, "lastResult");
        }

        @Override
        public String encode() {
            return "GIhS" + before + '|' + after + '|' + lastResult.ordinal();
        }
    }
}
