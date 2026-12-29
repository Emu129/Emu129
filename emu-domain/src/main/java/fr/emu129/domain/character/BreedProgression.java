package fr.emu129.domain.character;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Ce qu'une classe apprend en montant de niveau, et le prix de ses caractéristiques.
 *
 * @param spells         sorts de la classe, dans l'ordre où ils se rangent dans la barre
 * @param automaticRanks ses sorts montent seuls avec le niveau du personnage, sans points de sorts
 */
public record BreedProgression(List<SpellTemplate> spells, BoostCosts costs, boolean automaticRanks) {

    public static final BreedProgression NONE = new BreedProgression(List.of(), BoostCosts.DEFAULT);

    public BreedProgression {
        spells = List.copyOf(spells);
        Objects.requireNonNull(costs, "costs");
    }

    /** Des sorts qui se montent avec des points de sorts. */
    public BreedProgression(List<SpellTemplate> spells, BoostCosts costs) {
        this(spells, costs, false);
    }

    public Optional<SpellTemplate> spell(int spellId) {
        return spells.stream().filter(spell -> spell.id() == spellId).findFirst();
    }
}
