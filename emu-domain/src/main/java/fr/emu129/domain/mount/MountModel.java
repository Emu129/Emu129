package fr.emu129.domain.mount;

import java.util.List;
import java.util.Objects;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.Stats;

/**
 * Une race de dragodinde du client 1.29.1 (fichier rides : nom, couleurs), avec son certificat.
 *
 * @param certificateTemplateId modèle d'objet du certificat de cette race
 * @param maxBonus              bonus donnés au niveau maximal, tels que les affiche le certificat ; à un
 *                              niveau donné, la dragodinde en donne la part proportionnelle
 */
public record MountModel(int id, String name, int certificateTemplateId, List<ItemEffect> maxBonus) {

    public MountModel {
        Objects.requireNonNull(name, "name");
        maxBonus = List.copyOf(maxBonus);
        if (id <= 0 || certificateTemplateId <= 0) {
            throw new IllegalArgumentException("Invalid mount model " + id);
        }
    }

    /** Bonus au niveau donné : valeur maximale × niveau / niveau maximal, arrondie en dessous. */
    public Stats bonusAt(int level) {
        return Stats.fromEffects(bonusEffectsAt(level));
    }

    /** Les mêmes bonus, en effets d'objet (ceux qu'affiche la fiche de la dragodinde). */
    public List<ItemEffect> bonusEffectsAt(int level) {
        return maxBonus.stream()
                .map(effect -> ItemEffect.fixed(effect.effectId(), effect.max() * level / Mount.MAX_LEVEL))
                .filter(effect -> effect.min() > 0)
                .toList();
    }
}
