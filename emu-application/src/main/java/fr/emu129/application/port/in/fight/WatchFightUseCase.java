package fr.emu129.application.port.in.fight;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.domain.character.CharacterId;

/** Regarder les combats des autres joueurs, sans y prendre part. */
public interface WatchFightUseCase {

    /** Regarder ce combat de sa carte. */
    WatchResult watch(CharacterId characterId, int fightId);

    /** Regarder le combat de ce joueur, s'il se bat sur la même carte. */
    WatchResult watchPlayer(CharacterId characterId, CharacterId fighterId);

    /** Un combattant ferme son combat aux spectateurs, ou le rouvre ; ceux qui regardaient s'en vont. */
    void toggleSpectators(CharacterId characterId);

    /** Les combats de la carte du joueur. */
    List<FightSummary> fightsAround(CharacterId characterId);

    /** Les combattants d'un combat de la carte du joueur ; vide s'il n'existe pas. */
    Optional<FightMembers> membersOf(CharacterId characterId, int fightId);

    enum WatchResult {
        WATCHING,
        /** Pas encore commencé, déjà fini, fermé aux spectateurs, ou le joueur est occupé. */
        REFUSED,
        /** Le combat est sur une autre carte. */
        ELSEWHERE
    }

    /** @param startedAt début du combat ; vide pendant le placement */
    record FightSummary(int fightId, Optional<Instant> startedAt, TeamSummary challengers, TeamSummary defenders) {
        public FightSummary {
            Objects.requireNonNull(startedAt, "startedAt");
            Objects.requireNonNull(challengers, "challengers");
            Objects.requireNonNull(defenders, "defenders");
        }
    }

    record TeamSummary(boolean monsters, int size) {
    }

    record FightMembers(int fightId, List<Member> challengers, List<Member> defenders) {
        public FightMembers {
            challengers = List.copyOf(challengers);
            defenders = List.copyOf(defenders);
        }
    }

    /**
     * Un combattant de la liste.
     *
     * @param name      nom du joueur ; vide pour un monstre
     * @param monsterId espèce du monstre ; vide pour un joueur
     */
    record Member(String name, OptionalInt monsterId, int level) {
        public Member {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(monsterId, "monsterId");
        }
    }
}
