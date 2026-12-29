package fr.emu129.application.port.in.community;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import fr.emu129.domain.account.AccountId;

/**
 * La page publique d'un personnage, que son joueur peut masquer. Elle ne dit ni son compte, ni ses kamas, ni son
 * inventaire, ni où il est, ni s'il joue.
 */
public interface CharacterProfileUseCase {

    /** Vide si le personnage n'existe pas, si sa page est masquée ou si c'est celui d'un maître du jeu. */
    Optional<Profile> profile(String name);

    /** Les personnages de ce compte qui peuvent avoir une page. */
    List<OwnProfile> own(AccountId account);

    /** @return faux si ce compte n'a pas de personnage de ce nom */
    boolean hide(AccountId account, String name, boolean hidden);

    /**
     * @param colors            ses trois couleurs, -1 pour celle de sa classe
     * @param points            ses points de succès
     * @param achievements      combien de succès il a obtenus
     * @param achievementCount  combien il en existe
     * @param lastAchievements  les derniers obtenus, du plus récent au plus ancien
     */
    record Profile(CharacterView character, long experience, List<Integer> colors, List<Equipped> equipment,
                   List<JobLevel> jobs, int points, int achievements, int achievementCount,
                   List<Earned> lastAchievements) {

        public Profile {
            colors = List.copyOf(colors);
            equipment = List.copyOf(equipment);
            jobs = List.copyOf(jobs);
            lastAchievements = List.copyOf(lastAchievements);
        }
    }

    /** @param position emplacement où il est porté, avec le numéro du client */
    record Equipped(int position, int id, String name, int level, String image) {
    }

    record JobLevel(int id, String name, int level) {
    }

    record Earned(String name, int points, LocalDate day) {
    }

    record OwnProfile(String name, boolean hidden) {
    }
}
