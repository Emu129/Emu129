package fr.emu129.domain.character;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.item.Wearer;
import fr.emu129.domain.world.MapPosition;

/** Chaque changement d'un personnage ne touche qu'à ce qu'il annonce. */
class PlayerCharacterCopiesTest {

    private static final PlayerCharacter IOP = new PlayerCharacter(new CharacterId(1), new AccountId(7),
            new CharacterName("Iopette"), Breed.IOP, Gender.FEMALE, new Level(10), new Progress(500, 20, 9),
            Colors.DEFAULT, new Kamas(100), new MapPosition(7411, 311));

    private static void sameExcept(PlayerCharacter changed, String... fields) {
        assertThat(changed).usingRecursiveComparison().ignoringFields(fields).isEqualTo(IOP);
    }

    @Test
    void movingOnlyChangesThePlace() {
        PlayerCharacter moved = IOP.movedTo(new MapPosition(7412, 20));

        assertThat(moved.position()).isEqualTo(new MapPosition(7412, 20));
        sameExcept(moved, "position");
    }

    @Test
    void renamingOnlyChangesTheName() {
        PlayerCharacter renamed = IOP.renamed(new CharacterName("Bouftou"));

        assertThat(renamed.name()).isEqualTo(new CharacterName("Bouftou"));
        sameExcept(renamed, "name");
    }

    @Test
    void kamasEnergyAndAllegianceAreReplacedAlone() {
        PlayerCharacter richer = IOP.withKamas(new Kamas(5000));
        assertThat(richer.kamas()).isEqualTo(new Kamas(5000));
        sameExcept(richer, "kamas");

        PlayerCharacter ghost = IOP.withEnergy(new Energy(0, LifeState.GHOST));
        assertThat(ghost.energy()).isEqualTo(new Energy(0, LifeState.GHOST));
        sameExcept(ghost, "energy");

        Allegiance bonta = Allegiance.joining(Alignment.BONTA);
        PlayerCharacter aligned = IOP.withAllegiance(bonta);
        assertThat(aligned.allegiance()).isEqualTo(bonta);
        sameExcept(aligned, "allegiance");
    }

    @Test
    void experienceAndPointsOnlyChangeTheProgress() {
        PlayerCharacter trained = IOP.gainingExperience(250);
        assertThat(trained.progress()).isEqualTo(new Progress(750, 20, 9));
        sameExcept(trained, "progress");

        PlayerCharacter gifted = IOP.gainingPoints(5, -2);
        assertThat(gifted.progress()).isEqualTo(new Progress(500, 25, 7));
        sameExcept(gifted, "progress");

        PlayerCharacter reset = IOP.withSpellPointsReset(LevelGains.CLASSIC);
        assertThat(reset.progress()).isEqualTo(new Progress(500, 20, 9));
        assertThat(IOP.spendingSpellPoints(4).withSpellPointsReset(LevelGains.CLASSIC).progress().spellPoints()).isEqualTo(9);
        sameExcept(reset, "progress");
    }

    @Test
    void aCharacterBelongsToItsAccountOnly() {
        assertThat(IOP.belongsTo(new AccountId(7))).isTrue();
        assertThat(IOP.belongsTo(new AccountId(8))).isFalse();
    }

    @Test
    void theInventorySeesTheCharacterAsItIs() {
        assertThat(Wearer.of(IOP).level()).isEqualTo(new Level(10));
        assertThat(Wearer.of(IOP).breedId()).isEqualTo(Breed.IOP.id());
        assertThat(Wearer.of(IOP).genderId()).isEqualTo(Gender.FEMALE.id());
        assertThat(Wearer.of(IOP).kamas()).isEqualTo(100);
        assertThat(Wearer.of(IOP).name()).isEqualTo("Iopette");
    }
}
