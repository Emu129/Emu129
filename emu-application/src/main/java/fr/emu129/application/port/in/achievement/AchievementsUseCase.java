package fr.emu129.application.port.in.achievement;

import java.util.OptionalInt;

import fr.emu129.domain.character.CharacterId;

/** Les succès d'un personnage, et les récompenses qu'ils lui donnent. */
public interface AchievementsUseCase {

    /**
     * Où il en est, à l'entrée en jeu. Ce qu'il est déjà (niveau, métiers, quêtes finies) compte aussitôt, même s'il
     * l'est devenu avant que le serveur ne suive les succès.
     */
    AchievementOverview overview(CharacterId characterId);

    /** Reçoit la récompense de ce succès, ou de tous ceux qui en attendent une si vide. */
    ClaimResult claim(CharacterId characterId, OptionalInt achievementId);

    enum ClaimResult {
        CLAIMED,
        /** Rien à recevoir. */
        NOTHING,
        /** Pas pendant un combat. */
        FIGHTING,
        /** Il a verrouillé son expérience : elle serait perdue. */
        EXPERIENCE_LOCKED
    }
}
