package fr.emu129.application.service.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.InMemoryCombatData;
import fr.emu129.application.port.out.BreedRepository;
import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.SpellTemplate;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellAnimation;
import fr.emu129.domain.spell.SpellLevel;

class ExtensionSpellsTest {

    private final InMemoryCombatData world = new InMemoryCombatData();
    private final ExtensionSpells extensions = new ExtensionSpells();
    private final BreedRepository breeds = extensions.over(new FixedBreeds());
    private final CombatDataRepository combatData = extensions.over(world);

    private static Spell spell(int id, boolean passive) {
        return new Spell(id, "Sort " + id, List.of(level(id, 1, 1), level(id, 2, 50)), SpellAnimation.NONE, passive);
    }

    private static SpellLevel level(int id, int grade, int requiredLevel) {
        return new SpellLevel(id, grade, requiredLevel, 3, new SpellLevel.CastRange(1, 4, true, false, true, false),
                0, 0, false, SpellLevel.CastLimits.NONE, List.of(), List.of(), Set.of(), Set.of());
    }

    @Test
    void withoutModuleEverythingComesFromTheWorld() {
        Spell own = spell(141, false);
        world.save(own);

        assertThat(combatData.findSpell(141)).contains(own);
        assertThat(combatData.findSpell(900)).isEmpty();
        assertThat(breeds.progressionOf(Breed.CRA)).isEqualTo(new FixedBreeds().progressionOf(Breed.CRA));
    }

    @Test
    void aModuleReplacesTheSpellsOfOneBreedOnly() {
        extensions.replaceSpellsOf(Breed.CRA, List.of(spell(900, true), spell(901, false)));

        assertThat(breeds.progressionOf(Breed.CRA).spells()).containsExactly(
                new SpellTemplate(900, "Sort 900", List.of(1, 50), true),
                new SpellTemplate(901, "Sort 901", List.of(1, 50)));
        assertThat(breeds.progressionOf(Breed.CRA).automaticRanks()).isTrue();
        assertThat(breeds.progressionOf(Breed.CRA).costs())
                .isEqualTo(new FixedBreeds().progressionOf(Breed.CRA).costs());
        assertThat(breeds.progressionOf(Breed.IOP)).isEqualTo(new FixedBreeds().progressionOf(Breed.IOP));
        assertThat(combatData.findSpell(901)).contains(spell(901, false));
    }

    @Test
    void theOtherCombatDataComeFromTheWorld() {
        MonsterLoot loot = world.findMonsterLoot(31);

        assertThat(combatData.findMonsterLoot(31)).isEqualTo(loot);
        assertThat(combatData.findMonsterGrades(31)).isEqualTo(world.findMonsterGrades(31));
        assertThat(combatData.findWeapon(40)).isEqualTo(world.findWeapon(40));
    }

    @Test
    void twoModulesCannotTakeTheSameSpellNorTheSameBreed() {
        extensions.add(spell(900, false));
        extensions.replaceSpellsOf(Breed.CRA, List.of(spell(901, false)));

        assertThatIllegalArgumentException().isThrownBy(() -> extensions.add(spell(900, true)))
                .withMessageContaining("900");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> extensions.replaceSpellsOf(Breed.CRA, List.of(spell(902, false))))
                .withMessageContaining("CRA");
        assertThat(combatData.findSpell(902)).isEmpty();
    }
}
