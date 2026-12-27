package fr.emu129.application.port.in.game;

public sealed interface RollDiceResult {

    /** Le résultat est parti aux joueurs du canal. */
    record Rolled(int total) implements RollDiceResult {
    }

    /** Demande refusée, avec la limite à dire au joueur. */
    record Refused(Reason reason, int limit) implements RollDiceResult {
    }

    /** Canal fermé à ce joueur, ou joueur hors jeu. */
    record Unavailable() implements RollDiceResult {
    }

    enum Reason {
        TOO_FEW_DICE,
        TOO_MANY_DICE,
        TOO_FEW_FACES,
        TOO_MANY_FACES,
        /** La limite est le nombre de secondes à attendre. */
        TOO_SOON
    }
}
