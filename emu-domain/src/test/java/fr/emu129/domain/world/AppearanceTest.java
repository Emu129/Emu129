package fr.emu129.domain.world;

import static org.assertj.core.api.Assertions.assertThat;

import fr.emu129.domain.character.Colors;
import org.junit.jupiter.api.Test;

/** Ce qui rend son dessin à un personnage transformé, camouflé ou caché. */
class AppearanceTest {

    private static final int BARREL = 9902;

    @Test
    void aGameMasterMorphOutlivesStepsAndFights() {
        Appearance morphed = Appearance.NORMAL.scaledTo(150).morphedInto(BARREL);

        assertThat(morphed.afterStep()).isEqualTo(morphed);
        assertThat(morphed.afterFight()).isEqualTo(morphed);
        assertThat(morphed.camouflaged()).isFalse();
    }

    @Test
    void aPotionMorphEndsWithTheFirstFightButKeepsTheSize() {
        Appearance morphed = Appearance.NORMAL.scaledTo(150).morphedInto(BARREL, Appearance.End.FIGHT);

        assertThat(morphed.afterStep()).isEqualTo(morphed);
        assertThat(morphed.camouflaged()).isFalse();
        assertThat(morphed.afterFight()).isEqualTo(Appearance.NORMAL.scaledTo(150));
    }

    @Test
    void anObjectThatWalksIsFoundOut() {
        Appearance barrel = Appearance.NORMAL.morphedInto(BARREL, Appearance.End.STEP);

        assertThat(barrel.camouflaged()).isTrue();
        assertThat(barrel.hidden()).isFalse();
        assertThat(barrel.afterStep()).isEqualTo(Appearance.NORMAL);
        assertThat(barrel.afterFight()).isEqualTo(Appearance.NORMAL);
    }

    @Test
    void theFullCamouflageHidesEvenAWalker() {
        Appearance hidden = Appearance.NORMAL.morphedInto(Appearance.HIDDEN_GFX, Appearance.End.FIGHT);

        assertThat(hidden.hidden()).isTrue();
        assertThat(hidden.camouflaged()).isTrue();
        assertThat(hidden.afterStep()).isEqualTo(hidden);
    }

    @Test
    void aCurseOutlastsFightsAndPotionsButNotAnIncarnation() {
        Appearance cursed = Appearance.NORMAL.scaledTo(150).cursedAs(1566);

        assertThat(cursed.morph()).hasValue(1566);
        assertThat(cursed.afterFight()).isEqualTo(cursed);
        assertThat(cursed.morphedInto(BARREL, Appearance.End.STEP)).isEqualTo(cursed);
        assertThat(cursed.morphedInto(BARREL).morph()).as("a game master decides").hasValue(BARREL);
        assertThat(cursed.uncursed()).isEqualTo(Appearance.NORMAL.scaledTo(150));

        Appearance incarnated = cursed.incarnatedAs(1701);
        assertThat(incarnated.cursedAs(1566)).isEqualTo(incarnated);
        assertThat(incarnated.uncursed()).isEqualTo(incarnated);
    }

    @Test
    void theRosinessOnlyChangesTheColors() {
        Appearance rosy = Appearance.NORMAL.blushing();

        assertThat(rosy.isBlushing()).isTrue();
        assertThat(rosy.morph()).isEmpty();
        assertThat(rosy.afterFight()).isEqualTo(rosy);
        assertThat(rosy.uncursed()).isEqualTo(Appearance.NORMAL);
        assertThat(Colors.DEFAULT.seen(true)).isNotEqualTo(Colors.DEFAULT);
        assertThat(Colors.DEFAULT.seen(false)).isEqualTo(Colors.DEFAULT);
    }
}
