package fr.emu129.domain.fight.challenge;

/** Ce que les joueurs doivent apprendre d'un challenge en cours de combat. */
public sealed interface ChallengeUpdate {

    ChallengeType type();

    /** Une (nouvelle) cible est désignée : le client la marque d'un drapeau. */
    record TargetDesignated(ChallengeType type, long fighterId, int cellId) implements ChallengeUpdate {
    }

    record Succeeded(ChallengeType type) implements ChallengeUpdate {
    }

    record Failed(ChallengeType type) implements ChallengeUpdate {
    }
}
