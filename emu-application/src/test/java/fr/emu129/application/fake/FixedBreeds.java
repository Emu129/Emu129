package fr.emu129.application.fake;

import java.util.List;
import java.util.Map;

import fr.emu129.application.port.out.BreedRepository;
import fr.emu129.domain.character.BoostCosts;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.BreedProgression;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.SpellTemplate;

/**
 * Toutes les classes ont les mêmes sorts : 141 et 142 au niveau 1, 144 au niveau 3, 145 au niveau 6 ; le
 * dernier niveau d'un sort demande 100 niveaux de plus. La force coûte 1 point jusqu'à 10, puis 2 ; la
 * vitalité rapporte 2 points pour 1.
 */
public final class FixedBreeds implements BreedRepository {

    public static final int PRESSION = 141;
    public static final int BOND = 142;
    public static final int CONCENTRATION = 144;
    public static final int EPEE_DIVINE = 145;

    private static final BreedProgression PROGRESSION = new BreedProgression(
            List.of(spell(PRESSION, 1), spell(BOND, 1), spell(CONCENTRATION, 3), spell(EPEE_DIVINE, 6)),
            BoostCosts.of(Map.of(
                    Characteristic.STRENGTH, List.of(new BoostCosts.Tier(0, 1, 1), new BoostCosts.Tier(10, 2, 1)),
                    Characteristic.VITALITY, List.of(new BoostCosts.Tier(0, 1, 2)))));

    private static SpellTemplate spell(int id, int learnedAt) {
        return new SpellTemplate(id, "Sort " + id, List.of(learnedAt, learnedAt, learnedAt, learnedAt, learnedAt,
                learnedAt + 100));
    }

    @Override
    public BreedProgression progressionOf(Breed breed) {
        return PROGRESSION;
    }
}
