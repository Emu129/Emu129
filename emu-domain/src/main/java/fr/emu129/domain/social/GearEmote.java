package fr.emu129.domain.social;

import java.util.Set;

/**
 * Attitude que l'on a tant que l'on porte certains objets : la flûte, l'aura vampyrique…
 *
 * @param templateIds objets qui la donnent
 * @param pieces      nombre de ces objets à porter en même temps
 */
public record GearEmote(int emoteId, Set<Integer> templateIds, int pieces) {

    public GearEmote {
        templateIds = Set.copyOf(templateIds);
        if (!Emotes.exists(emoteId) || pieces <= 0 || pieces > templateIds.size()) {
            throw new IllegalArgumentException("Invalid gear emote " + emoteId + ": " + pieces + " of " + templateIds);
        }
    }

    /** @param worn modèles des objets portés */
    public boolean isGivenBy(Set<Integer> worn) {
        return templateIds.stream().filter(worn::contains).count() >= pieces;
    }
}
