package fr.emu129.domain.mount;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.Stats;

/**
 * Une race de dragodinde du client 1.29.1 (fichier rides : nom, couleurs), avec son certificat.
 *
 * @param certificateTemplateId modèle d'objet du certificat de cette race
 * @param maxBonus              bonus donnés au niveau maximal, tels que les affiche le certificat ; à un
 *                              niveau donné, la dragodinde en donne la part proportionnelle
 * @param generation            de 1 à 10, selon le nombre de croisements qui mènent à cette race
 * @param maxMaturity           maturité à laquelle elle est adulte
 */
public record MountModel(int id, String name, int certificateTemplateId, List<ItemEffect> maxBonus, int generation,
                         int maxMaturity) {

    private static final int MATURITY_PER_GENERATION = 1_000;
    /** Amande, Rousse et Dorée sauvages, qui ne s'obtiennent qu'à la capture. */
    private static final Set<Integer> WILD = Set.of(1, 6, 74);
    private static final int BASE_GESTATION_HOURS = 36;
    private static final int GESTATION_HOURS_PER_GENERATION = 12;

    public MountModel {
        Objects.requireNonNull(name, "name");
        maxBonus = List.copyOf(maxBonus);
        if (id <= 0 || certificateTemplateId <= 0 || generation < 1 || maxMaturity <= 0) {
            throw new IllegalArgumentException("Invalid mount model " + id);
        }
    }

    /** Une race de première génération. */
    public MountModel(int id, String name, int certificateTemplateId, List<ItemEffect> maxBonus) {
        this(id, name, certificateTemplateId, maxBonus, 1, MATURITY_PER_GENERATION);
    }

    public boolean wild() {
        return WILD.contains(id);
    }

    /** Durée de gestation d'une femelle de cette race. */
    public Duration gestation() {
        return Duration.ofHours(BASE_GESTATION_HOURS + (long) GESTATION_HOURS_PER_GENERATION * generation);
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
