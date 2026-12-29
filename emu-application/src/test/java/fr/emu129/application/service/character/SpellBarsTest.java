package fr.emu129.application.service.character;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.game.ExtensionSpells;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellAnimation;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Une barre limitée par un module : ce qui y tient, ce qui y reste, et ce qui sert en combat. */
class SpellBarsTest {

    private static final int CLASS_SPELL = 20301;
    private static final int PASSIVE = 20300;
    private static final int FIRST = 20200;
    private static final int SECOND = 20201;
    private static final int CELLS = 2;

    private final InMemorySpellbookRepository repository = new InMemorySpellbookRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final RecordingConnection connection = new RecordingConnection();
    private final ExtensionSpells extensions = new ExtensionSpells();
    private final Spellbooks spellbooks = new Spellbooks(repository, new FixedBreeds(), extensions);
    private final SpellBars bars = new SpellBars(presence, spellbooks);
    private final PlayerCharacter player = new PlayerCharacter(new CharacterId(7), new AccountId(1),
            new CharacterName("Barre"), Breed.CRA, Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT,
            Kamas.ZERO, new MapPosition(7411, 311));

    @BeforeEach
    void enter() {
        extensions.replaceSpellsOf(Breed.CRA, List.of(spell(PASSIVE, true), spell(CLASS_SPELL, false)));
        repository.save(player.id(), new Spellbook(List.of(new SpellSlot(PASSIVE, 1, 0),
                new SpellSlot(CLASS_SPELL, 1, 1), new SpellSlot(FIRST, 1, 2), new SpellSlot(SECOND, 1, 3))));
        presence.place(new OnlinePlayer(player, Orientation.SOUTH_EAST, connection));
    }

    private static Spell spell(int id, boolean passive) {
        return new Spell(id, "Sort", List.of(new SpellLevel(id, 1, 1, 1,
                new SpellLevel.CastRange(0, 1, false, false, false, false), 0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(), List.of(), Set.of(), Set.of())), SpellAnimation.NONE, passive);
    }

    private int cellOf(int spell) {
        return repository.load(player.id()).find(spell).orElseThrow().position();
    }

    @Test
    void withoutLimitEverySpellServes() {
        Spellbook book = bars.of(player.id());
        assertThat(extensions.fighting(book)).isEqualTo(book);
        assertThat(extensions.arrange(book)).isEqualTo(book);
    }

    @Test
    void onlyTheSpellsOfTheBarFightWithThePassives() {
        extensions.limitFightsToBar(CELLS);
        assertThat(bars.arrange(player.id(), Map.of(1, SECOND, 3, FIRST))).isTrue();

        assertThat(cellOf(SECOND)).isEqualTo(1);
        assertThat(cellOf(CLASS_SPELL)).as("a class spell never leaves").isEqualTo(2);
        assertThat(cellOf(FIRST)).as("out of the bar").isZero();
        assertThat(extensions.fighting(bars.of(player.id())).slots()).extracting(SpellSlot::spellId)
                .containsExactlyInAnyOrder(PASSIVE, CLASS_SPELL, SECOND);
        assertThat(connection.received()).containsExactly(
                new CharacterNotification.SpellsChanged(repository.load(player.id())));
    }

    @Test
    void theBarDoesNotChangeInAFightNorForAnAbsentPlayer() {
        assertThat(bars.arrange(new CharacterId(8), Map.of())).isFalse();
        presence.place(new OnlinePlayer(player, Orientation.SOUTH_EAST, connection, Optional.empty(), false,
                Accessories.NONE, true));
        assertThat(bars.arrange(player.id(), Map.of())).isFalse();
        assertThat(cellOf(FIRST)).isEqualTo(2);
    }

    @Test
    void theClientReceivesItsBarOnlyWhenItHadToBeCorrected() {
        extensions.limitFightsToBar(CELLS);
        InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
        Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
                new FixedExperience(), new Lives(characters, presence, new TestClock()));
        ProgressCharacterService progress = new ProgressCharacterService(presence, spellbooks,
                new Progressions(characters, presence, new FixedExperience(), spellbooks, inventories));

        progress.moveSpell(player.id(), FIRST, 2);
        assertThat(connection.received()).as("the third cell is closed").hasSize(1);
        connection.received().clear();
        progress.moveSpell(player.id(), SECOND, 2);
        assertThat(cellOf(SECOND)).isEqualTo(2);
        assertThat(connection.received()).isEmpty();
        assertThat(progress.removeSpellFromBar(player.id(), 1)).isTrue();
        assertThat(cellOf(CLASS_SPELL)).isEqualTo(1);
        assertThat(connection.received()).containsExactly(
                new CharacterNotification.SpellsChanged(repository.load(player.id())));
    }

    @Test
    void aBarCannotBeLimitedToNothing() {
        assertThatIllegalArgumentException().isThrownBy(() -> extensions.limitFightsToBar(0));
        assertThatIllegalArgumentException().isThrownBy(() -> extensions.limitFightsToBar(Spellbook.BAR_SIZE + 1));
    }
}
