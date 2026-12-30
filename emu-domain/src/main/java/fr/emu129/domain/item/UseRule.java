package fr.emu129.domain.item;

import java.util.Objects;
import java.util.Set;

/**
 * Où un objet s'utilise, et ce qu'on dit au joueur quand il n'en fait rien.
 *
 * @param mapIds  cartes où il s'utilise ; vide pour partout
 * @param refusal dit quand il n'est pas sur l'une d'elles, ou qu'il ne remplit pas les conditions de l'objet
 * @param useless dit quand l'objet ne lui servirait à rien ; vide pour ne rien dire
 */
public record UseRule(Set<Integer> mapIds, String refusal, String useless) {

    public UseRule {
        mapIds = Set.copyOf(mapIds);
        Objects.requireNonNull(refusal, "refusal");
        Objects.requireNonNull(useless, "useless");
    }

    public boolean allows(int mapId) {
        return mapIds.isEmpty() || mapIds.contains(mapId);
    }
}
